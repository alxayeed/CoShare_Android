-- P0 QA Fixes:
-- 1. QA-01: Classify out-of-pocket ('personal') expenses crediting 3010 (or legacy 2010) as 'personal'
--    in get_project_entries and get_project_entry_detail.
-- 2. QA-04: Exclude already-closed rounds from absorbing untagged vault expenses in FIFO allocation
--    and default close_capital_call.p_spend_remaining_pool to false (opt-in).

-- ============================================================================
-- 1. GET PROJECT ENTRIES (FIX 'personal' EXPENSE CUSTODY ON 3010)
-- ============================================================================

create or replace function public.get_project_entries(
    p_project_id uuid,
    p_from date default null,
    p_to date default null,
    p_entry_type text default null,
    p_member_id uuid default null,
    p_custody text default null,
    p_include_voided boolean default true,
    p_limit int default 50,
    p_offset int default 0
)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_entries jsonb;
    v_total_in numeric(15, 2) := 0;
    v_total_out numeric(15, 2) := 0;
    v_total_count int := 0;
begin
    if not exists (
        select 1 from public.project_members
        where project_id = p_project_id and user_id = uid and status = 'active'
    ) then
        raise exception 'FORBIDDEN: Not an active member';
    end if;

    with base as (
        select
            je.id,
            je.entry_type,
            je.description,
            je.occurred_on,
            je.photo_key,
            je.capital_call_id,
            je.created_by,
            u.full_name as created_by_name,
            je.client_recorded_at,
            je.created_at,
            je.reverses_entry_id,
            je.reversal_reason,
            je.review_flag,
            exists (select 1 from public.journal_entries r where r.reverses_entry_id = je.id) as is_voided,
            (select r.id from public.journal_entries r where r.reverses_entry_id = je.id limit 1) as reversed_by_entry_id,
            (select coalesce(sum(jel.debit), 0) from public.journal_entry_lines jel where jel.journal_entry_id = je.id) as amount,
            case
                when je.entry_type = 'expense' and exists (
                    select 1 from public.journal_entry_lines jel
                    join public.accounts a on a.id = jel.account_id
                    where jel.journal_entry_id = je.id and a.code = '1010' and jel.credit > 0
                ) then 'vault'
                when je.entry_type = 'expense' and exists (
                    select 1 from public.journal_entry_lines jel
                    join public.accounts a on a.id = jel.account_id
                    where jel.journal_entry_id = je.id and a.code in ('2010', '3010') and jel.credit > 0
                ) then 'personal'
                when je.entry_type = 'expense' and exists (
                    select 1 from public.journal_entry_lines jel
                    join public.accounts a on a.id = jel.account_id
                    where jel.journal_entry_id = je.id and a.code = '1030' and jel.credit > 0
                ) then 'held_cash'
                when je.entry_type = 'income' and exists (
                    select 1 from public.journal_entry_lines jel
                    join public.accounts a on a.id = jel.account_id
                    where jel.journal_entry_id = je.id and a.code = '1010' and jel.debit > 0
                ) then 'vault'
                when je.entry_type = 'income' and exists (
                    select 1 from public.journal_entry_lines jel
                    join public.accounts a on a.id = jel.account_id
                    where jel.journal_entry_id = je.id and a.code = '1030' and jel.debit > 0
                ) then 'held_cash'
                else null
            end as custody,
            (
                select jel.member_id
                from public.journal_entry_lines jel
                where jel.journal_entry_id = je.id and jel.member_id is not null
                order by jel.credit desc, jel.debit desc
                limit 1
            ) as attributed_member_id,
            (
                select jel.placeholder_seat_id
                from public.journal_entry_lines jel
                where jel.journal_entry_id = je.id and jel.placeholder_seat_id is not null
                order by jel.credit desc, jel.debit desc
                limit 1
            ) as attributed_seat_id
        from public.journal_entries je
        join public.users u on u.id = je.created_by
        where je.project_id = p_project_id
          and (p_from is null or je.occurred_on >= p_from)
          and (p_to is null or je.occurred_on <= p_to)
          and (p_entry_type is null or je.entry_type = p_entry_type)
          and (
              p_member_id is null
              or je.created_by = p_member_id
              or exists (
                  select 1 from public.journal_entry_lines jel
                  where jel.journal_entry_id = je.id and jel.member_id = p_member_id
              )
          )
    ),
    filtered as (
        select b.*, coalesce(tu.full_name, pps.label) as attributed_member_name
        from base b
        left join public.users tu on tu.id = b.attributed_member_id
        left join public.project_placeholder_seats pps on pps.id = b.attributed_seat_id
        where (p_custody is null or b.custody = p_custody)
          and (p_include_voided or (b.entry_type <> 'reversal' and not b.is_voided))
    ),
    paged as (
        select *
        from filtered
        order by occurred_on desc, client_recorded_at desc, created_at desc
        limit p_limit offset p_offset
    )
    select
        (select count(*) from filtered),
        coalesce((
            select sum(amount) from filtered
            where not is_voided and entry_type in ('capital_deposit', 'income')
        ), 0),
        coalesce((
            select sum(amount) from filtered
            where not is_voided and entry_type in ('expense', 'advance_repayment', 'profit_distribution')
        ), 0),
        coalesce((
            select jsonb_agg(
                jsonb_build_object(
                    'id', id,
                    'entry_type', entry_type,
                    'custody', custody,
                    'description', description,
                    'occurred_on', occurred_on,
                    'photo_key', photo_key,
                    'capital_call_id', capital_call_id,
                    'created_by', created_by,
                    'created_by_name', created_by_name,
                    'attributed_member_id', attributed_member_id,
                    'attributed_member_name', attributed_member_name,
                    'client_recorded_at', client_recorded_at,
                    'created_at', created_at,
                    'reverses_entry_id', reverses_entry_id,
                    'reversed_by_entry_id', reversed_by_entry_id,
                    'reversal_reason', reversal_reason,
                    'review_flag', review_flag,
                    'is_voided', is_voided,
                    'amount', amount
                )
            )
            from paged
        ), '[]'::jsonb)
    into v_total_count, v_total_in, v_total_out, v_entries;

    return jsonb_build_object(
        'entries', v_entries,
        'total_in', v_total_in,
        'total_out', v_total_out,
        'has_more', ((p_offset + p_limit) < v_total_count)
    );
