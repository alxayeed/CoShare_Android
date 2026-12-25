-- Support recording Deposit ('capital_deposit') and Spend ('expense' with custody 'personal')
-- on behalf of unjoined placeholder seats (account 3030) as well as active partners (account 3010)
-- via the standard Quick Entry RPCs.
--
-- Permission gate: reuses the existing 'entry:reverse:any' permission ("Void/reverse/edit any
-- partner entry") so Organizers and any custom Treasurer role with that access can record entries
-- for other members without adding a new permission key.

-- ============================================================================
-- 1. INTERNAL LEDGER INSERT WITH PLACEHOLDER SEAT (3030) SUPPORT
-- ============================================================================

drop function if exists public.internal_insert_ledger_entry(
    uuid, uuid, text, text, numeric, text, date, timestamptz, uuid, text, uuid, uuid, uuid
);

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
    p_submission_id uuid default null,
    p_placeholder_seat_id text default null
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
    v_acc_3030 uuid;
    v_acc_4010 uuid;
    v_acc_5010 uuid;
    v_member_id uuid := coalesce(p_target_member_id, p_actor_id);
    v_seat_ref text := nullif(trim(coalesce(p_placeholder_seat_id, '')), '');
    v_seat_uuid uuid := null;
    v_seat_claimed_by uuid := null;
    v_seat_label text := null;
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
    if v_seat_ref is not null then
        if not (p_entry_type = 'capital_deposit' or (p_entry_type = 'expense' and p_custody = 'personal')) then
            raise exception 'VALIDATION: Only deposits or own-pocket expenses can be recorded for an unjoined placeholder seat';
        end if;
        if p_target_member_id is not null then
            raise exception 'VALIDATION: Choose either a partner or an unjoined seat, not both';
        end if;
    end if;

    select
        max(case when code = '1010' then id::text end)::uuid,
        max(case when code = '1030' then id::text end)::uuid,
        max(case when code = '2010' then id::text end)::uuid,
        max(case when code = '3010' then id::text end)::uuid,
        max(case when code = '3020' then id::text end)::uuid,
        max(case when code = '3030' then id::text end)::uuid,
        max(case when code = '4010' then id::text end)::uuid,
        max(case when code = '5010' then id::text end)::uuid
    into v_acc_1010, v_acc_1030, v_acc_2010, v_acc_3010, v_acc_3020, v_acc_3030, v_acc_4010, v_acc_5010
    from public.accounts
    where project_id = p_project_id;

    if v_seat_ref is not null then
        if v_acc_3030 is null then
            raise exception 'VALIDATION: Unclaimed partner capital account is not configured for this project';
        end if;
        v_seat_uuid := public.internal_resolve_or_create_seat(p_project_id, v_seat_ref);
        select claimed_by_user_id, label
        into v_seat_claimed_by, v_seat_label
        from public.project_placeholder_seats
        where id = v_seat_uuid;
        if v_seat_claimed_by is not null then
            raise exception 'VALIDATION: This placeholder seat has already been claimed by a partner';
        end if;
    end if;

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
            if v_seat_uuid is not null then
                insert into public.journal_entry_lines (
                    journal_entry_id, account_id, member_id, placeholder_seat_id, debit, credit
                ) values
                    (v_entry_id, v_acc_1010, null, null, p_amount, 0),
                    (v_entry_id, v_acc_3030, null, v_seat_uuid, 0, p_amount);
            else
                insert into public.journal_entry_lines (journal_entry_id, account_id, member_id, debit, credit) values
                    (v_entry_id, v_acc_1010, null, p_amount, 0),
                    (v_entry_id, v_acc_3010, v_member_id, 0, p_amount);
            end if;
        when 'expense' then
            case p_custody
                when 'vault' then
                    insert into public.journal_entry_lines (journal_entry_id, account_id, member_id, debit, credit) values
                        (v_entry_id, v_acc_5010, null, p_amount, 0),
                        (v_entry_id, v_acc_1010, null, 0, p_amount);
                when 'personal' then
                    if v_seat_uuid is not null then
                        insert into public.journal_entry_lines (
                            journal_entry_id, account_id, member_id, placeholder_seat_id, debit, credit
                        ) values
                            (v_entry_id, v_acc_5010, null, null, p_amount, 0),
                            (v_entry_id, v_acc_3030, null, v_seat_uuid, 0, p_amount);
                    else
                        insert into public.journal_entry_lines (journal_entry_id, account_id, member_id, debit, credit) values
                            (v_entry_id, v_acc_5010, null, p_amount, 0),
                            (v_entry_id, v_acc_3010, v_member_id, 0, p_amount);
                    end if;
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
    v_event_text := trim(p_description);
    if v_seat_label is not null and position(lower(v_seat_label) in lower(v_event_text)) = 0 then
        v_event_text := v_event_text || ' — for ' || v_seat_label;
    end if;
    v_event_text := v_event_text || ' (' || p_amount::text || ')';

    insert into public.project_messages (project_id, sender_id, message_type, content, referenced_entry_id)
    values (p_project_id, p_actor_id, 'ledger_event', v_event_text, v_entry_id);

    -- Audit trail
    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (
        p_project_id, p_actor_id, 'ledger.entry_posted', 'journal_entry', v_entry_id,
        jsonb_build_object(
            'entry_type', p_entry_type,
            'amount', p_amount,
            'vault_overdrawn', (v_review_flag = 'vault_overdrawn'),
            'target_member_id', p_target_member_id,
            'placeholder_seat_id', v_seat_uuid
        )
    );

    return v_entry_id;
end;
$$;

-- ============================================================================
-- 2. POST LEDGER ENTRY (GATED BY entry:reverse:any FOR ON-BEHALF ENTRIES)
-- ============================================================================

drop function if exists public.post_ledger_entry(
    uuid, uuid, text, text, numeric, text, date, timestamptz, text, uuid, uuid
);

create or replace function public.post_ledger_entry(
    p_project_id uuid,
    p_idempotency_key uuid,
    p_entry_type text,
    p_custody text,
    p_amount numeric,
    p_description text,
    p_occurred_on date default current_date,
    p_client_recorded_at timestamptz default now(),
    p_photo_key text default null,
    p_capital_call_id uuid default null,
    p_target_member_id uuid default null,
    p_placeholder_seat_id text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_existing_entry_id uuid;
    v_existing_sub_id uuid;
    v_member_status text;
    v_project_status text;
    v_hold_reason text;
    v_sub_id uuid;
    v_entry_id uuid;
    v_seat_ref text := nullif(trim(coalesce(p_placeholder_seat_id, '')), '');
begin
    -- 1. Idempotency check across both journal_entries and entry_submissions
    select id into v_existing_entry_id
    from public.journal_entries
    where project_id = p_project_id and idempotency_key = p_idempotency_key;

    if v_existing_entry_id is not null then
        return jsonb_build_object('status', 'posted', 'entry_id', v_existing_entry_id);
    end if;

    select id into v_existing_sub_id
    from public.entry_submissions
    where project_id = p_project_id and idempotency_key = p_idempotency_key;

    if v_existing_sub_id is not null then
        return jsonb_build_object('status', 'held', 'submission_id', v_existing_sub_id);
    end if;

    -- 2. Verify membership history
    select status into v_member_status
    from public.project_members
    where project_id = p_project_id and user_id = uid;

    if v_member_status is null or v_member_status in ('invited', 'pending_approval', 'rejected') then
        raise exception 'FORBIDDEN: User is not a member of this project';
    end if;

    -- 3. Validate on-behalf target & permission (reusing entry:reverse:any)
    if v_seat_ref is not null then
        if not (p_entry_type = 'capital_deposit' or (p_entry_type = 'expense' and p_custody = 'personal')) then
            raise exception 'VALIDATION: Only deposits or own-pocket expenses can be recorded for an unjoined placeholder seat';
        end if;
        if p_target_member_id is not null then
            raise exception 'VALIDATION: Choose either a partner or an unjoined seat, not both';
        end if;
        if not public.has_project_permission(p_project_id, uid, 'entry:reverse:any') then
            raise exception 'FORBIDDEN: Missing entry:reverse:any permission to record entries for other members';
        end if;
    elsif p_entry_type in ('capital_deposit', 'expense')
          and p_target_member_id is not null
          and p_target_member_id <> uid then
        if not public.has_project_permission(p_project_id, uid, 'entry:reverse:any') then
            raise exception 'FORBIDDEN: Missing entry:reverse:any permission to record entries for other members';
        end if;
        if not exists (
            select 1 from public.project_members
            where project_id = p_project_id
              and user_id = p_target_member_id
              and status = 'active'
        ) then
            raise exception 'NOT_FOUND: Target partner is not an active member of this project';
        end if;
    end if;

    select status into v_project_status from public.projects where id = p_project_id;

    -- 4. Hold for Owner approval if author is no longer active or project is archived (Rule 6)
    if v_project_status = 'archived' or v_member_status <> 'active' then
        v_hold_reason := case when v_project_status = 'archived' then 'project_archived' else 'author_inactive' end;

        insert into public.entry_submissions (
            project_id, submitted_by, idempotency_key, payload, client_recorded_at, hold_reason
        )
        values (
            p_project_id, uid, p_idempotency_key,
            jsonb_build_object(
                'entry_type', p_entry_type,
                'custody', p_custody,
                'amount', p_amount,
                'description', p_description,
                'occurred_on', p_occurred_on,
                'photo_key', p_photo_key,
                'capital_call_id', p_capital_call_id,
                'target_member_id', p_target_member_id,
                'placeholder_seat_id', v_seat_ref
            ),
            coalesce(p_client_recorded_at, now()),
            v_hold_reason
        )
        returning id into v_sub_id;

        insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
        values (p_project_id, uid, 'ledger.entry_held', 'entry_submission', v_sub_id, jsonb_build_object('hold_reason', v_hold_reason));

        return jsonb_build_object('status', 'held', 'submission_id', v_sub_id, 'hold_reason', v_hold_reason);
    end if;

    -- 5. Active member posts immediately
    v_entry_id := public.internal_insert_ledger_entry(
        p_project_id, uid, p_entry_type, p_custody, p_amount, p_description,
        p_occurred_on, p_client_recorded_at, p_idempotency_key, p_photo_key,
        p_capital_call_id, p_target_member_id, null, v_seat_ref
    );

    return jsonb_build_object('status', 'posted', 'entry_id', v_entry_id);
end;
$$;

-- ============================================================================
-- 3. EDIT LEDGER ENTRY WITH PLACEHOLDER SEAT & ATTRIBUTION PRESERVATION
-- ============================================================================

drop function if exists public.edit_ledger_entry(
    uuid, uuid, uuid, text, text, numeric, text, date, text, uuid, uuid
);

create or replace function public.edit_ledger_entry(
    p_project_id uuid,
    p_entry_id uuid,
    p_new_idempotency_key uuid,
    p_entry_type text,
    p_custody text,
    p_amount numeric,
    p_description text,
    p_occurred_on date,
    p_photo_key text default null,
    p_capital_call_id uuid default null,
    p_target_member_id uuid default null,
    p_placeholder_seat_id text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_existing_new_id uuid;
    v_existing_rev_id uuid;
    v_orig_creator_id uuid;
    v_orig_member_id uuid;
    v_orig_seat_id uuid;
    v_orig_payer_id uuid;
    v_rev_id uuid;
    v_new_id uuid;
    v_effective_actor uuid;
    v_effective_target uuid := null;
    v_effective_seat text := null;
    v_seat_ref text := nullif(trim(coalesce(p_placeholder_seat_id, '')), '');
    v_supports_seat boolean := (p_entry_type = 'capital_deposit' or (p_entry_type = 'expense' and p_custody = 'personal'));
begin
    select id into v_existing_new_id
    from public.journal_entries
    where project_id = p_project_id and idempotency_key = p_new_idempotency_key;

    if v_existing_new_id is not null then
        select id into v_existing_rev_id
        from public.journal_entries
        where reverses_entry_id = p_entry_id;

        return jsonb_build_object('reversal_entry_id', v_existing_rev_id, 'new_entry_id', v_existing_new_id);
    end if;

    select created_by into v_orig_creator_id
    from public.journal_entries
    where id = p_entry_id and project_id = p_project_id;

    select jel.member_id into v_orig_member_id
    from public.journal_entry_lines jel
    where jel.journal_entry_id = p_entry_id and jel.member_id is not null
    order by jel.credit desc, jel.debit desc
    limit 1;

    select jel.placeholder_seat_id into v_orig_seat_id
    from public.journal_entry_lines jel
    where jel.journal_entry_id = p_entry_id and jel.placeholder_seat_id is not null
    order by jel.credit desc, jel.debit desc
    limit 1;

    if p_entry_type = 'capital_settlement' then
        select jel.member_id into v_orig_payer_id
        from public.journal_entry_lines jel
        where jel.journal_entry_id = p_entry_id and jel.member_id is not null and jel.debit > 0
        limit 1;
        v_effective_actor := coalesce(v_orig_creator_id, uid);
        v_effective_target := coalesce(p_target_member_id, v_orig_payer_id);
    elsif v_seat_ref is not null then
        if not v_supports_seat then
            raise exception 'VALIDATION: Only deposits or own-pocket expenses can be recorded for an unjoined placeholder seat';
        end if;
        if not public.has_project_permission(p_project_id, uid, 'entry:reverse:any') then
            raise exception 'FORBIDDEN: Missing entry:reverse:any permission to assign an unjoined placeholder seat';
        end if;
        v_effective_actor := uid;
        v_effective_target := null;
        v_effective_seat := v_seat_ref;
    elsif p_target_member_id is not null then
        if p_entry_type in ('capital_deposit', 'expense')
           and p_target_member_id <> uid
           and p_target_member_id is distinct from v_orig_member_id then
            if not public.has_project_permission(p_project_id, uid, 'entry:reverse:any') then
                raise exception 'FORBIDDEN: Missing entry:reverse:any permission to record entries for other members';
            end if;
        end if;
        v_effective_actor := uid;
        v_effective_target := p_target_member_id;
        v_effective_seat := null;
    elsif v_orig_seat_id is not null and v_supports_seat then
        v_effective_actor := uid;
        v_effective_target := null;
        v_effective_seat := v_orig_seat_id::text;
    else
        v_effective_actor := uid;
        v_effective_target := coalesce(v_orig_member_id, v_orig_creator_id, uid);
        v_effective_seat := null;
    end if;

    v_rev_id := public.reverse_ledger_entry(p_project_id, p_entry_id, 'Edited', public.generate_uuidv7());
    v_new_id := public.internal_insert_ledger_entry(
        p_project_id, v_effective_actor, p_entry_type, p_custody, p_amount, p_description,
        p_occurred_on, now(), p_new_idempotency_key, p_photo_key,
        p_capital_call_id, v_effective_target, null, v_effective_seat
    );
    return jsonb_build_object('reversal_entry_id', v_rev_id, 'new_entry_id', v_new_id);
end;
$$;

-- ============================================================================
-- 4. DECIDE ENTRY SUBMISSION (PASS PLACEHOLDER SEAT THROUGH)
-- ============================================================================

create or replace function public.decide_entry_submission(
    p_project_id uuid,
    p_submission_id uuid,
    p_approve boolean,
    p_reason text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_sub public.entry_submissions%rowtype;
    v_entry_id uuid := null;
begin
    if not public.has_project_permission(p_project_id, uid, 'entry:approve_held') then
        raise exception 'FORBIDDEN: Missing entry:approve_held permission';
    end if;

    select * into v_sub from public.entry_submissions where id = p_submission_id and project_id = p_project_id for update;
    if v_sub.id is null then
        raise exception 'NOT_FOUND: Submission not found';
    end if;

    update public.entry_submissions
    set status = case when p_approve then 'approved' else 'declined' end,
        decided_by = uid,
        decision_reason = p_reason,
        decided_at = now()
    where id = p_submission_id;

    if p_approve then
        v_entry_id := public.internal_insert_ledger_entry(
            p_project_id,
            v_sub.submitted_by,
            v_sub.payload ->> 'entry_type',
            v_sub.payload ->> 'custody',
            (v_sub.payload ->> 'amount')::numeric,
            v_sub.payload ->> 'description',
            (v_sub.payload ->> 'occurred_on')::date,
            v_sub.client_recorded_at,
            public.generate_uuidv7(),
            v_sub.payload ->> 'photo_key',
            (v_sub.payload ->> 'capital_call_id')::uuid,
            (v_sub.payload ->> 'target_member_id')::uuid,
            p_submission_id,
            v_sub.payload ->> 'placeholder_seat_id'
        );
    end if;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (p_project_id, uid, case when p_approve then 'ledger.submission_approved' else 'ledger.submission_declined' end, 'entry_submission', p_submission_id, jsonb_build_object('entry_id', v_entry_id, 'reason', p_reason));

    return jsonb_build_object('status', case when p_approve then 'approved' else 'declined' end, 'entry_id', v_entry_id);
end;
$$;

-- ============================================================================
-- 5. EXPOSE PLACEHOLDER SEAT ID IN ENTRIES & ENTRY DETAIL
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
                    where jel.journal_entry_id = je.id and a.code in ('2010', '3010', '3030') and jel.credit > 0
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
                    'attributed_placeholder_seat_id', attributed_seat_id,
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
        when v_je.entry_type = 'expense' and exists (select 1 from public.journal_entry_lines jel join public.accounts a on a.id = jel.account_id where jel.journal_entry_id = v_je.id and a.code in ('2010', '3010', '3030') and jel.credit > 0) then 'personal'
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
            'placeholder_seat_id', jel.placeholder_seat_id,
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
