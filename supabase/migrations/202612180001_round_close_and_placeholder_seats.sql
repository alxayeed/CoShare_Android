-- Round closing settlement, unjoined placeholder seat ledger (3030), waivers, and seat claiming.
--
-- Key invariants:
--   1. Running (open) rounds stay incremental: only money actually put in counts.
--   2. When closing a round, the organizer can:
--      - Resolve each unpaid joined partner or unjoined placeholder seat as either:
--          * 'paid_on_behalf': credits partner's 3010 (or placeholder seat's 3030) and records matching
--            vault expense (5010) linked to the round (net 0 change to Project Cash 1010).
--          * 'not_paid' with carry_forward=true (default): keeps due unpaid so it carries into future rounds.
--          * 'not_paid' with carry_forward=false (waived): records a capital_call_waivers row so it does
--            not carry forward into future rounds.
--      - Mark remaining unspent Project Cash from that round as spent (Dr 5010 / Cr 1010, linked to the round),
--        defaulting to true, computed via FIFO allocation so already-logged vault expenses and sales revenue
--        are never double-counted or spent.
--   3. journal_entry_lines remains strictly append-only. When an unjoined placeholder seat's partner joins
--      and is confirmed by the organizer, an append-only 'seat_claim' entry moves their 3030 balance to
--      3010 Contributed Capital for the new user_id, and any waivers migrate to that user_id.

-- ============================================================================
-- 1. SCHEMA: PLACEHOLDER SEATS, WAIVERS, 3030 ACCOUNT, SEAT CLAIM ENTRY TYPE
-- ============================================================================

create table if not exists public.project_placeholder_seats (
    id uuid primary key default public.generate_uuidv7(),
    project_id uuid not null references public.projects(id) on delete cascade,
    seat_number integer not null check (seat_number >= 1),
    label text not null,
    claimed_by_user_id uuid references public.users(id),
    claimed_at timestamptz,
    created_at timestamptz not null default now()
);

create unique index if not exists uq_project_placeholder_seat_open
    on public.project_placeholder_seats(project_id, seat_number)
    where claimed_by_user_id is null;

create index if not exists idx_project_placeholder_seats_project
    on public.project_placeholder_seats(project_id, claimed_by_user_id);

alter table public.project_placeholder_seats enable row level security;

drop policy if exists "project_placeholder_seats_select_member" on public.project_placeholder_seats;
create policy "project_placeholder_seats_select_member" on public.project_placeholder_seats
for select to authenticated
using (
    exists (
        select 1 from public.project_members pm
        where pm.project_id = public.project_placeholder_seats.project_id
          and pm.user_id = auth.uid()
          and pm.status in ('active', 'invited')
    )
);

create table if not exists public.capital_call_waivers (
    id uuid primary key default public.generate_uuidv7(),
    capital_call_id uuid not null references public.capital_calls(id) on delete cascade,
    project_id uuid not null references public.projects(id) on delete cascade,
    member_id uuid references public.users(id),
    placeholder_seat_id uuid references public.project_placeholder_seats(id),
    amount numeric(15, 2) not null check (amount > 0),
    created_by uuid not null references public.users(id),
    created_at timestamptz not null default now(),
    constraint chk_waiver_target check (
        (member_id is not null and placeholder_seat_id is null)
        or (member_id is null and placeholder_seat_id is not null)
    )
);

create unique index if not exists uq_capital_call_waivers_member
    on public.capital_call_waivers(capital_call_id, member_id)
    where member_id is not null;

create unique index if not exists uq_capital_call_waivers_seat
    on public.capital_call_waivers(capital_call_id, placeholder_seat_id)
    where placeholder_seat_id is not null;

alter table public.capital_call_waivers enable row level security;

drop policy if exists "capital_call_waivers_select_member" on public.capital_call_waivers;
create policy "capital_call_waivers_select_member" on public.capital_call_waivers
for select to authenticated
using (
    exists (
        select 1 from public.project_members pm
        where pm.project_id = public.capital_call_waivers.project_id
          and pm.user_id = auth.uid()
          and pm.status = 'active'
    )
);

alter table public.journal_entry_lines
    add column if not exists placeholder_seat_id uuid references public.project_placeholder_seats(id);

create index if not exists idx_journal_entry_lines_seat
    on public.journal_entry_lines(account_id, placeholder_seat_id)
    where placeholder_seat_id is not null;

alter table public.project_email_invites
    add column if not exists placeholder_seat_id uuid references public.project_placeholder_seats(id);

alter table public.project_members
    add column if not exists pending_placeholder_seat_id uuid references public.project_placeholder_seats(id);

alter table public.journal_entries drop constraint if exists journal_entries_entry_type_check;
alter table public.journal_entries add constraint journal_entries_entry_type_check
    check (entry_type in (
        'capital_deposit',
        'expense',
        'income',
        'handover',
        'advance_repayment',
        'advance_to_capital',
        'capital_settlement',
        'profit_distribution',
        'seat_claim',
        'reversal'
    ));

-- Seed 3030 Unclaimed Partner Capital account on all existing projects
insert into public.accounts (project_id, code, name, account_type, normal_balance)
select id, '3030', 'Unclaimed Partner Capital', 'equity', 'credit'
from public.projects
on conflict (project_id, code) do nothing;