end;
$$;

-- ============================================================================
-- 2. GET PROJECT ENTRY DETAIL (FIX 'personal' EXPENSE CUSTODY ON 3010)
-- ============================================================================

create or replace function public.get_project_entry_detail(
    p_project_id uuid,
    p_entry_id uuid
)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_je public.journal_entries%rowtype;
    v_creator_name text;
    v_lines jsonb;
    v_rev_by uuid;
    v_amount numeric(15, 2);
    v_custody text;
begin
    if not exists (
        select 1 from public.project_members
        where project_id = p_project_id and user_id = uid and status = 'active'
    ) then
        raise exception 'FORBIDDEN: Not an active member';
    end if;

    select * into v_je from public.journal_entries where id = p_entry_id and project_id = p_project_id;
    if v_je.id is null then
        raise exception 'NOT_FOUND: Entry not found';
    end if;

    select full_name into v_creator_name from public.users where id = v_je.created_by;
    select id into v_rev_by from public.journal_entries where reverses_entry_id = v_je.id;
    select coalesce(sum(debit), 0) into v_amount from public.journal_entry_lines where journal_entry_id = v_je.id;

    select case
        when v_je.entry_type = 'expense' and exists (select 1 from public.journal_entry_lines jel join public.accounts a on a.id = jel.account_id where jel.journal_entry_id = v_je.id and a.code = '1010' and jel.credit > 0) then 'vault'
        when v_je.entry_type = 'expense' and exists (select 1 from public.journal_entry_lines jel join public.accounts a on a.id = jel.account_id where jel.journal_entry_id = v_je.id and a.code in ('2010', '3010') and jel.credit > 0) then 'personal'
        when v_je.entry_type = 'expense' and exists (select 1 from public.journal_entry_lines jel join public.accounts a on a.id = jel.account_id where jel.journal_entry_id = v_je.id and a.code = '1030' and jel.credit > 0) then 'held_cash'
        when v_je.entry_type = 'income' and exists (select 1 from public.journal_entry_lines jel join public.accounts a on a.id = jel.account_id where jel.journal_entry_id = v_je.id and a.code = '1010' and jel.debit > 0) then 'vault'
        when v_je.entry_type = 'income' and exists (select 1 from public.journal_entry_lines jel join public.accounts a on a.id = jel.account_id where jel.journal_entry_id = v_je.id and a.code = '1030' and jel.debit > 0) then 'held_cash'
        else null
    end into v_custody;

    select coalesce(jsonb_agg(
        jsonb_build_object(
            'id', jel.id,
            'account_code', a.code,
            'account_name', a.name,
            'member_id', jel.member_id,
            'member_name', coalesce(mu.full_name, pps.label),
            'debit', jel.debit,
            'credit', jel.credit
        )
        order by jel.debit desc, jel.credit desc
    ), '[]'::jsonb) into v_lines
    from public.journal_entry_lines jel
    join public.accounts a on a.id = jel.account_id
    left join public.users mu on mu.id = jel.member_id
    left join public.project_placeholder_seats pps on pps.id = jel.placeholder_seat_id
    where jel.journal_entry_id = v_je.id;

    return jsonb_build_object(
        'id', v_je.id,
        'project_id', v_je.project_id,
        'entry_type', v_je.entry_type,
        'custody', v_custody,
        'description', v_je.description,
        'occurred_on', v_je.occurred_on,
        'photo_key', v_je.photo_key,
        'capital_call_id', v_je.capital_call_id,
        'created_by', v_je.created_by,
        'created_by_name', v_creator_name,
        'client_recorded_at', v_je.client_recorded_at,
        'created_at', v_je.created_at,
        'reverses_entry_id', v_je.reverses_entry_id,
        'reversed_by_entry_id', v_rev_by,
        'reversal_reason', v_je.reversal_reason,
        'review_flag', v_je.review_flag,
        'is_voided', (v_rev_by is not null),
        'amount', v_amount,
        'lines', v_lines
    );
