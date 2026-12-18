-- P1 QA-11 Fix: Server-side capital_call_id filtering in get_project_entries so pagination,
-- has_more, total_in, and total_out remain accurate when filtering the Feed by Collection Round.

drop function if exists public.get_project_entries(uuid, date, date, text, uuid, text, boolean, int, int);

create or replace function public.get_project_entries(
    p_project_id uuid,
    p_from date default null,
    p_to date default null,
    p_entry_type text default null,
    p_member_id uuid default null,
    p_custody text default null,
    p_include_voided boolean default true,
    p_limit int default 50,
    p_offset int default 0,
    p_capital_call_id uuid default null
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
          and (p_capital_call_id is null or je.capital_call_id = p_capital_call_id)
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