-- Ensure create_project also seeds 3030
create or replace function public.create_project(
    p_name text,
    p_description text default null,
    p_project_type text default 'shared_business',
    p_currency text default 'BDT',
    p_color_hex text default '#0891B2',
    p_cover_photo_key text default null,
    p_target_capital numeric default null,
    p_target_end_date date default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_project_id uuid;
    v_org_role_id uuid;
    v_partner_role_id uuid;
    v_invite_code text;
begin
    if coalesce(trim(p_name), '') = '' then
        raise exception 'VALIDATION: Project name is required';
    end if;

    v_invite_code := 'CSH-' || upper(substr(encode(gen_random_bytes(4), 'hex'), 1, 6));

    insert into public.projects (
        name, description, project_type, currency, color_hex,
        cover_photo_key, target_capital, target_end_date, invite_code, created_by
    )
    values (
        trim(p_name), nullif(trim(p_description), ''), coalesce(p_project_type, 'shared_business'),
        coalesce(p_currency, 'BDT'), coalesce(p_color_hex, '#0891B2'),
        p_cover_photo_key, p_target_capital, p_target_end_date, v_invite_code, uid
    )
    returning id into v_project_id;

    insert into public.accounts (project_id, code, name, account_type, normal_balance) values
        (v_project_id, '1010', 'Project Cash Vault', 'asset', 'debit'),
        (v_project_id, '1030', 'Member Cash Custody', 'asset', 'debit'),
        (v_project_id, '2010', 'Member Advances Payable', 'liability', 'credit'),
        (v_project_id, '3010', 'Contributed Capital', 'equity', 'credit'),
        (v_project_id, '3020', 'Member Drawings', 'equity', 'debit'),
        (v_project_id, '3030', 'Unclaimed Partner Capital', 'equity', 'credit'),
        (v_project_id, '4010', 'Sales Revenue', 'revenue', 'credit'),
        (v_project_id, '5010', 'Operational Expenses', 'expense', 'debit');

    insert into public.project_roles (project_id, name, is_system_default)
    values (v_project_id, 'Organizer', true)
    returning id into v_org_role_id;

    insert into public.project_roles (project_id, name, is_system_default)
    values (v_project_id, 'Partner', true)
    returning id into v_partner_role_id;

    insert into public.project_role_permissions (role_id, permission_id)
    select v_org_role_id, id from public.permissions;

    insert into public.project_role_permissions (role_id, permission_id)
    select v_partner_role_id, id
    from public.permissions
    where key in ('entry:create:personal', 'entry:create:vault', 'entry:reverse:own', 'chat:send', 'audit:view');

    insert into public.project_members (project_id, user_id, role_id, status, joined_at)
    values (v_project_id, uid, v_org_role_id, 'active', now());

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (
        v_project_id, uid, 'project.created', 'project', v_project_id,
        jsonb_build_object('name', trim(p_name), 'currency', coalesce(p_currency, 'BDT'), 'color_hex', coalesce(p_color_hex, '#0891B2'))
    );

    return jsonb_build_object('id', v_project_id, 'invite_code', v_invite_code);
end;
$$;

-- ============================================================================
-- 2. INTERNAL HELPERS: RESOLVE SEAT, CLAIM SEAT, UNSPENT VAULT PER ROUND
-- ============================================================================

create or replace function public.internal_resolve_or_create_seat(
    p_project_id uuid,
    p_seat_ref text
)
returns uuid
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_clean text := trim(coalesce(p_seat_ref, ''));
    v_seat_uuid uuid;
    v_seat_num integer;
begin
    if v_clean = '' then
        raise exception 'VALIDATION: Seat reference cannot be empty';
    end if;

    if v_clean ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$' then
        select id into v_seat_uuid
        from public.project_placeholder_seats
        where id = v_clean::uuid and project_id = p_project_id;
        if v_seat_uuid is null then
            raise exception 'NOT_FOUND: Placeholder seat not found';
        end if;
        return v_seat_uuid;
    end if;

    if v_clean ~ '^seat-[0-9]+$' then
        v_seat_num := substr(v_clean, 6)::integer;
        select id into v_seat_uuid
        from public.project_placeholder_seats
        where project_id = p_project_id
          and seat_number = v_seat_num
          and claimed_by_user_id is null;

        if v_seat_uuid is null then
            insert into public.project_placeholder_seats (project_id, seat_number, label)
            values (p_project_id, v_seat_num, 'Partner #' || v_seat_num)
            returning id into v_seat_uuid;
        end if;
        return v_seat_uuid;
    end if;

    raise exception 'VALIDATION: Invalid placeholder seat reference %', v_clean;
end;
$$;

create or replace function public.internal_claim_placeholder_seat(
    p_project_id uuid,
    p_seat_id uuid,
    p_user_id uuid,
    p_actor_id uuid
)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_seat public.project_placeholder_seats%rowtype;
    v_acc_3030 uuid;
    v_acc_3010 uuid;
    v_user_name text;
    v_balance numeric(15, 2) := 0;
    v_entry_id uuid;
    v_desc text;
begin
    if p_seat_id is null or p_user_id is null then
        return;
    end if;

    select * into v_seat
    from public.project_placeholder_seats
    where id = p_seat_id and project_id = p_project_id
    for update;

    if v_seat.id is null then
        raise exception 'NOT_FOUND: Placeholder partner seat not found';
    end if;

    if v_seat.claimed_by_user_id is not null then
        if v_seat.claimed_by_user_id = p_user_id then
            return;
        end if;
        raise exception 'CONFLICT: % has already been claimed by another partner', v_seat.label;
    end if;

    select
        max(case when code = '3030' then id::text end)::uuid,
        max(case when code = '3010' then id::text end)::uuid
    into v_acc_3030, v_acc_3010
    from public.accounts
    where project_id = p_project_id;

    select full_name into v_user_name from public.users where id = p_user_id;

    select coalesce(sum(jel.credit - jel.debit), 0)
    into v_balance
    from public.journal_entry_lines jel
    join public.journal_entries je on je.id = jel.journal_entry_id
    where je.project_id = p_project_id
      and jel.account_id = v_acc_3030
      and jel.placeholder_seat_id = p_seat_id;

    if v_balance > 0 then
        v_desc := coalesce(nullif(trim(v_user_name), ''), 'Partner') || ' joined & claimed ' || v_seat.label;

        insert into public.journal_entries (
            project_id, entry_type, description, occurred_on,
            idempotency_key, created_by, client_recorded_at
        )
        values (
            p_project_id, 'seat_claim', v_desc, current_date,
            public.generate_uuidv7(), coalesce(p_actor_id, p_user_id), now()
        )
        returning id into v_entry_id;

        insert into public.journal_entry_lines (
            journal_entry_id, account_id, member_id, placeholder_seat_id, debit, credit
        ) values
            (v_entry_id, v_acc_3030, null, p_seat_id, v_balance, 0),
            (v_entry_id, v_acc_3010, p_user_id, null, 0, v_balance);

        insert into public.project_messages (project_id, sender_id, message_type, content, referenced_entry_id)
        values (p_project_id, coalesce(p_actor_id, p_user_id), 'ledger_event', v_desc || ' (' || v_balance::text || ')', v_entry_id);
    end if;

    -- Migrate any round waivers from the placeholder seat to the claiming member
    update public.capital_call_waivers w
    set member_id = p_user_id,
        placeholder_seat_id = null
    where w.project_id = p_project_id
      and w.placeholder_seat_id = p_seat_id
      and not exists (
          select 1 from public.capital_call_waivers w2
          where w2.capital_call_id = w.capital_call_id and w2.member_id = p_user_id
      );

    delete from public.capital_call_waivers
    where project_id = p_project_id and placeholder_seat_id = p_seat_id;

    update public.project_placeholder_seats
    set claimed_by_user_id = p_user_id,
        claimed_at = now()
    where id = p_seat_id;

    update public.project_members
    set pending_placeholder_seat_id = null
    where project_id = p_project_id and user_id = p_user_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (
        p_project_id, coalesce(p_actor_id, p_user_id), 'member.seat_claimed', 'placeholder_seat', p_seat_id,
        jsonb_build_object('user_id', p_user_id, 'label', v_seat.label, 'transferred_amount', v_balance, 'entry_id', v_entry_id)
    );
end;
$$;

-- Helper returning unspent Project Cash (1010) attributable to each non-cancelled round using FIFO
-- over chronological cash-vs-pocket contributions and vault expenses.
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
    -- Pool entries per entity (member:<uuid> or seat:<uuid>) in chronological order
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
            greatest(0, rcp.cash_paid - coalesce(te.vault_spent, 0)) as after_tagged
        from round_cash_paid rcp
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
-- 3. CLOSE CAPITAL CALL (GUIDED ROUND SETTLEMENT)
-- ============================================================================

drop function if exists public.close_capital_call(uuid, uuid);
drop function if exists public.close_capital_call(uuid, uuid, jsonb, boolean);

create or replace function public.close_capital_call(
    p_project_id uuid,
    p_call_id uuid,
    p_resolutions jsonb default '[]'::jsonb,
    p_spend_remaining_pool boolean default true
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

                -- Determine how much remains for this seat in this round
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

                    -- 1. Credit 3030 Unclaimed Partner Capital + Debit 1010 Project Cash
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

                    -- 2. Immediately mark that amount spent (Dr 5010 Expenses / Cr 1010 Project Cash)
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

                    -- 1. Credit 3010 Contributed Capital for member + Debit 1010 Project Cash
                    v_entry_id := public.internal_insert_ledger_entry(
                        p_project_id, uid, 'capital_deposit', 'vault', v_pay_amt,
                        v_call.title || ' — Paid on behalf of ' || v_target_label,
                        current_date, now(), public.generate_uuidv7(),
                        null, p_call_id, v_target_user_id, null
                    );

                    -- 2. Immediately mark that amount spent (Dr 5010 / Cr 1010)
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

    if coalesce(p_spend_remaining_pool, true) then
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
            'spend_remaining_pool', coalesce(p_spend_remaining_pool, true),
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

-- ============================================================================
-- 4. GET CAPITAL CALLS (WITH PLACEHOLDER SEATS, WAIVERS, AND UNSPENT VAULT)
-- ============================================================================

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
    v_active_count int;
    v_empty_seats int;
    v_persisted_unclaimed int;
    v_virtual_needed int;
begin
    if not exists (
        select 1 from public.project_members
        where project_id = p_project_id and user_id = uid and status = 'active'
    ) then
        raise exception 'FORBIDDEN: Not an active member';
    end if;

    select count(*) into v_active_count
    from public.project_members
    where project_id = p_project_id and status = 'active';

    select greatest(
        coalesce((select partner_count from public.projects where id = p_project_id), 0),
        v_active_count
    ) - v_active_count
    into v_empty_seats;

    select count(*) into v_persisted_unclaimed
    from public.project_placeholder_seats
    where project_id = p_project_id and claimed_by_user_id is null;

    v_virtual_needed := greatest(0, v_empty_seats - v_persisted_unclaimed);

    with first_call as (
        select min(created_at) as t from public.capital_calls where project_id = p_project_id and status <> 'cancelled'
    ),
    member_pool as (
        select jel.member_id, sum(jel.credit - jel.debit) as p
        from public.journal_entries je
        join public.journal_entry_lines jel on jel.journal_entry_id = je.id
        join public.accounts a on a.id = jel.account_id and a.code = '3010'
        where je.project_id = p_project_id
          and je.entry_type <> 'reversal'
          and (je.created_at >= (select t from first_call) or je.capital_call_id is not null)
          and not exists (select 1 from public.journal_entries r where r.reverses_entry_id = je.id)
          and jel.member_id is not null
        group by jel.member_id
    ),
    seat_pool as (
        select jel.placeholder_seat_id as seat_id, sum(jel.credit - jel.debit) as p
        from public.journal_entries je
        join public.journal_entry_lines jel on jel.journal_entry_id = je.id
        join public.accounts a on a.id = jel.account_id and a.code = '3030'
        where je.project_id = p_project_id
          and je.entry_type <> 'reversal'
          and (je.created_at >= (select t from first_call) or je.capital_call_id is not null)
          and not exists (select 1 from public.journal_entries r where r.reverses_entry_id = je.id)
          and jel.placeholder_seat_id is not null
        group by jel.placeholder_seat_id
    ),
    member_rounds as (
        select
            cc.id as call_id,
            cc.created_at as call_created_at,
            pm.user_id as member_id,
            0::numeric as capital_before,
            coalesce(w.amount, 0) as waived,
            greatest(0, cc.amount_per_member - coalesce(w.amount, 0)) as due
        from public.capital_calls cc
        join public.project_members pm on pm.project_id = cc.project_id and pm.status = 'active'
        left join public.capital_call_waivers w on w.capital_call_id = cc.id and w.member_id = pm.user_id
        where cc.project_id = p_project_id and cc.status <> 'cancelled'
    ),
    member_alloc as (
        select
            r.*,
            greatest(coalesce(p.p, 0), 0) as pool_amt,
            coalesce(sum(r.due) over (
                partition by r.member_id order by r.call_created_at, r.call_id
                rows between unbounded preceding and 1 preceding
            ), 0) as prior_due,
            sum(r.due) over (partition by r.member_id) as total_due
        from member_rounds r
        left join member_pool p on p.member_id = r.member_id
    ),
    member_computed as (
        select
            a.*,
            least(a.due, greatest(0, a.pool_amt - a.prior_due)) as paid,
            greatest(0, a.prior_due - a.pool_amt) as carried_in,
            greatest(0, a.pool_amt - a.total_due) as extra
        from member_alloc a
    ),
    seat_rounds as (
        select
            cc.id as call_id,
            cc.created_at as call_created_at,
            pps.id as seat_id,
            pps.seat_number,
            pps.label,
            coalesce(w.amount, 0) as waived,
            greatest(0, cc.amount_per_member - coalesce(w.amount, 0)) as due
        from public.capital_calls cc
        join public.project_placeholder_seats pps on pps.project_id = cc.project_id and pps.claimed_by_user_id is null
        left join public.capital_call_waivers w on w.capital_call_id = cc.id and w.placeholder_seat_id = pps.id
        where cc.project_id = p_project_id and cc.status <> 'cancelled'
    ),
    seat_alloc as (
        select
            r.*,
            greatest(coalesce(sp.p, 0), 0) as pool_amt,
            coalesce(sum(r.due) over (
                partition by r.seat_id order by r.call_created_at, r.call_id
                rows between unbounded preceding and 1 preceding
            ), 0) as prior_due,
            sum(r.due) over (partition by r.seat_id) as total_due
        from seat_rounds r
        left join seat_pool sp on sp.seat_id = r.seat_id
    ),
    seat_computed as (
        select
            a.*,
            least(a.due, greatest(0, a.pool_amt - a.prior_due)) as paid,
            greatest(0, a.prior_due - a.pool_amt) as carried_in,
            greatest(0, a.pool_amt - a.total_due) as extra
        from seat_alloc a
    ),
    occupied_seats as (
        select seat_number from public.project_placeholder_seats
        where project_id = p_project_id and claimed_by_user_id is null
    ),
    virtual_seats as (
        select s as seat_number
        from generate_series(v_active_count + 1, v_active_count + v_empty_seats + 20) s
        where not exists (select 1 from occupied_seats o where o.seat_number = s)
        order by s
        limit v_virtual_needed
    ),
    vault_map as (
        select * from public.internal_round_unspent_vault_map(p_project_id)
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
            'unspent_vault_amount', coalesce((select vm.unspent_vault from vault_map vm where vm.call_id = cc.id), 0),
            'members', (
                select coalesce(jsonb_agg(m.j order by m.ord, m.nm), '[]'::jsonb) from (
                    select 0 as ord, coalesce(u.full_name, 'Partner') as nm,
                        jsonb_build_object(
                            'member_id', c.member_id,
                            'full_name', coalesce(u.full_name, 'Partner'),
                            'avatar_url', u.avatar_url,
                            'capital_before', c.capital_before,
                            'due', c.due,
                            'waived', c.waived,
                            'paid', c.paid,
                            'remaining', c.due - c.paid,
                            'carried_in', c.carried_in,
                            'to_pay_now', c.carried_in + (c.due - c.paid),
                            'extra', c.extra,
                            'is_placeholder', false
                        ) as j
                    from member_computed c
                    left join public.users u on u.id = c.member_id
                    where c.call_id = cc.id

                    union all

                    select 1 as ord, 'Partner #' || lpad(sc.seat_number::text, 4, '0') as nm,
                        jsonb_build_object(
                            'member_id', sc.seat_id::text,
                            'full_name', sc.label,
                            'capital_before', 0,
                            'due', sc.due,
                            'waived', sc.waived,
                            'paid', sc.paid,
                            'remaining', sc.due - sc.paid,
                            'carried_in', sc.carried_in,
                            'to_pay_now', sc.carried_in + (sc.due - sc.paid),
                            'extra', sc.extra,
                            'is_placeholder', true
                        ) as j
                    from seat_computed sc
                    where sc.call_id = cc.id

                    union all

                    select 1 as ord, 'Partner #' || lpad(vs.seat_number::text, 4, '0') as nm,
                        jsonb_build_object(
                            'member_id', 'seat-' || vs.seat_number,
                            'full_name', 'Partner #' || vs.seat_number,
                            'capital_before', 0,
                            'due', cc.amount_per_member,
                            'waived', 0,
                            'paid', 0,
                            'remaining', cc.amount_per_member,
                            'carried_in', coalesce((
                                select sum(o.amount_per_member) from public.capital_calls o
                                where o.project_id = p_project_id and o.status <> 'cancelled'
                                  and (o.created_at, o.id) < (cc.created_at, cc.id)
                            ), 0),
                            'to_pay_now', cc.amount_per_member + coalesce((
                                select sum(o.amount_per_member) from public.capital_calls o
                                where o.project_id = p_project_id and o.status <> 'cancelled'
                                  and (o.created_at, o.id) < (cc.created_at, cc.id)
                            ), 0),
                            'extra', 0,
                            'is_placeholder', true
                        ) as j
                    from virtual_seats vs
                ) m
            )
        )
        order by case when cc.status = 'open' then 0 else 1 end, cc.created_at desc
    ), '[]'::jsonb) into v_calls
    from public.capital_calls cc
    where cc.project_id = p_project_id and cc.status <> 'cancelled';

    return v_calls;