end;
$$;

-- ============================================================================
-- 3. INTERNAL ROUND UNSPENT VAULT MAP (ONLY ALLOCATE UNTAGGED SPEND TO OPEN ROUNDS)
-- ============================================================================

create or replace function public.internal_round_unspent_vault_map(p_project_id uuid)
returns table(call_id uuid, unspent_vault numeric)
language sql
stable
security definer
set search_path = public, pg_temp
as $$
    with first_call as (
        select min(created_at) as t from public.capital_calls where project_id = p_project_id and status <> 'cancelled'
    ),
    current_vault as (
        select greatest(0, coalesce(sum(jel.debit - jel.credit), 0)) as vault_bal
        from public.accounts a
        left join public.journal_entry_lines jel on jel.account_id = a.id
        where a.project_id = p_project_id and a.code = '1010'
    ),
    raw_lines as (
        select
            case
                when a.code = '3010' and jel.member_id is not null then 'm:' || jel.member_id::text
                when a.code = '3030' and jel.placeholder_seat_id is not null then 's:' || jel.placeholder_seat_id::text
            end as entity_key,
            je.created_at,
            je.id as entry_id,
            jel.id as line_id,
            case when je.entry_type in ('expense', 'advance_to_capital') then 'pocket' else 'cash' end as funding_kind,
            jel.debit,
            jel.credit
        from public.journal_entries je
        join public.journal_entry_lines jel on jel.journal_entry_id = je.id
        join public.accounts a on a.id = jel.account_id and a.code in ('3010', '3030')
        where je.project_id = p_project_id
          and je.entry_type <> 'reversal'
          and (je.created_at >= (select t from first_call) or je.capital_call_id is not null)
          and not exists (select 1 from public.journal_entries r where r.reverses_entry_id = je.id)
          and (
              (a.code = '3010' and jel.member_id is not null)
              or (a.code = '3030' and jel.placeholder_seat_id is not null)
          )
    ),
    entity_totals as (
        select
            entity_key,
            coalesce(sum(credit) filter (where funding_kind = 'cash'), 0) as raw_cash,
            coalesce(sum(credit) filter (where funding_kind = 'pocket'), 0) as raw_pocket,
            coalesce(sum(debit), 0) as raw_debits
        from raw_lines
        group by entity_key
    ),
    entity_segments as (
        select
            rl.entity_key,
            rl.funding_kind,
            scaled.adj_amt,
            coalesce(sum(scaled.adj_amt) over (
                partition by rl.entity_key
                order by rl.created_at, rl.entry_id, rl.line_id
                rows between unbounded preceding and 1 preceding
            ), 0) as seg_start,
            sum(scaled.adj_amt) over (
                partition by rl.entity_key
                order by rl.created_at, rl.entry_id, rl.line_id
            ) as seg_end
        from raw_lines rl
        join entity_totals et on et.entity_key = rl.entity_key
        cross join lateral (
            select case
                when rl.funding_kind = 'cash' and et.raw_cash > 0 then
                    rl.credit * (greatest(0, et.raw_cash - et.raw_debits) / et.raw_cash)
                when rl.funding_kind = 'pocket' and et.raw_pocket > 0 then
                    rl.credit * (greatest(0, et.raw_pocket - greatest(0, et.raw_debits - et.raw_cash)) / et.raw_pocket)
                else 0
            end as adj_amt
        ) scaled
        where rl.credit > 0 and scaled.adj_amt > 0
    ),
    entity_pool as (
        select entity_key, greatest(0, sum(credit - debit)) as pool_amt
        from raw_lines
        group by entity_key
    ),
    round_entities as (
        select
            cc.id as call_id,
            cc.created_at as call_created_at,
            'm:' || pm.user_id::text as entity_key,
            greatest(0, cc.amount_per_member - coalesce(w.amount, 0)) as due
        from public.capital_calls cc
        join public.project_members pm on pm.project_id = cc.project_id and pm.status = 'active'
        left join public.capital_call_waivers w on w.capital_call_id = cc.id and w.member_id = pm.user_id
        where cc.project_id = p_project_id and cc.status <> 'cancelled'

        union all

        select
            cc.id as call_id,
            cc.created_at as call_created_at,
            's:' || pps.id::text as entity_key,
            greatest(0, cc.amount_per_member - coalesce(w.amount, 0)) as due
        from public.capital_calls cc
        join public.project_placeholder_seats pps on pps.project_id = cc.project_id and pps.claimed_by_user_id is null
        left join public.capital_call_waivers w on w.capital_call_id = cc.id and w.placeholder_seat_id = pps.id
        where cc.project_id = p_project_id and cc.status <> 'cancelled'
    ),
    round_alloc as (
        select
            re.*,
            coalesce(ep.pool_amt, 0) as pool_amt,
            coalesce(sum(re.due) over (
                partition by re.entity_key order by re.call_created_at, re.call_id
                rows between unbounded preceding and 1 preceding
            ), 0) as prior_due
        from round_entities re
        left join entity_pool ep on ep.entity_key = re.entity_key
    ),
    round_paid as (
        select
            ra.call_id,
            ra.call_created_at,
            ra.entity_key,
            least(ra.due, greatest(0, ra.pool_amt - ra.prior_due)) as paid,
            least(ra.prior_due, ra.pool_amt) as paid_start,
            least(ra.prior_due, ra.pool_amt) + least(ra.due, greatest(0, ra.pool_amt - ra.prior_due)) as paid_end
        from round_alloc ra
    ),
    round_cash_paid as (
        select
            rp.call_id,
            rp.call_created_at,
            coalesce(sum(
                case
                    when es.entity_key is not null then
                        greatest(0, least(rp.paid_end, es.seg_end) - greatest(rp.paid_start, es.seg_start))
                    else 0
                end
            ), 0) as cash_paid
        from round_paid rp
        left join entity_segments es
            on es.entity_key = rp.entity_key
           and es.funding_kind = 'cash'
           and es.seg_end > rp.paid_start
           and es.seg_start < rp.paid_end
        group by rp.call_id, rp.call_created_at
    ),
    tagged_expenses as (
        select
            je.capital_call_id as call_id,
            coalesce(sum(jel.credit - jel.debit), 0) as vault_spent
        from public.journal_entries je
        join public.journal_entry_lines jel on jel.journal_entry_id = je.id
        join public.accounts a on a.id = jel.account_id and a.code = '1010'
        where je.project_id = p_project_id
          and je.capital_call_id is not null
          and je.entry_type = 'expense'
          and not exists (select 1 from public.journal_entries r where r.reverses_entry_id = je.id)
        group by je.capital_call_id
    ),
    untagged_expenses as (
        select coalesce(sum(jel.credit - jel.debit), 0) as untagged_spent
        from public.journal_entries je
        join public.journal_entry_lines jel on jel.journal_entry_id = je.id
        join public.accounts a on a.id = jel.account_id and a.code = '1010'
        where je.project_id = p_project_id
          and je.capital_call_id is null
          and je.entry_type = 'expense'
          and not exists (select 1 from public.journal_entries r where r.reverses_entry_id = je.id)
    ),
    round_after_tagged as (
        select
            rcp.call_id,
            rcp.call_created_at,
            case
                when cc.status = 'closed' then 0
                else greatest(0, rcp.cash_paid - coalesce(te.vault_spent, 0))
            end as after_tagged
        from round_cash_paid rcp
        join public.capital_calls cc on cc.id = rcp.call_id
        left join tagged_expenses te on te.call_id = rcp.call_id
    ),
    round_fifo as (
        select
            rat.call_id,
            greatest(
                0,
                rat.after_tagged - greatest(
                    0,
                    (select untagged_spent from untagged_expenses) - coalesce(sum(rat.after_tagged) over (
                        order by rat.call_created_at, rat.call_id
                        rows between unbounded preceding and 1 preceding
                    ), 0)
                )
            ) as unspent_raw
        from round_after_tagged rat
    )
    select
        rf.call_id,
        round(least(rf.unspent_raw, (select vault_bal from current_vault)), 2) as unspent_vault
    from round_fifo rf;
