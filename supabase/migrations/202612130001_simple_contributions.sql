-- Simple contributions model (for shared-business groups that split costs by declared rounds).
--
--   * Money a partner spends from their own pocket is part of what THEY have put in (account 3010),
--     exactly like money put in the vault. The old "owed back" balance (2010) is no longer created.
--   * Project Cash paying a partner back reduces what that partner has put in.
--   * A partner paying another partner directly is the existing capital_settlement entry.
--   * Old "owed back" balances are moved into contributions once, as normal audited entries.
--   * Collection rounds count entries tagged to them first (capital_call_id), then fill the
--     oldest unpaid round from everything else the partner has put in. Rounds can be created
--     for an earlier date and already closed, so earlier rounds can be recorded after the fact.

create or replace function public.internal_insert_ledger_entry(
    p_project_id uuid,
    p_actor_id uuid,
    p_entry_type text,
    p_custody text,
    p_amount numeric,
    p_description text,
    p_occurred_on date,
    p_client_recorded_at timestamptz,
    p_idempotency_key uuid,
    p_photo_key text default null,
    p_capital_call_id uuid default null,
    p_target_member_id uuid default null,
    p_submission_id uuid default null
)
returns uuid
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_entry_id uuid;
    v_acc_1010 uuid;
    v_acc_1030 uuid;
    v_acc_2010 uuid;
    v_acc_3010 uuid;
    v_acc_3020 uuid;
    v_acc_4010 uuid;
    v_acc_5010 uuid;
    v_member_id uuid := coalesce(p_target_member_id, p_actor_id);
    v_vault_before numeric(15, 2) := 0;
    v_vault_delta numeric(15, 2) := 0;
    v_review_flag text := null;
    v_event_text text;
