-- Collection rounds can be edited (title, amount per partner, due date) and deleted.
-- A deleted round is only marked cancelled so the audit trail keeps it; it disappears from the
-- app and from every calculation. Entries that were tagged to it keep their tag harmlessly.
-- Round progress is computed on read, so editing the amount re-balances every partner at once.

alter table public.capital_calls drop constraint if exists capital_calls_status_check;
alter table public.capital_calls add constraint capital_calls_status_check
    check (status in ('open', 'closed', 'cancelled'));

create or replace function public.update_capital_call(
    p_project_id uuid,
    p_call_id uuid,
    p_title text,
    p_amount_per_member numeric,
    p_due_on date default null
)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_old public.capital_calls%rowtype;
begin
    if not public.has_project_permission(p_project_id, uid, 'capital_call:manage') then
        raise exception 'FORBIDDEN: Missing capital_call:manage permission';
    end if;
    if coalesce(trim(p_title), '') = '' then
        raise exception 'VALIDATION: Round title is required';
    end if;
    if p_amount_per_member is null or p_amount_per_member <= 0 then
        raise exception 'VALIDATION: Amount per member must be positive';
    end if;

    select * into v_old from public.capital_calls
    where id = p_call_id and project_id = p_project_id and status <> 'cancelled'
    for update;
    if v_old.id is null then
        raise exception 'NOT_FOUND: Collection round not found';
    end if;

    update public.capital_calls
    set title = trim(p_title),
        amount_per_member = p_amount_per_member,
        due_on = p_due_on,
        member_dues = coalesce((
            select jsonb_agg(jsonb_set(e, '{due}', to_jsonb(p_amount_per_member)))
            from jsonb_array_elements(v_old.member_dues) e
        ), '[]'::jsonb)
    where id = p_call_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, before_state, after_state)
    values (p_project_id, uid, 'capital_call.updated', 'capital_call', p_call_id,
            jsonb_build_object('title', v_old.title, 'amount_per_member', v_old.amount_per_member, 'due_on', v_old.due_on),
            jsonb_build_object('title', trim(p_title), 'amount_per_member', p_amount_per_member, 'due_on', p_due_on));
end;
$$;

create or replace function public.delete_capital_call(p_project_id uuid, p_call_id uuid)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_old public.capital_calls%rowtype;
begin
    if not public.has_project_permission(p_project_id, uid, 'capital_call:manage') then
        raise exception 'FORBIDDEN: Missing capital_call:manage permission';
    end if;

    select * into v_old from public.capital_calls
    where id = p_call_id and project_id = p_project_id and status <> 'cancelled'
    for update;
    if v_old.id is null then
        raise exception 'NOT_FOUND: Collection round not found';
    end if;

    update public.capital_calls set status = 'cancelled' where id = p_call_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, before_state)
    values (p_project_id, uid, 'capital_call.deleted', 'capital_call', p_call_id,
            jsonb_build_object('title', v_old.title, 'amount_per_member', v_old.amount_per_member, 'status', v_old.status));
end;
$$;

-- Rounds in progress, ignoring cancelled ones.
create or replace function public.get_capital_calls(p_project_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_calls jsonb;
begin
    if not exists (
        select 1 from public.project_members
        where project_id = p_project_id and user_id = uid and status = 'active'
    ) then
        raise exception 'FORBIDDEN: Not an active member';
    end if;

    with first_call as (
        select min(created_at) as t from public.capital_calls where project_id = p_project_id and status <> 'cancelled'
    ),
    pool as (
        select jel.member_id, sum(jel.credit - jel.debit) as p
        from public.journal_entries je
        join public.journal_entry_lines jel on jel.journal_entry_id = je.id
        join public.accounts a on a.id = jel.account_id and a.code = '3010'
        where je.project_id = p_project_id
          and je.entry_type <> 'reversal'
          and (je.created_at >= (select t from first_call) or je.capital_call_id is not null)
          and not exists (select 1 from public.journal_entries r where r.reverses_entry_id = je.id)
        group by jel.member_id
    ),
    rounds as (
        select
            cc.id as call_id,
            cc.created_at as call_created_at,
            (e ->> 'member_id')::uuid as member_id,
            (e ->> 'capital_before')::numeric as capital_before,
            (e ->> 'due')::numeric as due
        from public.capital_calls cc
        cross join lateral jsonb_array_elements(cc.member_dues) e
        where cc.project_id = p_project_id and cc.status <> 'cancelled'
    ),
    alloc as (
        select
            r.*,
            greatest(coalesce(p.p, 0), 0) as pool_amt,
            coalesce(sum(r.due) over (
                partition by r.member_id order by r.call_created_at, r.call_id
                rows between unbounded preceding and 1 preceding
            ), 0) as prior_due,
            sum(r.due) over (partition by r.member_id) as total_due
        from rounds r
        left join pool p on p.member_id = r.member_id
    ),
    computed as (
        select
            a.*,
            least(a.due, greatest(0, a.pool_amt - a.prior_due)) as paid,
            greatest(0, a.prior_due - a.pool_amt) as carried_in,
            greatest(0, a.pool_amt - a.total_due) as extra
        from alloc a
    )
    select coalesce(jsonb_agg(
        jsonb_build_object(
            'id', cc.id,
            'project_id', cc.project_id,
            'title', cc.title,
            'amount_per_member', cc.amount_per_member,
            'due_on', cc.due_on,
            'status', cc.status,
            'created_by', cc.created_by,
            'created_at', cc.created_at,
            'members', (
                select coalesce(jsonb_agg(
                    jsonb_build_object(
                        'member_id', c.member_id,
                        'full_name', coalesce(u.full_name, 'Partner'),
                        'avatar_url', u.avatar_url,
                        'capital_before', c.capital_before,
                        'due', c.due,
                        'paid', c.paid,
                        'remaining', c.due - c.paid,
                        'carried_in', c.carried_in,
                        'to_pay_now', c.carried_in + (c.due - c.paid),
                        'extra', c.extra
                    )
                    order by u.full_name
                ), '[]'::jsonb)
                from computed c
                left join public.users u on u.id = c.member_id
                where c.call_id = cc.id
            )
        )
        order by case when cc.status = 'open' then 0 else 1 end, cc.created_at desc
    ), '[]'::jsonb) into v_calls
    from public.capital_calls cc
    where cc.project_id = p_project_id and cc.status <> 'cancelled';

    return v_calls;
end;
$$;
