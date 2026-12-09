-- CoShare Phase 1A: REST API Parity RPCs & Enhanced Ledger/Overview Queries

-- ============================================================================
-- 1. ENHANCE INTERNAL LEDGER INSERT WITH PRE-INSERT REVIEW FLAG
-- ============================================================================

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
                        (v_entry_id, v_acc_2010, v_member_id, 0, p_amount);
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
                (v_entry_id, v_acc_2010, v_member_id, p_amount, 0),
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

-- ============================================================================
-- 2. IDEMPOTENT & CONFLICT-SAFE REVERSAL / EDIT
-- ============================================================================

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

    insert into public.journal_entry_lines (journal_entry_id, account_id, member_id, debit, credit)
    select v_rev_id, account_id, member_id, credit, debit
    from public.journal_entry_lines
    where journal_entry_id = p_entry_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (p_project_id, uid, 'ledger.entry_reversed', 'journal_entry', v_rev_id, jsonb_build_object('reverses_entry_id', p_entry_id, 'reason', trim(p_reason)));

    return v_rev_id;
end;
$$;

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
    p_target_member_id uuid default null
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
    v_rev_id uuid;
    v_new_id uuid;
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

    v_rev_id := public.reverse_ledger_entry(p_project_id, p_entry_id, 'Edited', public.generate_uuidv7());
    v_new_id := public.internal_insert_ledger_entry(
        p_project_id, uid, p_entry_type, p_custody, p_amount, p_description,
        p_occurred_on, now(), p_new_idempotency_key, p_photo_key,
        p_capital_call_id, p_target_member_id, null
    );
    return jsonb_build_object('reversal_entry_id', v_rev_id, 'new_entry_id', v_new_id);
end;
$$;

-- ============================================================================
-- 3. ENHANCED PROJECTS OVERVIEW & INVITE PREVIEW
-- ============================================================================

create or replace function public.get_projects_overview()
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_projects jsonb;
    v_invites jsonb;
    v_portfolio_net numeric(15, 2) := 0;
begin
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
                select coalesce(sum(case when a.code = '3010' and jel.member_id = uid then jel.credit - jel.debit else 0 end), 0)
                from public.accounts a
                left join public.journal_entry_lines jel on jel.account_id = a.id
                where a.project_id = p.id
            ) as my_capital,
            (
                select coalesce(sum(case when a.code = '3010' then jel.credit - jel.debit else 0 end), 0)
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
    where pm.user_id = uid and pm.status = 'invited';

    return jsonb_build_object(
        'portfolio_net_position', round(v_portfolio_net, 2),
        'projects', v_projects,
        'pending_invites', v_invites
    );
end;
$$;

create or replace function public.get_invite_preview(p_invite_code text)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_project public.projects%rowtype;
    v_my_status text;
    v_partners jsonb;
begin
    select * into v_project
    from public.projects
    where upper(invite_code) = upper(trim(p_invite_code)) and status = 'active';

    if v_project.id is null then
        raise exception 'NOT_FOUND: Invalid or archived invite code';
    end if;

    select status into v_my_status
    from public.project_members
    where project_id = v_project.id and user_id = uid;

    select coalesce(jsonb_agg(
        jsonb_build_object('user_id', u.id, 'full_name', u.full_name, 'avatar_url', u.avatar_url, 'role_name', pr.name)
        order by pm.created_at asc
    ), '[]'::jsonb) into v_partners
    from public.project_members pm
    join public.users u on u.id = pm.user_id
    join public.project_roles pr on pr.id = pm.role_id
    where pm.project_id = v_project.id and pm.status = 'active';

    return jsonb_build_object(
        'project_id', v_project.id,
        'project_name', v_project.name,
        'description', v_project.description,
        'currency', v_project.currency,
        'color_hex', v_project.color_hex,
        'cover_photo_key', v_project.cover_photo_key,
        'target_capital', v_project.target_capital,
        'target_end_date', v_project.target_end_date,
        'my_membership_status', v_my_status,
        'partners', v_partners
    );
end;
$$;

-- ============================================================================
-- 4. ENHANCED PROJECT DETAILS (INCLUDING RBAC MATRIX)
-- ============================================================================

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
    v_roles jsonb;
    v_all_perms jsonb;
begin
    if not exists (
        select 1 from public.project_members
        where project_id = p_project_id and user_id = uid and status in ('active', 'invited')
    ) then
        raise exception 'FORBIDDEN: Not authorized to view this project';
    end if;

    select * into v_project from public.projects where id = p_project_id;

    select coalesce(jsonb_agg(perm.key), '[]'::jsonb) into v_perms
    from public.project_members pm
    join public.project_role_permissions prp on prp.role_id = pm.role_id
    join public.permissions perm on perm.id = prp.permission_id
    where pm.project_id = p_project_id and pm.user_id = uid and pm.status = 'active';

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
            'joined_at', pm.joined_at
        )
        order by pm.created_at asc
    ), '[]'::jsonb) into v_members
    from public.project_members pm
    join public.users u on u.id = pm.user_id
    join public.project_roles pr on pr.id = pm.role_id
    where pm.project_id = p_project_id;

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
        'cover_photo_key', v_project.cover_photo_key,
        'target_capital', v_project.target_capital,
        'target_end_date', v_project.target_end_date,
        'invite_code', v_project.invite_code,
        'status', v_project.status,
        'created_by', v_project.created_by,
        'my_user_id', uid,
        'my_permissions', v_perms,
        'members', v_members,
        'roles', v_roles,
        'all_permissions', v_all_perms
    );