begin
    if p_amount is null or p_amount <= 0 then
        raise exception 'VALIDATION: Amount must be greater than zero';
    end if;
    if coalesce(trim(p_description), '') = '' then
        raise exception 'VALIDATION: Description is required';
    end if;

    select
        max(case when code = '1010' then id::text end)::uuid,
        max(case when code = '1030' then id::text end)::uuid,
        max(case when code = '2010' then id::text end)::uuid,
        max(case when code = '3010' then id::text end)::uuid,
        max(case when code = '3020' then id::text end)::uuid,
        max(case when code = '4010' then id::text end)::uuid,
        max(case when code = '5010' then id::text end)::uuid
    into v_acc_1010, v_acc_1030, v_acc_2010, v_acc_3010, v_acc_3020, v_acc_4010, v_acc_5010
    from public.accounts
    where project_id = p_project_id;

    -- Lock vault account row for concurrency safety
    perform 1 from public.accounts where id = v_acc_1010 for update;

    select coalesce(sum(debit - credit), 0) into v_vault_before
    from public.journal_entry_lines
    where account_id = v_acc_1010;

    if (p_entry_type = 'expense' and p_custody = 'vault')
       or p_entry_type in ('advance_repayment', 'profit_distribution') then
        v_vault_delta := -p_amount;
    elsif p_entry_type in ('capital_deposit', 'handover')
       or (p_entry_type = 'income' and p_custody = 'vault') then
        v_vault_delta := p_amount;
    end if;

    if (v_vault_before + v_vault_delta) < 0 and v_vault_delta < 0 then
        v_review_flag := 'vault_overdrawn';
    end if;

    insert into public.journal_entries (
        project_id, entry_type, description, occurred_on, photo_key,
        capital_call_id, idempotency_key, created_by, client_recorded_at,
        review_flag, submission_id
    )
    values (
        p_project_id, p_entry_type, trim(p_description), coalesce(p_occurred_on, current_date),
        p_photo_key, p_capital_call_id, p_idempotency_key, p_actor_id,
        coalesce(p_client_recorded_at, now()), v_review_flag, p_submission_id
    )
    returning id into v_entry_id;

    case p_entry_type
        when 'capital_deposit' then
            insert into public.journal_entry_lines (journal_entry_id, account_id, member_id, debit, credit) values
                (v_entry_id, v_acc_1010, null, p_amount, 0),
                (v_entry_id, v_acc_3010, v_member_id, 0, p_amount);
        when 'expense' then
            case p_custody
                when 'vault' then
                    insert into public.journal_entry_lines (journal_entry_id, account_id, member_id, debit, credit) values
                        (v_entry_id, v_acc_5010, null, p_amount, 0),
                        (v_entry_id, v_acc_1010, null, 0, p_amount);
                when 'personal' then
                    insert into public.journal_entry_lines (journal_entry_id, account_id, member_id, debit, credit) values
                        (v_entry_id, v_acc_5010, null, p_amount, 0),
                        (v_entry_id, v_acc_3010, v_member_id, 0, p_amount);
                when 'held_cash' then
                    insert into public.journal_entry_lines (journal_entry_id, account_id, member_id, debit, credit) values
                        (v_entry_id, v_acc_5010, null, p_amount, 0),
                        (v_entry_id, v_acc_1030, v_member_id, 0, p_amount);
                else
                    raise exception 'VALIDATION: Invalid expense custody %', p_custody;
            end case;
        when 'income' then
            case p_custody
                when 'vault' then
                    insert into public.journal_entry_lines (journal_entry_id, account_id, member_id, debit, credit) values
                        (v_entry_id, v_acc_1010, null, p_amount, 0),
                        (v_entry_id, v_acc_4010, null, 0, p_amount);
                when 'held_cash' then
                    insert into public.journal_entry_lines (journal_entry_id, account_id, member_id, debit, credit) values
                        (v_entry_id, v_acc_1030, v_member_id, p_amount, 0),
                        (v_entry_id, v_acc_4010, null, 0, p_amount);
                else
                    raise exception 'VALIDATION: Invalid income custody %', p_custody;
            end case;
        when 'handover' then
            insert into public.journal_entry_lines (journal_entry_id, account_id, member_id, debit, credit) values
                (v_entry_id, v_acc_1010, null, p_amount, 0),
                (v_entry_id, v_acc_1030, v_member_id, 0, p_amount);
        when 'advance_repayment' then
            insert into public.journal_entry_lines (journal_entry_id, account_id, member_id, debit, credit) values
                (v_entry_id, v_acc_3010, v_member_id, p_amount, 0),
                (v_entry_id, v_acc_1010, null, 0, p_amount);
        when 'advance_to_capital' then
            if v_member_id <> p_actor_id then
                raise exception 'FORBIDDEN: Only the member themselves can convert their advance to capital';
            end if;
            insert into public.journal_entry_lines (journal_entry_id, account_id, member_id, debit, credit) values
                (v_entry_id, v_acc_2010, v_member_id, p_amount, 0),
                (v_entry_id, v_acc_3010, v_member_id, 0, p_amount);
        when 'capital_settlement' then
            if p_target_member_id is null or p_target_member_id = p_actor_id then
                raise exception 'VALIDATION: Capital settlement requires a distinct paying member';
            end if;
            insert into public.journal_entry_lines (journal_entry_id, account_id, member_id, debit, credit) values
                (v_entry_id, v_acc_3010, p_actor_id, p_amount, 0),
                (v_entry_id, v_acc_3010, p_target_member_id, 0, p_amount);
        when 'profit_distribution' then
            if not public.has_project_permission(p_project_id, p_actor_id, 'entry:distribute') then
                raise exception 'FORBIDDEN: Missing entry:distribute permission';
            end if;
            insert into public.journal_entry_lines (journal_entry_id, account_id, member_id, debit, credit) values
                (v_entry_id, v_acc_3020, v_member_id, p_amount, 0),
                (v_entry_id, v_acc_1010, null, 0, p_amount);
        else
            raise exception 'VALIDATION: Unsupported entry_type %', p_entry_type;
    end case;

    -- Emit inline ledger_event for Blended Chat
    v_event_text := trim(p_description) || ' (' || p_amount::text || ')';
    insert into public.project_messages (project_id, sender_id, message_type, content, referenced_entry_id)
    values (p_project_id, p_actor_id, 'ledger_event', v_event_text, v_entry_id);

    -- Audit trail
    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (
        p_project_id, p_actor_id, 'ledger.entry_posted', 'journal_entry', v_entry_id,
        jsonb_build_object('entry_type', p_entry_type, 'amount', p_amount, 'vault_overdrawn', (v_review_flag = 'vault_overdrawn'))
    );

    return v_entry_id;
end;
$$;


-- ----------------------------------------------------------------------------
-- One-time move of existing "owed back" balances into contributions (audited entries).
-- ----------------------------------------------------------------------------
do $$
declare
    r record;
    v_entry uuid;
begin
    for r in
        select a.project_id, a.id as acc_2010, a3.id as acc_3010, jel.member_id,
               sum(jel.credit - jel.debit) as owed
        from public.accounts a
        join public.accounts a3 on a3.project_id = a.project_id and a3.code = '3010'
        join public.journal_entry_lines jel on jel.account_id = a.id
        where a.code = '2010' and jel.member_id is not null
        group by a.project_id, a.id, a3.id, jel.member_id
        having sum(jel.credit - jel.debit) <> 0
    loop
        insert into public.journal_entries (
            project_id, entry_type, description, occurred_on, idempotency_key, created_by, client_recorded_at
        ) values (
            r.project_id, 'advance_to_capital', 'Pocket spending counted as contribution',
            current_date, public.generate_uuidv7(), r.member_id, now()
        ) returning id into v_entry;

        insert into public.journal_entry_lines (journal_entry_id, account_id, member_id, debit, credit) values
            (v_entry, r.acc_2010, r.member_id, r.owed, 0),
            (v_entry, r.acc_3010, r.member_id, 0, r.owed);

        insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
        values (r.project_id, r.member_id, 'ledger.pocket_spending_converted', 'journal_entry', v_entry,
                jsonb_build_object('amount', r.owed));
    end loop;