end;
$$;

-- ============================================================================
-- 5. INVITES, EMAIL CLAIMING, AND JOIN APPROVAL WITH PLACEHOLDER SEAT BINDING
-- ============================================================================

drop function if exists public.create_project_invite(uuid, text, boolean);
drop function if exists public.create_project_invite(uuid, text, boolean, text);

create or replace function public.create_project_invite(
    p_project_id uuid,
    p_email text default null,
    p_refresh_code boolean default false,
    p_placeholder_seat_id text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_invite_code text;
    v_code_expires_at timestamptz;
    v_clean_email text := lower(nullif(trim(p_email), ''));
    v_target_user_id uuid;
    v_partner_role_id uuid;
    v_member_id uuid;
    v_existing_status text;
    v_email_invite_id uuid;
    v_invite_expires_at timestamptz;
    v_seat_uuid uuid := null;
begin
    if not public.has_project_permission(p_project_id, uid, 'member:invite') then
        raise exception 'FORBIDDEN: Missing member:invite permission';
    end if;

    if nullif(trim(coalesce(p_placeholder_seat_id, '')), '') is not null then
        v_seat_uuid := public.internal_resolve_or_create_seat(p_project_id, p_placeholder_seat_id);
        if exists (
            select 1 from public.project_placeholder_seats
            where id = v_seat_uuid and claimed_by_user_id is not null
        ) then
            raise exception 'CONFLICT: This unjoined partner seat has already been claimed';
        end if;
    end if;

    update public.project_email_invites
    set status = 'expired'
    where project_id = p_project_id and status = 'pending' and expires_at <= now();

    if p_refresh_code then
        v_invite_code := 'CSH-' || upper(substr(encode(gen_random_bytes(4), 'hex'), 1, 6));
        v_code_expires_at := now() + interval '7 days';
        update public.projects
        set invite_code = v_invite_code,
            invite_code_expires_at = v_code_expires_at
        where id = p_project_id;
    else
        select invite_code, invite_code_expires_at
        into v_invite_code, v_code_expires_at
        from public.projects
        where id = p_project_id;
    end if;

    if v_clean_email is not null then
        select id into v_partner_role_id
        from public.project_roles
        where project_id = p_project_id and name = 'Partner';

        select id into v_target_user_id
        from public.users
        where lower(email) = v_clean_email and deleted_at is null;

        v_invite_expires_at := now() + interval '7 days';

        if v_target_user_id is not null then
            select id, status into v_member_id, v_existing_status
            from public.project_members
            where project_id = p_project_id and user_id = v_target_user_id
            for update;

            if v_existing_status = 'active' then
                raise exception 'CONFLICT: This user is already an active partner in the project';
            end if;

            insert into public.project_members (
                project_id, user_id, role_id, status, invite_expires_at, pending_placeholder_seat_id
            )
            values (p_project_id, v_target_user_id, v_partner_role_id, 'invited', v_invite_expires_at, v_seat_uuid)
            on conflict (project_id, user_id) do update
                set status = case
                    when public.project_members.status in ('invited', 'pending_approval', 'rejected', 'left', 'removed') then 'invited'
                    else public.project_members.status
                end,
                invite_expires_at = v_invite_expires_at,
                pending_placeholder_seat_id = coalesce(excluded.pending_placeholder_seat_id, public.project_members.pending_placeholder_seat_id)
            returning id into v_member_id;

            update public.project_email_invites
            set status = 'claimed', claimed_user_id = v_target_user_id
            where project_id = p_project_id and lower(email) = v_clean_email and status = 'pending';

            insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
            values (
                p_project_id,
                uid,
                'member.invited',
                'project_member',
                v_member_id,
                jsonb_build_object('user_id', v_target_user_id, 'expires_at', v_invite_expires_at, 'placeholder_seat_id', v_seat_uuid)
            );

            return jsonb_build_object(
                'invite_code', v_invite_code,
                'invite_code_expires_at', v_code_expires_at,
                'invited_user_id', v_target_user_id,
                'pending_registration', false,
                'email_invite_id', null,
                'expires_at', v_invite_expires_at
            );
        else
            insert into public.project_email_invites (
                project_id, email, role_id, invited_by, status, expires_at, placeholder_seat_id
            )
            values (p_project_id, v_clean_email, v_partner_role_id, uid, 'pending', v_invite_expires_at, v_seat_uuid)
            on conflict (project_id, lower(email)) where status = 'pending' do update
                set invited_by = excluded.invited_by,
                    role_id = excluded.role_id,
                    expires_at = v_invite_expires_at,
                    placeholder_seat_id = coalesce(excluded.placeholder_seat_id, public.project_email_invites.placeholder_seat_id)
            returning id into v_email_invite_id;

            insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
            values (
                p_project_id,
                uid,
                'member.email_invited',
                'project_email_invite',
                v_email_invite_id,
                jsonb_build_object('email_invite_id', v_email_invite_id, 'expires_at', v_invite_expires_at, 'placeholder_seat_id', v_seat_uuid)
            );

            return jsonb_build_object(
                'invite_code', v_invite_code,
                'invite_code_expires_at', v_code_expires_at,
                'invited_user_id', null,
                'pending_registration', true,
                'email_invite_id', v_email_invite_id,
                'expires_at', v_invite_expires_at
            );
        end if;
    end if;

    return jsonb_build_object(
        'invite_code', v_invite_code,
        'invite_code_expires_at', v_code_expires_at,
        'invited_user_id', null,
        'pending_registration', false,
        'email_invite_id', null,
        'expires_at', null
    );
end;
$$;

create or replace function public.claim_pending_email_invites(
    p_user_id uuid,
    p_email text
)
returns void
language plpgsql
security definer
set search_path = public, extensions, pg_temp
as $$
declare
    v_email text := lower(nullif(trim(p_email), ''));
    v_inv record;
    v_member_id uuid;
    v_existing_status text;
    v_active_count integer;
begin
    update public.project_email_invites
    set status = 'expired'
    where status = 'pending' and expires_at <= now();

    if p_user_id is null or v_email is null then
        return;
    end if;

    for v_inv in
        select ei.*
        from public.project_email_invites ei
        join public.projects p on p.id = ei.project_id
        where lower(ei.email) = v_email
          and ei.status = 'pending'
          and ei.expires_at > now()
          and p.status = 'active'
        for update of ei
    loop
        select id, status into v_member_id, v_existing_status
        from public.project_members
        where project_id = v_inv.project_id and user_id = p_user_id
        for update;

        if v_member_id is null then
            insert into public.project_members (
                project_id, user_id, role_id, status, invite_expires_at, joined_at, pending_placeholder_seat_id
            )
            values (
                v_inv.project_id, p_user_id, v_inv.role_id,
                case when v_inv.auto_accept then 'active' else 'invited' end,
                case when v_inv.auto_accept then null else v_inv.expires_at end,
                case when v_inv.auto_accept then now() else null end,
                case when v_inv.auto_accept then null else v_inv.placeholder_seat_id end
            )
            returning id into v_member_id;

            insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
            values (
                v_inv.project_id,
                p_user_id,
                case when v_inv.auto_accept then 'member.auto_joined' else 'member.invite_claimed' end,
                'project_member',
                v_member_id,
                jsonb_build_object('email_invite_id', v_inv.id, 'expires_at', v_inv.expires_at, 'placeholder_seat_id', v_inv.placeholder_seat_id)
            );
        elsif v_existing_status <> 'active' then
            update public.project_members
            set status = case when v_inv.auto_accept then 'active' else 'invited' end,
                role_id = v_inv.role_id,
                joined_at = case when v_inv.auto_accept then coalesce(joined_at, now()) else joined_at end,
                invite_expires_at = case
                    when v_inv.auto_accept then null
                    else greatest(coalesce(invite_expires_at, v_inv.expires_at), v_inv.expires_at)
                end,
                pending_placeholder_seat_id = case
                    when v_inv.auto_accept then null
                    else coalesce(v_inv.placeholder_seat_id, pending_placeholder_seat_id)
                end
            where id = v_member_id;

            insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
            values (
                v_inv.project_id,
                p_user_id,
                case when v_inv.auto_accept then 'member.auto_joined' else 'member.invite_claimed' end,
                'project_member',
                v_member_id,
                jsonb_build_object('email_invite_id', v_inv.id, 'expires_at', v_inv.expires_at, 'placeholder_seat_id', v_inv.placeholder_seat_id)
            );
        end if;

        if v_inv.auto_accept then
            select count(*) into v_active_count
            from public.project_members
            where project_id = v_inv.project_id and status = 'active';
            update public.projects
            set partner_count = greatest(partner_count, v_active_count)
            where id = v_inv.project_id and partner_count is not null and partner_count < v_active_count;

            if v_inv.placeholder_seat_id is not null then
                perform public.internal_claim_placeholder_seat(
                    v_inv.project_id, v_inv.placeholder_seat_id, p_user_id, v_inv.invited_by
                );
            end if;
        end if;

        update public.project_email_invites
        set status = 'claimed',
            claimed_user_id = p_user_id
        where id = v_inv.id;
    end loop;
end;
$$;

drop function if exists public.respond_to_membership(uuid, uuid, boolean);
drop function if exists public.respond_to_membership(uuid, uuid, boolean, text);

create or replace function public.respond_to_membership(
    p_project_id uuid,
    p_member_id uuid,
    p_accept boolean,
    p_placeholder_seat_id text default null
)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_target public.project_members%rowtype;
    v_seat_uuid uuid := null;
    v_active_count integer;
begin
    select * into v_target
    from public.project_members
    where id = p_member_id and project_id = p_project_id
    for update;

    if v_target.id is null then
        raise exception 'NOT_FOUND: Membership request not found';
    end if;

    if v_target.status = 'invited' and v_target.user_id = uid then
        if p_accept and v_target.invite_expires_at is not null and v_target.invite_expires_at <= now() then
            raise exception 'CONFLICT: This invitation has expired. Ask an organizer to invite you again.';
        end if;

        v_seat_uuid := v_target.pending_placeholder_seat_id;

        update public.project_members
        set status = case when p_accept then 'active' else 'rejected' end,
            joined_at = case when p_accept then now() else null end,
            invite_expires_at = null,
            pending_placeholder_seat_id = null
        where id = p_member_id;

        if p_accept and v_seat_uuid is not null then
            perform public.internal_claim_placeholder_seat(p_project_id, v_seat_uuid, v_target.user_id, uid);
        end if;
    elsif v_target.status = 'pending_approval' and public.has_project_permission(p_project_id, uid, 'member:approve') then
        if p_accept and nullif(trim(coalesce(p_placeholder_seat_id, '')), '') is not null then
            v_seat_uuid := public.internal_resolve_or_create_seat(p_project_id, p_placeholder_seat_id);
        end if;

        update public.project_members
        set status = case when p_accept then 'active' else 'rejected' end,
            joined_at = case when p_accept then now() else null end,
            invite_expires_at = null,
            pending_placeholder_seat_id = null
        where id = p_member_id;

        if p_accept and v_seat_uuid is not null then
            perform public.internal_claim_placeholder_seat(p_project_id, v_seat_uuid, v_target.user_id, uid);
        end if;
    else
        raise exception 'FORBIDDEN: Not authorized to respond to this membership';
    end if;

    if p_accept then
        select count(*) into v_active_count
        from public.project_members
        where project_id = p_project_id and status = 'active';
        update public.projects
        set partner_count = greatest(partner_count, v_active_count)
        where id = p_project_id and partner_count is not null and partner_count < v_active_count;
    end if;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (
        p_project_id, uid,
        case when p_accept then 'member.approved' else 'member.rejected' end,
        'project_member', p_member_id,
        jsonb_build_object('user_id', v_target.user_id, 'claimed_seat_id', v_seat_uuid)
    );
end;
$$;

-- ============================================================================
-- 6. READS & REVERSAL: SUMMARY, DETAILS, ENTRIES, ENTRY DETAIL, REVERSE
-- ============================================================================

create or replace function public.get_project_summary(p_project_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_project public.projects%rowtype;
    v_vault numeric(15, 2) := 0;
    v_revenue numeric(15, 2) := 0;
    v_expenses numeric(15, 2) := 0;
    v_profit numeric(15, 2) := 0;
    v_claimed_capital numeric(15, 2) := 0;
    v_unclaimed_capital numeric(15, 2) := 0;
    v_total_capital numeric(15, 2) := 0;
    v_avg_active_capital numeric(15, 2) := 0;
    v_members jsonb;
begin
    if not exists (
        select 1 from public.project_members
        where project_id = p_project_id and user_id = uid and status = 'active'
    ) then
        raise exception 'FORBIDDEN: Not an active member of this project';
    end if;

    select * into v_project from public.projects where id = p_project_id;

    select
        coalesce(sum(case when a.code = '1010' then jel.debit - jel.credit else 0 end), 0),
        coalesce(sum(case when a.code = '4010' then jel.credit - jel.debit else 0 end), 0),
        coalesce(sum(case when a.code = '5010' then jel.debit - jel.credit else 0 end), 0),
        coalesce(sum(case when a.code = '3010' then jel.credit - jel.debit else 0 end), 0),
        coalesce(sum(case when a.code = '3030' then jel.credit - jel.debit else 0 end), 0)
    into v_vault, v_revenue, v_expenses, v_claimed_capital, v_unclaimed_capital
    from public.accounts a
    left join public.journal_entry_lines jel on jel.account_id = a.id
    where a.project_id = p_project_id;

    v_total_capital := v_claimed_capital + v_unclaimed_capital;
    v_profit := v_revenue - v_expenses;

    select coalesce(avg(cap), 0) into v_avg_active_capital
    from (
        select coalesce(sum(case when a.code = '3010' then jel.credit - jel.debit else 0 end), 0) as cap
        from public.project_members pm
        left join public.journal_entry_lines jel on jel.member_id = pm.user_id
        left join public.accounts a on a.id = jel.account_id and a.project_id = p_project_id
        where pm.project_id = p_project_id and pm.status = 'active'
        group by pm.user_id
    ) s;

    with per_member as (
        select
            pm.id as member_id,
            u.id as user_id,
            u.full_name,
            u.avatar_url,
            pm.status as member_status,
            pr.name as role_name,
            coalesce(sum(case when a.code = '3010' then jel.credit - jel.debit else 0 end), 0) as capital,
            coalesce(sum(case when a.code = '3020' then jel.debit - jel.credit else 0 end), 0) as drawings,
            coalesce(sum(case when a.code = '2010' then jel.credit - jel.debit else 0 end), 0) as advances_owed,
            coalesce(sum(case when a.code = '1030' then jel.debit - jel.credit else 0 end), 0) as cash_held
        from public.project_members pm
        join public.users u on u.id = pm.user_id
        join public.project_roles pr on pr.id = pm.role_id
        left join public.journal_entry_lines jel on jel.member_id = u.id
        left join public.accounts a on a.id = jel.account_id and a.project_id = p_project_id
        where pm.project_id = p_project_id
          and pm.status in ('active', 'left', 'removed')
        group by pm.id, u.id, u.full_name, u.avatar_url, pm.status, pr.name
    )
    select coalesce(jsonb_agg(
        jsonb_build_object(
            'member_id', member_id,
            'user_id', user_id,
            'full_name', full_name,
            'avatar_url', avatar_url,
            'status', member_status,
            'role_name', role_name,
            'capital', capital,
            'profit_share', case when v_total_capital > 0 then round((capital / v_total_capital) * v_profit, 2) else 0 end,
            'drawings', drawings,
            'advances_owed', advances_owed,
            'cash_held', cash_held,
            'net_position', round(capital + (case when v_total_capital > 0 then (capital / v_total_capital) * v_profit else 0 end) - drawings + advances_owed - cash_held, 2),
            'capital_gap', case when member_status = 'active' then round(capital - v_avg_active_capital, 2) else 0 end
        )
        order by (capital - v_avg_active_capital) desc
    ), '[]'::jsonb) into v_members from per_member;

    return jsonb_build_object(
        'project_id', v_project.id,
        'currency', v_project.currency,
        'vault_balance', v_vault,
        'is_vault_deficit', (v_vault < 0),
        'total_capital', v_total_capital,
        'unclaimed_capital', v_unclaimed_capital,
        'target_capital', v_project.target_capital,
        'total_revenue', v_revenue,
        'total_expenses', v_expenses,
        'net_profit', v_profit,
        'average_active_capital', round(v_avg_active_capital, 2),
        'members', v_members
    );
end;
$$;

create or replace function public.get_project_details(p_project_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_project public.projects%rowtype;
    v_perms jsonb;
    v_members jsonb;
    v_email_invites jsonb;
    v_unclaimed_seats jsonb;
    v_roles jsonb;
    v_all_perms jsonb;
    v_can_view_invites boolean;
begin
    if not exists (
        select 1 from public.project_members
        where project_id = p_project_id
          and user_id = uid
          and (
              status = 'active'
              or (status = 'invited' and (invite_expires_at is null or invite_expires_at > now()))
          )
    ) then
        raise exception 'FORBIDDEN: Not authorized to view this project';
    end if;

    select * into v_project from public.projects where id = p_project_id;

    select coalesce(jsonb_agg(perm.key), '[]'::jsonb) into v_perms
    from public.project_members pm
    join public.project_role_permissions prp on prp.role_id = pm.role_id
    join public.permissions perm on perm.id = prp.permission_id
    where pm.project_id = p_project_id and pm.user_id = uid and pm.status = 'active';

    v_can_view_invites := public.has_project_permission(p_project_id, uid, 'member:invite')
        or public.has_project_permission(p_project_id, uid, 'member:remove')
        or public.has_project_permission(p_project_id, uid, 'member:approve');

    select coalesce(jsonb_agg(
        jsonb_build_object(
            'member_id', pm.id,
            'user_id', u.id,
            'full_name', u.full_name,
            'email', u.email,
            'avatar_url', u.avatar_url,
            'role_id', pr.id,
            'role_name', pr.name,
            'status', pm.status,
            'joined_at', pm.joined_at,
            'invite_expires_at', pm.invite_expires_at
        )
        order by pm.created_at asc
    ), '[]'::jsonb) into v_members
    from public.project_members pm
    join public.users u on u.id = pm.user_id
    join public.project_roles pr on pr.id = pm.role_id
    where pm.project_id = p_project_id
      and not (
          pm.status = 'invited'
          and pm.invite_expires_at is not null
          and pm.invite_expires_at <= now()
      );

    if v_can_view_invites then
        select coalesce(jsonb_agg(
            jsonb_build_object(
                'id', ei.id,
                'email', ei.email,
                'role_name', pr.name,
                'expires_at', ei.expires_at,
                'created_at', ei.created_at,
                'placeholder_seat_id', ei.placeholder_seat_id
            )
            order by ei.created_at desc
        ), '[]'::jsonb) into v_email_invites
        from public.project_email_invites ei
        join public.project_roles pr on pr.id = ei.role_id
        where ei.project_id = p_project_id
          and ei.status = 'pending'
          and ei.expires_at > now();

        select coalesce(jsonb_agg(
            jsonb_build_object(
                'id', pps.id,
                'seat_number', pps.seat_number,
                'label', pps.label,
                'capital', coalesce((
                    select sum(jel.credit - jel.debit)
                    from public.journal_entry_lines jel
                    join public.accounts a on a.id = jel.account_id and a.code = '3030'
                    where a.project_id = p_project_id and jel.placeholder_seat_id = pps.id
                ), 0),
                'waived_amount', coalesce((
                    select sum(w.amount)
                    from public.capital_call_waivers w
                    where w.project_id = p_project_id and w.placeholder_seat_id = pps.id
                ), 0)
            )
            order by pps.seat_number asc, pps.created_at asc
        ), '[]'::jsonb) into v_unclaimed_seats
        from public.project_placeholder_seats pps
        where pps.project_id = p_project_id
          and pps.claimed_by_user_id is null
          and (
              exists (
                  select 1 from public.journal_entry_lines jel
                  join public.accounts a on a.id = jel.account_id and a.code = '3030'
                  where a.project_id = p_project_id and jel.placeholder_seat_id = pps.id
              )
              or exists (
                  select 1 from public.capital_call_waivers w
                  where w.project_id = p_project_id and w.placeholder_seat_id = pps.id
              )
          );
    else
        v_email_invites := '[]'::jsonb;
        v_unclaimed_seats := '[]'::jsonb;
    end if;

    select coalesce(jsonb_agg(
        jsonb_build_object(
            'id', pr.id,
            'name', pr.name,
            'is_system_default', pr.is_system_default,
            'permissions', (
                select coalesce(jsonb_agg(perm.key order by perm.key), '[]'::jsonb)
                from public.project_role_permissions prp
                join public.permissions perm on perm.id = prp.permission_id
                where prp.role_id = pr.id
            )
        )
        order by pr.is_system_default desc, pr.name asc
    ), '[]'::jsonb) into v_roles
    from public.project_roles pr
    where pr.project_id = p_project_id;

    select coalesce(jsonb_agg(
        jsonb_build_object('key', key, 'description', description, 'module', module)
        order by module asc, key asc
    ), '[]'::jsonb) into v_all_perms
    from public.permissions;

    return jsonb_build_object(
        'id', v_project.id,
        'name', v_project.name,
        'description', v_project.description,
        'project_type', v_project.project_type,
        'currency', v_project.currency,
        'color_hex', v_project.color_hex,
        'partner_count', v_project.partner_count,
        'cover_photo_key', v_project.cover_photo_key,
        'target_capital', v_project.target_capital,
        'target_end_date', v_project.target_end_date,
        'invite_code', v_project.invite_code,
        'invite_code_expires_at', v_project.invite_code_expires_at,
        'status', v_project.status,
        'created_by', v_project.created_by,
        'my_user_id', uid,
        'my_permissions', v_perms,
        'members', v_members,
        'email_invites', v_email_invites,
        'unclaimed_seats', v_unclaimed_seats,
        'roles', v_roles,
        'all_permissions', v_all_perms
    );
end;
$$;

create or replace function public.reverse_ledger_entry(
    p_project_id uuid,
    p_entry_id uuid,
    p_reason text,
    p_idempotency_key uuid default public.generate_uuidv7()
)
returns uuid
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_existing_id uuid;
    v_orig public.journal_entries%rowtype;
    v_rev_id uuid;
begin
    if coalesce(trim(p_reason), '') = '' then
        raise exception 'VALIDATION: Reversal reason is required';
    end if;

    select id into v_existing_id
    from public.journal_entries
    where project_id = p_project_id and idempotency_key = p_idempotency_key;

    if v_existing_id is not null then
        return v_existing_id;
    end if;

    select * into v_orig from public.journal_entries where id = p_entry_id and project_id = p_project_id;
    if v_orig.id is null then
        raise exception 'NOT_FOUND: Journal entry not found';
    end if;
    if v_orig.entry_type = 'reversal' then
        raise exception 'CONFLICT: A reversal entry cannot be reversed';
    end if;
    if v_orig.entry_type = 'seat_claim' then
        raise exception 'CONFLICT: A partner seat claim transfer cannot be voided';
    end if;
    if exists (select 1 from public.journal_entries where reverses_entry_id = p_entry_id) then
        raise exception 'CONFLICT: This entry has already been reversed';
    end if;

    if v_orig.created_by = uid then
        if not public.has_project_permission(p_project_id, uid, 'entry:reverse:own')
           and not public.has_project_permission(p_project_id, uid, 'entry:reverse:any') then
            raise exception 'FORBIDDEN: Missing reversal permission';
        end if;
    else
        if not public.has_project_permission(p_project_id, uid, 'entry:reverse:any') then
            raise exception 'FORBIDDEN: Missing entry:reverse:any permission';
        end if;
    end if;

    insert into public.journal_entries (
        project_id, entry_type, description, occurred_on, idempotency_key,
        reverses_entry_id, reversal_reason, created_by, client_recorded_at
    )
    values (
        p_project_id, 'reversal', 'Voided: ' || v_orig.description, v_orig.occurred_on,
        p_idempotency_key, p_entry_id, trim(p_reason), uid, now()
    )
    returning id into v_rev_id;

    insert into public.journal_entry_lines (
        journal_entry_id, account_id, member_id, placeholder_seat_id, debit, credit
    )
    select v_rev_id, account_id, member_id, placeholder_seat_id, credit, debit
    from public.journal_entry_lines
    where journal_entry_id = p_entry_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (p_project_id, uid, 'ledger.entry_reversed', 'journal_entry', v_rev_id, jsonb_build_object('reverses_entry_id', p_entry_id, 'reason', trim(p_reason)));

    return v_rev_id;
end;
$$;

create or replace function public.get_project_entries(
    p_project_id uuid,
    p_from date default null,
    p_to date default null,
    p_member_id uuid default null,
    p_entry_type text default null,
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
                    where jel.journal_entry_id = je.id and a.code = '2010' and jel.credit > 0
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
        when v_je.entry_type = 'expense' and exists (select 1 from public.journal_entry_lines jel join public.accounts a on a.id = jel.account_id where jel.journal_entry_id = v_je.id and a.code = '2010' and jel.credit > 0) then 'personal'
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

-- Expose total_expenses on project list cards and include unclaimed 3030 capital in total_capital
create or replace function public.get_projects_overview()
returns jsonb
language plpgsql
security definer
set search_path = public, extensions, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_user_email text;
    v_projects jsonb;
    v_invites jsonb;
    v_portfolio_net numeric(15, 2) := 0;
begin
    select email into v_user_email from public.users where id = uid and deleted_at is null;
    perform public.claim_pending_email_invites(uid, v_user_email);

    with user_projects as (
        select
            p.id,
            p.name,
            p.description,
            p.project_type,
            p.currency,
            p.color_hex,
            p.cover_photo_key,
            p.target_capital,
            p.target_end_date,
            p.status,
            p.created_at,
            pr.name as role_name,
            (select count(*) from public.project_members pm2 where pm2.project_id = p.id and pm2.status = 'active') as member_count,
            (
                select coalesce(sum(jel.debit - jel.credit), 0)
                from public.accounts a
                left join public.journal_entry_lines jel on jel.account_id = a.id
                where a.project_id = p.id and a.code = '1010'
            ) as vault_balance,
            (
                select coalesce(sum(jel.debit - jel.credit), 0)
                from public.accounts a
                left join public.journal_entry_lines jel on jel.account_id = a.id
                where a.project_id = p.id and a.code = '5010'
            ) as total_expenses,
            (
                select coalesce(sum(case when a.code = '3010' and jel.member_id = uid then jel.credit - jel.debit else 0 end), 0)
                from public.accounts a
                left join public.journal_entry_lines jel on jel.account_id = a.id
                where a.project_id = p.id
            ) as my_capital,
            (
                select coalesce(sum(case when a.code in ('3010', '3030') then jel.credit - jel.debit else 0 end), 0)
                from public.accounts a
                left join public.journal_entry_lines jel on jel.account_id = a.id
                where a.project_id = p.id
            ) as total_capital,
            (
                select coalesce(sum(case when a.code = '4010' then jel.credit - jel.debit when a.code = '5010' then -(jel.debit - jel.credit) else 0 end), 0)
                from public.accounts a
                left join public.journal_entry_lines jel on jel.account_id = a.id
                where a.project_id = p.id
            ) as net_profit,
            (
                select coalesce(sum(case when a.code = '3020' and jel.member_id = uid then jel.debit - jel.credit else 0 end), 0)
                from public.accounts a
                left join public.journal_entry_lines jel on jel.account_id = a.id
                where a.project_id = p.id
            ) as my_drawings,
            (
                select coalesce(sum(case when a.code = '2010' and jel.member_id = uid then jel.credit - jel.debit else 0 end), 0)
                from public.accounts a
                left join public.journal_entry_lines jel on jel.account_id = a.id
                where a.project_id = p.id
            ) as my_advances,
            (
                select coalesce(sum(case when a.code = '1030' and jel.member_id = uid then jel.debit - jel.credit else 0 end), 0)
                from public.accounts a
                left join public.journal_entry_lines jel on jel.account_id = a.id
                where a.project_id = p.id
            ) as my_cash_held
        from public.project_members pm
        join public.projects p on p.id = pm.project_id
        join public.project_roles pr on pr.id = pm.role_id
        where pm.user_id = uid and pm.status = 'active'
    ),
    scored as (
        select
            *,
            round(
                my_capital
                + (case when total_capital > 0 then (my_capital / total_capital) * net_profit else 0 end)
                - my_drawings
                + my_advances
                - my_cash_held,
                2
            ) as my_net_position
        from user_projects
    )
    select
        coalesce(sum(case when status = 'active' then my_net_position else 0 end), 0),
        coalesce(jsonb_agg(
            jsonb_build_object(
                'id', id,
                'name', name,
                'description', description,
                'project_type', project_type,
                'currency', currency,
                'color_hex', color_hex,
                'cover_photo_key', cover_photo_key,
                'target_capital', target_capital,
                'target_end_date', target_end_date,
                'status', status,
                'role_name', role_name,
                'member_count', member_count,
                'vault_balance', vault_balance,
                'total_expenses', total_expenses,
                'my_net_position', my_net_position
            )
            order by created_at desc
        ), '[]'::jsonb)
    into v_portfolio_net, v_projects
    from scored;

    select coalesce(jsonb_agg(
        jsonb_build_object(
            'member_id', pm.id,
            'project_id', p.id,
            'project_name', p.name,
            'description', p.description,
            'currency', p.currency,
            'color_hex', p.color_hex,
            'cover_photo_key', p.cover_photo_key,
            'target_capital', p.target_capital,
            'target_end_date', p.target_end_date,
            'expires_at', pm.invite_expires_at,
            'member_count', (select count(*) from public.project_members pm2 where pm2.project_id = p.id and pm2.status = 'active'),
            'partners', (
                select coalesce(jsonb_agg(
                    jsonb_build_object('user_id', u2.id, 'full_name', u2.full_name, 'avatar_url', u2.avatar_url, 'role_name', pr2.name)
                    order by pm2.created_at asc
                ), '[]'::jsonb)
                from public.project_members pm2
                join public.users u2 on u2.id = pm2.user_id
                join public.project_roles pr2 on pr2.id = pm2.role_id
                where pm2.project_id = p.id and pm2.status = 'active'
            )
        )
    ), '[]'::jsonb) into v_invites
    from public.project_members pm
    join public.projects p on p.id = pm.project_id
    where pm.user_id = uid
      and pm.status = 'invited'
      and p.status = 'active'
      and (pm.invite_expires_at is null or pm.invite_expires_at > now());

    return jsonb_build_object(
        'portfolio_net_position', round(v_portfolio_net, 2),
        'projects', v_projects,
        'pending_invites', v_invites
    );
end;
$$;