end;
$$;

-- ============================================================================
-- 5. FILTERED LEDGER FEED, SUBTOTALS & ENTRY DETAIL
-- ============================================================================

drop function if exists public.get_project_entries(uuid, boolean, int, int);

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
            ) as attributed_member_id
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
        select b.*, tu.full_name as attributed_member_name
        from base b
        left join public.users tu on tu.id = b.attributed_member_id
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
            'member_name', mu.full_name,
            'debit', jel.debit,
            'credit', jel.credit
        )
        order by jel.debit desc, jel.credit desc
    ), '[]'::jsonb) into v_lines
    from public.journal_entry_lines jel
    join public.accounts a on a.id = jel.account_id
    left join public.users mu on mu.id = jel.member_id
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
-- 6. CAPITAL CALLS & HELD ENTRY SUBMISSIONS READS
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
begin
    if not exists (
        select 1 from public.project_members
        where project_id = p_project_id and user_id = uid and status = 'active'
    ) then
        raise exception 'FORBIDDEN: Not an active member';
    end if;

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
                        'member_id', (elem ->> 'member_id')::uuid,
                        'full_name', coalesce(u.full_name, 'Partner'),
                        'avatar_url', u.avatar_url,
                        'capital_before', (elem ->> 'capital_before')::numeric,
                        'due', (elem ->> 'due')::numeric,
                        'paid', coalesce((
                            select sum(jel.credit - jel.debit)
                            from public.journal_entries je
                            join public.journal_entry_lines jel on jel.journal_entry_id = je.id
                            join public.accounts a on a.id = jel.account_id
                            where je.project_id = p_project_id
                              and je.capital_call_id = cc.id
                              and a.code = '3010'
                              and jel.member_id = (elem ->> 'member_id')::uuid
                              and not exists (select 1 from public.journal_entries r where r.reverses_entry_id = je.id)
                        ), 0),
                        'remaining', greatest(
                            0,
                            (elem ->> 'due')::numeric - coalesce((
                                select sum(jel.credit - jel.debit)
                                from public.journal_entries je
                                join public.journal_entry_lines jel on jel.journal_entry_id = je.id
                                join public.accounts a on a.id = jel.account_id
                                where je.project_id = p_project_id
                                  and je.capital_call_id = cc.id
                                  and a.code = '3010'
                                  and jel.member_id = (elem ->> 'member_id')::uuid
                                  and not exists (select 1 from public.journal_entries r where r.reverses_entry_id = je.id)
                            ), 0)
                        )
                    )
                ), '[]'::jsonb)
                from jsonb_array_elements(cc.member_dues) elem
                left join public.users u on u.id = (elem ->> 'member_id')::uuid
            )
        )
        order by case when cc.status = 'open' then 0 else 1 end, cc.created_at desc
    ), '[]'::jsonb) into v_calls
    from public.capital_calls cc
    where cc.project_id = p_project_id;

    return v_calls;