end $$;

-- ----------------------------------------------------------------------------
-- Rounds: optional earlier start date and "already finished" flag.
-- ----------------------------------------------------------------------------
drop function if exists public.create_capital_call(uuid, text, numeric, date);

create or replace function public.create_capital_call(
    p_project_id uuid,
    p_title text,
    p_amount_per_member numeric,
    p_due_on date default null,
    p_started_on date default null,
    p_already_closed boolean default false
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
    v_created timestamptz := coalesce(p_started_on::timestamptz, now());
begin
    if not public.has_project_permission(p_project_id, uid, 'capital_call:manage') then
        raise exception 'FORBIDDEN: Missing capital_call:manage permission';
    end if;
    if p_amount_per_member <= 0 then
        raise exception 'VALIDATION: Amount per member must be positive';
    end if;
    if p_started_on is not null and p_started_on > current_date then
        raise exception 'VALIDATION: Start date cannot be in the future';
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

    insert into public.capital_calls (project_id, title, amount_per_member, due_on, member_dues, status, created_by, created_at)
    values (p_project_id, trim(p_title), p_amount_per_member, p_due_on, coalesce(v_dues, '[]'::jsonb),
            case when p_already_closed then 'closed' else 'open' end, uid, v_created)
    returning id into v_call_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (p_project_id, uid, 'capital_call.created', 'capital_call', v_call_id,
            jsonb_build_object('title', trim(p_title), 'amount_per_member', p_amount_per_member,
                               'started_on', p_started_on, 'already_closed', p_already_closed));

    return jsonb_build_object('id', v_call_id, 'member_dues', coalesce(v_dues, '[]'::jsonb));
end;
$$;

-- ----------------------------------------------------------------------------
-- Round progress: entries tagged to a round count for that round first; everything else a
-- partner has put in (untagged entries, extra from tagged ones, payments between partners)
-- fills the oldest unpaid round. Nothing is stored; it is computed on read.
-- ----------------------------------------------------------------------------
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
    live as (
        select je.id, je.capital_call_id, je.created_at
        from public.journal_entries je
        where je.project_id = p_project_id
          and je.entry_type <> 'reversal'
          and not exists (select 1 from public.journal_entries r where r.reverses_entry_id = je.id)
    ),
    pool as (
        select jel.member_id, sum(jel.credit - jel.debit) as p
        from live
        join public.journal_entry_lines jel on jel.journal_entry_id = live.id
        join public.accounts a on a.id = jel.account_id and a.code = '3010'
        where live.created_at >= (select t from first_call) or live.capital_call_id is not null
        group by jel.member_id
    ),
    tagged as (
        select jel.member_id, live.capital_call_id as call_id, sum(jel.credit - jel.debit) as t
        from live
        join public.journal_entry_lines jel on jel.journal_entry_id = live.id
        join public.accounts a on a.id = jel.account_id and a.code = '3010'
        where live.capital_call_id is not null
        group by jel.member_id, live.capital_call_id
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
    stage1 as (
        select
            r.*,
            greatest(coalesce(p.p, 0), 0) as pool_amt,
            least(r.due, greatest(coalesce(t.t, 0), 0)) as direct
        from rounds r
        left join pool p on p.member_id = r.member_id
        left join tagged t on t.member_id = r.member_id and t.call_id = r.call_id
    ),
    stage2 as (
        select
            s.*,
            s.due - s.direct as need,
            greatest(s.pool_amt - sum(s.direct) over (partition by s.member_id), 0) as free,
            coalesce(sum(s.due - s.direct) over (
                partition by s.member_id order by s.call_created_at, s.call_id
                rows between unbounded preceding and 1 preceding
            ), 0) as prior_need
        from stage1 s
    ),
    stage3 as (
        select
            s.*,
            s.direct + least(s.need, greatest(0, s.free - s.prior_need)) as paid
        from stage2 s
    ),
    computed as (
        select
            s.*,
            coalesce(sum(s.due - s.paid) over (
                partition by s.member_id order by s.call_created_at, s.call_id
                rows between unbounded preceding and 1 preceding
            ), 0) as carried_in,
            greatest(0, s.pool_amt - sum(s.paid) over (partition by s.member_id)) as extra
        from stage3 s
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