$$;

-- ============================================================================
-- 4. CLOSE CAPITAL CALL (DEFAULT p_spend_remaining_pool = false)
-- ============================================================================

create or replace function public.close_capital_call(
    p_project_id uuid,
    p_call_id uuid,
    p_resolutions jsonb default '[]'::jsonb,
    p_spend_remaining_pool boolean default false
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_call public.capital_calls%rowtype;
    v_acc_1010 uuid;
    v_acc_3010 uuid;
    v_acc_3030 uuid;
    v_acc_5010 uuid;
    v_item jsonb;
    v_member_key text;
    v_is_placeholder boolean;
    v_action text;
    v_carry_forward boolean;
    v_req_amount numeric(15, 2);
    v_target_user_id uuid;
    v_target_seat_id uuid;
    v_target_label text;
    v_already_paid numeric(15, 2);
    v_already_waived numeric(15, 2);
    v_due numeric(15, 2);
    v_remaining numeric(15, 2);
    v_pay_amt numeric(15, 2);
    v_entry_id uuid;
    v_desc text;
    v_unspent_vault numeric(15, 2) := 0;
    v_posted_count integer := 0;
begin
    if not public.has_project_permission(p_project_id, uid, 'capital_call:manage') then
        raise exception 'FORBIDDEN: Missing capital_call:manage permission';
    end if;

    select * into v_call
    from public.capital_calls
    where id = p_call_id and project_id = p_project_id and status <> 'cancelled'
    for update;

    if v_call.id is null then
        raise exception 'NOT_FOUND: Collection round not found';
    end if;

    if v_call.status = 'closed' then
        return jsonb_build_object('status', 'already_closed', 'posted_entries', 0, 'unspent_flushed', 0);
    end if;

    select
        max(case when code = '1010' then id::text end)::uuid,
        max(case when code = '3010' then id::text end)::uuid,
        max(case when code = '3030' then id::text end)::uuid,
        max(case when code = '5010' then id::text end)::uuid
    into v_acc_1010, v_acc_3010, v_acc_3030, v_acc_5010
    from public.accounts
    where project_id = p_project_id;

    perform 1 from public.accounts where id = v_acc_1010 for update;

    if p_resolutions is not null and jsonb_typeof(p_resolutions) = 'array' then
        for v_item in select * from jsonb_array_elements(p_resolutions)
        loop
            v_member_key := trim(coalesce(v_item ->> 'member_key', v_item ->> 'member_id', ''));
            v_is_placeholder := coalesce((v_item ->> 'is_placeholder')::boolean, v_member_key like 'seat-%');
            v_action := lower(coalesce(v_item ->> 'action', 'not_paid'));
            v_carry_forward := coalesce((v_item ->> 'carry_forward')::boolean, true);
            v_req_amount := nullif(trim(coalesce(v_item ->> 'amount', '')), '')::numeric;

            if v_member_key = '' then
                continue;
            end if;

            if v_is_placeholder then
                v_target_seat_id := public.internal_resolve_or_create_seat(p_project_id, v_member_key);
                select label into v_target_label from public.project_placeholder_seats where id = v_target_seat_id;

                with first_call as (
                    select min(created_at) as t from public.capital_calls where project_id = p_project_id and status <> 'cancelled'
                ),
                seat_pool as (
                    select coalesce(sum(jel.credit - jel.debit), 0) as p
                    from public.journal_entries je
                    join public.journal_entry_lines jel on jel.journal_entry_id = je.id
                    where je.project_id = p_project_id
                      and jel.account_id = v_acc_3030
                      and jel.placeholder_seat_id = v_target_seat_id
                      and je.entry_type <> 'reversal'
                      and (je.created_at >= (select t from first_call) or je.capital_call_id is not null)
                      and not exists (select 1 from public.journal_entries r where r.reverses_entry_id = je.id)
                ),
                prior_dues as (
                    select coalesce(sum(greatest(0, o.amount_per_member - coalesce(w.amount, 0))), 0) as d
                    from public.capital_calls o
                    left join public.capital_call_waivers w
                        on w.capital_call_id = o.id and w.placeholder_seat_id = v_target_seat_id
                    where o.project_id = p_project_id
                      and o.status <> 'cancelled'
                      and (o.created_at, o.id) < (v_call.created_at, v_call.id)
                ),
                cur_waiver as (
                    select coalesce(amount, 0) as w
                    from public.capital_call_waivers
                    where capital_call_id = p_call_id and placeholder_seat_id = v_target_seat_id
                )
                select
                    greatest(0, v_call.amount_per_member - coalesce((select w from cur_waiver), 0)),
                    least(
                        greatest(0, v_call.amount_per_member - coalesce((select w from cur_waiver), 0)),
                        greatest(0, greatest((select p from seat_pool), 0) - (select d from prior_dues))
                    )
                into v_due, v_already_paid;

                v_remaining := greatest(0, v_due - v_already_paid);
                if v_remaining <= 0 then
                    continue;
                end if;

                if v_action = 'paid_on_behalf' then
                    v_pay_amt := case when v_req_amount is not null and v_req_amount > 0 then least(v_remaining, v_req_amount) else v_remaining end;

                    v_desc := v_call.title || ' — Paid on behalf of ' || v_target_label;
                    insert into public.journal_entries (
                        project_id, entry_type, description, occurred_on,
                        capital_call_id, idempotency_key, created_by, client_recorded_at
                    )
                    values (
                        p_project_id, 'capital_deposit', v_desc, current_date,
                        p_call_id, public.generate_uuidv7(), uid, now()
                    )
                    returning id into v_entry_id;

                    insert into public.journal_entry_lines (
                        journal_entry_id, account_id, member_id, placeholder_seat_id, debit, credit
                    ) values
                        (v_entry_id, v_acc_1010, null, null, v_pay_amt, 0),
                        (v_entry_id, v_acc_3030, null, v_target_seat_id, 0, v_pay_amt);

                    insert into public.project_messages (project_id, sender_id, message_type, content, referenced_entry_id)
                    values (p_project_id, uid, 'ledger_event', v_desc || ' (' || v_pay_amt::text || ')', v_entry_id);

                    v_desc := v_call.title || ' — Spent for ' || v_target_label;
                    insert into public.journal_entries (
                        project_id, entry_type, description, occurred_on,
                        capital_call_id, idempotency_key, created_by, client_recorded_at
                    )
                    values (
                        p_project_id, 'expense', v_desc, current_date,
                        p_call_id, public.generate_uuidv7(), uid, now()
                    )
                    returning id into v_entry_id;

                    insert into public.journal_entry_lines (
                        journal_entry_id, account_id, member_id, placeholder_seat_id, debit, credit
                    ) values
                        (v_entry_id, v_acc_5010, null, null, v_pay_amt, 0),
                        (v_entry_id, v_acc_1010, null, null, 0, v_pay_amt);

                    insert into public.project_messages (project_id, sender_id, message_type, content, referenced_entry_id)
                    values (p_project_id, uid, 'ledger_event', v_desc || ' (' || v_pay_amt::text || ')', v_entry_id);

                    v_posted_count := v_posted_count + 2;
                elsif v_action = 'not_paid' and not v_carry_forward then
                    insert into public.capital_call_waivers (
                        capital_call_id, project_id, placeholder_seat_id, amount, created_by
                    )
                    values (p_call_id, p_project_id, v_target_seat_id, v_remaining, uid)
                    on conflict (capital_call_id, placeholder_seat_id) where placeholder_seat_id is not null do update
                        set amount = greatest(public.capital_call_waivers.amount, excluded.amount);
                end if;
            else
                v_target_user_id := v_member_key::uuid;
                if not exists (
                    select 1 from public.project_members
                    where project_id = p_project_id and user_id = v_target_user_id and status = 'active'
                ) then
                    raise exception 'NOT_FOUND: Active member % not found in project', v_target_user_id;
                end if;

                select coalesce(full_name, 'Partner') into v_target_label from public.users where id = v_target_user_id;

                with first_call as (
                    select min(created_at) as t from public.capital_calls where project_id = p_project_id and status <> 'cancelled'
                ),
                member_pool as (
                    select coalesce(sum(jel.credit - jel.debit), 0) as p
                    from public.journal_entries je
                    join public.journal_entry_lines jel on jel.journal_entry_id = je.id
                    where je.project_id = p_project_id
                      and jel.account_id = v_acc_3010
                      and jel.member_id = v_target_user_id
                      and je.entry_type <> 'reversal'
                      and (je.created_at >= (select t from first_call) or je.capital_call_id is not null)
                      and not exists (select 1 from public.journal_entries r where r.reverses_entry_id = je.id)
                ),
                prior_dues as (
                    select coalesce(sum(greatest(0, o.amount_per_member - coalesce(w.amount, 0))), 0) as d
                    from public.capital_calls o
                    left join public.capital_call_waivers w
                        on w.capital_call_id = o.id and w.member_id = v_target_user_id
                    where o.project_id = p_project_id
                      and o.status <> 'cancelled'
                      and (o.created_at, o.id) < (v_call.created_at, v_call.id)
                ),
                cur_waiver as (
                    select coalesce(amount, 0) as w
                    from public.capital_call_waivers
                    where capital_call_id = p_call_id and member_id = v_target_user_id
                )
                select
                    greatest(0, v_call.amount_per_member - coalesce((select w from cur_waiver), 0)),
                    least(
                        greatest(0, v_call.amount_per_member - coalesce((select w from cur_waiver), 0)),
                        greatest(0, greatest((select p from member_pool), 0) - (select d from prior_dues))
                    )
                into v_due, v_already_paid;

                v_remaining := greatest(0, v_due - v_already_paid);
                if v_remaining <= 0 then
                    continue;
                end if;

                if v_action = 'paid_on_behalf' then
                    v_pay_amt := case when v_req_amount is not null and v_req_amount > 0 then least(v_remaining, v_req_amount) else v_remaining end;

                    v_entry_id := public.internal_insert_ledger_entry(
                        p_project_id, uid, 'capital_deposit', 'vault', v_pay_amt,
                        v_call.title || ' — Paid on behalf of ' || v_target_label,
                        current_date, now(), public.generate_uuidv7(),
                        null, p_call_id, v_target_user_id, null
                    );

                    v_entry_id := public.internal_insert_ledger_entry(
                        p_project_id, uid, 'expense', 'vault', v_pay_amt,
                        v_call.title || ' — Spent for ' || v_target_label,
                        current_date, now(), public.generate_uuidv7(),
                        null, p_call_id, null, null
                    );

                    v_posted_count := v_posted_count + 2;
                elsif v_action = 'not_paid' and not v_carry_forward then
                    insert into public.capital_call_waivers (
                        capital_call_id, project_id, member_id, amount, created_by
                    )
                    values (p_call_id, p_project_id, v_target_user_id, v_remaining, uid)
                    on conflict (capital_call_id, member_id) where member_id is not null do update
                        set amount = greatest(public.capital_call_waivers.amount, excluded.amount);
                end if;
            end if;
        end loop;
    end if;

    if coalesce(p_spend_remaining_pool, false) then
        select coalesce(m.unspent_vault, 0)
        into v_unspent_vault
        from public.internal_round_unspent_vault_map(p_project_id) m
        where m.call_id = p_call_id;

        if v_unspent_vault > 0 then
            v_entry_id := public.internal_insert_ledger_entry(
                p_project_id, uid, 'expense', 'vault', v_unspent_vault,
                v_call.title || ' — Round closing expenses',
                current_date, now(), public.generate_uuidv7(),
                null, p_call_id, null, null
            );
            v_posted_count := v_posted_count + 1;
        end if;
    end if;

    update public.capital_calls
    set status = 'closed'
    where id = p_call_id and project_id = p_project_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (
        p_project_id, uid, 'capital_call.closed', 'capital_call', p_call_id,
        jsonb_build_object(
            'spend_remaining_pool', coalesce(p_spend_remaining_pool, false),
            'unspent_flushed', v_unspent_vault,
            'posted_entries', v_posted_count,
            'resolutions', coalesce(p_resolutions, '[]'::jsonb)
        )
    );

    return jsonb_build_object(
        'status', 'closed',
        'posted_entries', v_posted_count,
        'unspent_flushed', v_unspent_vault
    );
end;
$$;