end;
$$;

create or replace function public.get_entry_submissions(p_project_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_can_approve boolean := public.has_project_permission(p_project_id, uid, 'entry:approve_held');
    v_rows jsonb;
begin
    if not exists (
        select 1 from public.project_members
        where project_id = p_project_id and user_id = uid
    ) then
        raise exception 'FORBIDDEN: Not a member of this project';
    end if;

    select coalesce(jsonb_agg(
        jsonb_build_object(
            'id', es.id,
            'project_id', es.project_id,
            'submitted_by', es.submitted_by,
            'submitted_by_name', u.full_name,
            'payload', es.payload,
            'client_recorded_at', es.client_recorded_at,
            'hold_reason', es.hold_reason,
            'status', es.status,
            'decided_by', es.decided_by,
            'decision_reason', es.decision_reason,
            'decided_at', es.decided_at,
            'created_at', es.created_at
        )
        order by es.created_at desc
    ), '[]'::jsonb) into v_rows
    from public.entry_submissions es
    join public.users u on u.id = es.submitted_by
    where es.project_id = p_project_id
      and (v_can_approve or es.submitted_by = uid);

    return v_rows;
end;
$$;

-- ============================================================================
-- 7. CHAT MESSAGES WITH REFERENCED ENTRY & READ RECEIPTS
-- ============================================================================

create or replace function public.get_project_messages(
    p_project_id uuid,
    p_after_id uuid default null,
    p_limit int default 50
)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_after_created_at timestamptz := null;
    v_messages jsonb;
begin
    if not exists (
        select 1 from public.project_members
        where project_id = p_project_id and user_id = uid and status = 'active'
    ) then
        raise exception 'FORBIDDEN: Not an active member';
    end if;

    if p_after_id is not null then
        select created_at into v_after_created_at
        from public.project_messages
        where id = p_after_id and project_id = p_project_id;
    end if;

    with selected as (
        select m.*
        from public.project_messages m
        where m.project_id = p_project_id
          and (
              v_after_created_at is null
              or (m.created_at, m.id) > (v_after_created_at, p_after_id)
          )
        order by
            case when v_after_created_at is null then m.created_at end desc,
            case when v_after_created_at is not null then m.created_at end asc,
            m.id asc
        limit p_limit
    )
    select coalesce(jsonb_agg(
        jsonb_build_object(
            'id', m.id,
            'project_id', m.project_id,
            'sender_id', m.sender_id,
            'sender_name', u.full_name,
            'sender_avatar_url', u.avatar_url,
            'message_type', m.message_type,
            'content', m.content,
            'referenced_entry_id', m.referenced_entry_id,
            'referenced_entry', case when je.id is not null then jsonb_build_object(
                'id', je.id,
                'entry_type', je.entry_type,
                'description', je.description,
                'amount', (select coalesce(sum(jel.debit), 0) from public.journal_entry_lines jel where jel.journal_entry_id = je.id)
            ) else null end,
            'read_by', (
                select coalesce(jsonb_agg(
                    jsonb_build_object('user_id', ru.id, 'full_name', ru.full_name, 'avatar_url', ru.avatar_url)
                ), '[]'::jsonb)
                from public.project_members rpm
                join public.users ru on ru.id = rpm.user_id
                join public.project_messages rmsg on rmsg.id = rpm.last_read_message_id
                where rpm.project_id = p_project_id
                  and rpm.status = 'active'
                  and rpm.user_id <> m.sender_id
                  and (rmsg.created_at, rmsg.id) >= (m.created_at, m.id)
            ),
            'created_at', m.created_at
        )
        order by m.created_at asc, m.id asc
    ), '[]'::jsonb) into v_messages
    from selected m
    join public.users u on u.id = m.sender_id
    left join public.journal_entries je on je.id = m.referenced_entry_id;

    return v_messages;
end;
$$;
