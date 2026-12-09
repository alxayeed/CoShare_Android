-- Collection rounds: simple carry-forward model.
--   * Every active member's due in a round is the round amount (no averaging).
--   * A member's contribution pool = net 3010 capital movements (deposits, advance -> capital,
--     partner-to-partner settlements, minus reversed entries) posted since the first round.
--   * The pool fills rounds oldest-first. Anything left after all rounds is credit toward the next.
--   * Nothing is stored: paid / remaining / carried_in / to_pay_now / extra are computed on read,
--     so reversals, late payments and settlements fix themselves.

create or replace function public.create_capital_call(
    p_project_id uuid,
    p_title text,
    p_amount_per_member numeric,
    p_due_on date default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_acc_3010 uuid;
    v_dues jsonb;
    v_call_id uuid;
begin
    if not public.has_project_permission(p_project_id, uid, 'capital_call:manage') then
        raise exception 'FORBIDDEN: Missing capital_call:manage permission';
    end if;
    if p_amount_per_member <= 0 then
        raise exception 'VALIDATION: Amount per member must be positive';
    end if;

    select id into v_acc_3010 from public.accounts where project_id = p_project_id and code = '3010';

    select jsonb_agg(
        jsonb_build_object(
            'member_id', pm.user_id,
            'capital_before', coalesce((
                select sum(jel.credit - jel.debit)
                from public.journal_entry_lines jel
                where jel.member_id = pm.user_id and jel.account_id = v_acc_3010
            ), 0)::numeric(15, 2),
            'due', p_amount_per_member
        )
    ) into v_dues
    from public.project_members pm
    where pm.project_id = p_project_id and pm.status = 'active';

    insert into public.capital_calls (project_id, title, amount_per_member, due_on, member_dues, created_by)
    values (p_project_id, trim(p_title), p_amount_per_member, p_due_on, coalesce(v_dues, '[]'::jsonb), uid)
    returning id into v_call_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (p_project_id, uid, 'capital_call.created', 'capital_call', v_call_id,
            jsonb_build_object('title', trim(p_title), 'amount_per_member', p_amount_per_member));

    return jsonb_build_object('id', v_call_id, 'member_dues', coalesce(v_dues, '[]'::jsonb));
end;
$$;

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
        select min(created_at) as t from public.capital_calls where project_id = p_project_id
    ),
    pool as (
        select jel.member_id, sum(jel.credit - jel.debit) as p
        from public.journal_entries je
        join public.journal_entry_lines jel on jel.journal_entry_id = je.id
        join public.accounts a on a.id = jel.account_id and a.code = '3010'
        where je.project_id = p_project_id
          and je.entry_type <> 'reversal'
          and je.created_at >= (select t from first_call)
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
        where cc.project_id = p_project_id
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
    where cc.project_id = p_project_id;

    return v_calls;
end;
$$;
