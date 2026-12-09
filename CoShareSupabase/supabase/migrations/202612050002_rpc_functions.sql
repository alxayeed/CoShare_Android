-- CoShare Phase 1A: Transactional SECURITY DEFINER RPCs

-- ============================================================================
-- HELPER FUNCTIONS
-- ============================================================================

create or replace function public.require_auth_user()
returns uuid
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := auth.uid();
begin
    if uid is null then
        raise exception 'UNAUTHORIZED: Authentication required';
    end if;
    return uid;
end;
$$;

create or replace function public.has_project_permission(
    p_project_id uuid,
    p_user_id uuid,
    p_permission_key text
)
returns boolean
language sql
stable
security definer
set search_path = public, pg_temp
as $$
    select exists (
        select 1
        from public.project_members pm
        join public.project_role_permissions prp on prp.role_id = pm.role_id
        join public.permissions perm on perm.id = prp.permission_id
        where pm.project_id = p_project_id
          and pm.user_id = p_user_id
          and pm.status = 'active'
          and perm.key = p_permission_key
    );
$$;

create or replace function public.is_project_organizer(p_project_id uuid, p_user_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public, pg_temp
as $$
    select exists (
        select 1
        from public.project_members pm
        join public.project_roles pr on pr.id = pm.role_id
        where pm.project_id = p_project_id
          and pm.user_id = p_user_id
          and pm.status = 'active'
          and pr.name = 'Organizer'
    );
$$;

-- ============================================================================
-- USER PROFILE, DEVICES & ACCOUNT DELETION
-- ============================================================================

create or replace function public.get_my_profile()
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    result jsonb;
begin
    select jsonb_build_object(
        'id', u.id,
        'email', u.email,
        'phone_country_code', u.phone_country_code,
        'phone', u.phone,
        'full_name', u.full_name,
        'bio', u.bio,
        'avatar_url', u.avatar_url,
        'created_at', u.created_at
    ) into result
    from public.users u
    where u.id = uid and u.deleted_at is null;

    if result is null then
        raise exception 'NOT_FOUND: User profile not found';
    end if;
    return result;
end;
$$;

create or replace function public.update_my_profile(
    p_full_name text default null,
    p_phone_country_code text default null,
    p_phone text default null,
    p_bio text default null,
    p_avatar_url text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    result jsonb;
begin
    update public.users
    set full_name = coalesce(nullif(trim(p_full_name), ''), full_name),
        phone_country_code = coalesce(p_phone_country_code, phone_country_code),
        phone = case when p_phone is null then phone else nullif(trim(p_phone), '') end,
        bio = coalesce(p_bio, bio),
        avatar_url = coalesce(p_avatar_url, avatar_url),
        updated_at = now()
    where id = uid and deleted_at is null
    returning jsonb_build_object(
        'id', id,
        'email', email,
        'phone_country_code', phone_country_code,
        'phone', phone,
        'full_name', full_name,
        'bio', bio,
        'avatar_url', avatar_url,
        'created_at', created_at
    ) into result;

    return result;
end;
$$;

create or replace function public.upsert_my_device(
    p_fcm_token text,
    p_platform text default 'android'
)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
begin
    insert into public.user_devices (user_id, fcm_token, platform, updated_at)
    values (uid, p_fcm_token, p_platform, now())
    on conflict (fcm_token) do update
        set user_id = excluded.user_id,
            platform = excluded.platform,
            updated_at = now();
end;
$$;

create or replace function public.delete_my_account()
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    owns_active boolean;
begin
    select exists (
        select 1
        from public.project_members pm
        join public.project_roles pr on pr.id = pm.role_id
        join public.projects p on p.id = pm.project_id
        where pm.user_id = uid
          and pm.status = 'active'
          and pr.name = 'Organizer'
          and p.status = 'active'
    ) into owns_active;

    if owns_active then
        raise exception 'CONFLICT: Transfer ownership or archive active projects before deleting your account';
    end if;

    delete from public.user_auth_providers where user_id = uid;
    delete from public.user_devices where user_id = uid;
    delete from public.refresh_tokens where user_id = uid;

    update public.project_members
    set status = 'left'
    where user_id = uid and status in ('active', 'invited', 'pending_approval');

    update public.users
    set full_name = 'Deleted user',
        email = null,
        phone_country_code = null,
        phone = null,
        password_hash = null,
        bio = null,
        avatar_url = null,
        deleted_at = now(),
        updated_at = now()
    where id = uid;
end;
$$;

-- ============================================================================
-- PROJECT MANAGEMENT & INVITES
-- ============================================================================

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
set search_path = public, pg_temp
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

    -- Seed Chart of Accounts
    insert into public.accounts (project_id, code, name, account_type, normal_balance) values
        (v_project_id, '1010', 'Project Cash Vault', 'asset', 'debit'),
        (v_project_id, '1030', 'Member Cash Custody', 'asset', 'debit'),
        (v_project_id, '2010', 'Member Advances Payable', 'liability', 'credit'),
        (v_project_id, '3010', 'Contributed Capital', 'equity', 'credit'),
        (v_project_id, '3020', 'Member Drawings', 'equity', 'debit'),
        (v_project_id, '4010', 'Sales Revenue', 'revenue', 'credit'),
        (v_project_id, '5010', 'Operational Expenses', 'expense', 'debit');

    -- Seed Organizer & Partner Roles
    insert into public.project_roles (project_id, name, is_system_default)
    values (v_project_id, 'Organizer', true)
    returning id into v_org_role_id;

    insert into public.project_roles (project_id, name, is_system_default)
    values (v_project_id, 'Partner', true)
    returning id into v_partner_role_id;

    -- Organizer gets all 15 permissions
    insert into public.project_role_permissions (role_id, permission_id)
    select v_org_role_id, id from public.permissions;

    -- Partner gets partner permissions
    insert into public.project_role_permissions (role_id, permission_id)
    select v_partner_role_id, id
    from public.permissions
    where key in ('entry:create:personal', 'entry:create:vault', 'entry:reverse:own', 'chat:send', 'audit:view');

    -- Creator joins as active Organizer
    insert into public.project_members (project_id, user_id, role_id, status, joined_at)
    values (v_project_id, uid, v_org_role_id, 'active', now());

    -- Audit log
    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (
        v_project_id, uid, 'project.created', 'project', v_project_id,
        jsonb_build_object('name', trim(p_name), 'currency', coalesce(p_currency, 'BDT'), 'color_hex', coalesce(p_color_hex, '#0891B2'))
    );

    return jsonb_build_object('id', v_project_id, 'invite_code', v_invite_code);
end;
$$;

create or replace function public.update_project(
    p_project_id uuid,
    p_name text default null,
    p_description text default null,
    p_color_hex text default null,
    p_cover_photo_key text default null,
    p_target_capital numeric default null,
    p_target_end_date date default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_before jsonb;
    v_after jsonb;
begin
    if not public.has_project_permission(p_project_id, uid, 'project:update') then
        raise exception 'FORBIDDEN: Missing project:update permission';
    end if;

    select to_jsonb(p.*) into v_before from public.projects p where id = p_project_id for update;
    if v_before is null then
        raise exception 'NOT_FOUND: Project not found';
    end if;

    update public.projects
    set name = coalesce(nullif(trim(p_name), ''), name),
        description = coalesce(p_description, description),
        color_hex = coalesce(p_color_hex, color_hex),
        cover_photo_key = coalesce(p_cover_photo_key, cover_photo_key),
        target_capital = coalesce(p_target_capital, target_capital),
        target_end_date = coalesce(p_target_end_date, target_end_date)
    where id = p_project_id
    returning to_jsonb(projects.*) into v_after;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, before_state, after_state)
    values (p_project_id, uid, 'project.updated', 'project', p_project_id, v_before, v_after);

    return v_after;
end;
$$;

create or replace function public.archive_project(p_project_id uuid)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
begin
    if not public.has_project_permission(p_project_id, uid, 'project:archive') then
        raise exception 'FORBIDDEN: Missing project:archive permission';
    end if;

    update public.projects set status = 'archived' where id = p_project_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id)
    values (p_project_id, uid, 'project.archived', 'project', p_project_id);
end;
$$;

create or replace function public.transfer_ownership(p_project_id uuid, p_new_owner_user_id uuid)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_org_role_id uuid;
    v_partner_role_id uuid;
begin
    if not public.is_project_organizer(p_project_id, uid) then
        raise exception 'FORBIDDEN: Only an active Organizer can transfer ownership';
    end if;

    if not exists (
        select 1 from public.project_members
        where project_id = p_project_id and user_id = p_new_owner_user_id and status = 'active'
    ) then
        raise exception 'VALIDATION: Target user must be an active member';
    end if;

    select id into v_org_role_id from public.project_roles where project_id = p_project_id and name = 'Organizer';
    select id into v_partner_role_id from public.project_roles where project_id = p_project_id and name = 'Partner';

    update public.project_members set role_id = v_org_role_id where project_id = p_project_id and user_id = p_new_owner_user_id;
    update public.project_members set role_id = v_partner_role_id where project_id = p_project_id and user_id = uid;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (p_project_id, uid, 'project.ownership_transferred', 'project', p_project_id, jsonb_build_object('new_owner_id', p_new_owner_user_id));
end;
$$;

create or replace function public.create_project_invite(
    p_project_id uuid,
    p_email text default null,
    p_refresh_code boolean default false
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_invite_code text;
    v_target_user_id uuid;
    v_partner_role_id uuid;
    v_member_id uuid;
begin
    if not public.has_project_permission(p_project_id, uid, 'member:invite') then
        raise exception 'FORBIDDEN: Missing member:invite permission';
    end if;

    if p_refresh_code then
        v_invite_code := 'CSH-' || upper(substr(encode(gen_random_bytes(4), 'hex'), 1, 6));
        update public.projects set invite_code = v_invite_code where id = p_project_id;
    else
        select invite_code into v_invite_code from public.projects where id = p_project_id;
    end if;

    if nullif(trim(p_email), '') is not null then
        select id into v_target_user_id
        from public.users
        where lower(email) = lower(trim(p_email)) and deleted_at is null;

        if v_target_user_id is null then
            raise exception 'NOT_FOUND: No registered CoShare user with that email';
        end if;

        select id into v_partner_role_id from public.project_roles where project_id = p_project_id and name = 'Partner';

        insert into public.project_members (project_id, user_id, role_id, status)
        values (p_project_id, v_target_user_id, v_partner_role_id, 'invited')
        on conflict (project_id, user_id) do update
            set status = case
                when public.project_members.status in ('rejected', 'left', 'removed') then 'invited'
                else public.project_members.status
            end
        returning id into v_member_id;

        insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
        values (p_project_id, uid, 'member.invited', 'project_member', v_member_id, jsonb_build_object('user_id', v_target_user_id));
    end if;

    return jsonb_build_object('invite_code', v_invite_code, 'invited_user_id', v_target_user_id);
end;
$$;

create or replace function public.join_project_by_code(p_invite_code text)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_project_id uuid;
    v_project_name text;
    v_partner_role_id uuid;
    v_member_id uuid;
begin
    select id, name into v_project_id, v_project_name
    from public.projects
    where upper(invite_code) = upper(trim(p_invite_code)) and status = 'active';

    if v_project_id is null then
        raise exception 'NOT_FOUND: Invalid or archived invite code';
    end if;

    select id into v_partner_role_id from public.project_roles where project_id = v_project_id and name = 'Partner';

    insert into public.project_members (project_id, user_id, role_id, status)
    values (v_project_id, uid, v_partner_role_id, 'pending_approval')
    on conflict (project_id, user_id) do update
        set status = case
            when public.project_members.status = 'active' then 'active'
            when public.project_members.status = 'invited' then 'active'
            else 'pending_approval'
        end,
        joined_at = case
            when public.project_members.status = 'invited' then now()
            else public.project_members.joined_at
        end
    returning id into v_member_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id)
    values (v_project_id, uid, 'member.join_requested', 'project_member', v_member_id);

    return jsonb_build_object('project_id', v_project_id, 'project_name', v_project_name, 'member_id', v_member_id);
end;
$$;

create or replace function public.respond_to_membership(
    p_project_id uuid,
    p_member_id uuid,
    p_accept boolean
)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_target public.project_members%rowtype;
begin
    select * into v_target from public.project_members where id = p_member_id and project_id = p_project_id for update;
    if v_target.id is null then
        raise exception 'NOT_FOUND: Membership request not found';
    end if;

    if v_target.status = 'invited' and v_target.user_id = uid then
        update public.project_members
        set status = case when p_accept then 'active' else 'rejected' end,
            joined_at = case when p_accept then now() else null end
        where id = p_member_id;
    elsif v_target.status = 'pending_approval' and public.has_project_permission(p_project_id, uid, 'member:approve') then
        update public.project_members
        set status = case when p_accept then 'active' else 'rejected' end,
            joined_at = case when p_accept then now() else null end
        where id = p_member_id;
    else
        raise exception 'FORBIDDEN: Not authorized to respond to this membership';
    end if;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (p_project_id, uid, case when p_accept then 'member.approved' else 'member.rejected' end, 'project_member', p_member_id, jsonb_build_object('user_id', v_target.user_id));
end;
$$;

create or replace function public.remove_or_leave_member(
    p_project_id uuid,
    p_member_id uuid
)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_target public.project_members%rowtype;
    v_is_self boolean;
    v_is_organizer boolean;
begin
    select * into v_target from public.project_members where id = p_member_id and project_id = p_project_id for update;
    if v_target.id is null then
        raise exception 'NOT_FOUND: Member not found';
    end if;

    v_is_self := (v_target.user_id = uid);
    v_is_organizer := public.is_project_organizer(p_project_id, v_target.user_id);

    if v_is_self and v_is_organizer then
        raise exception 'CONFLICT: Transfer ownership or archive the project before leaving';
    end if;

    if not v_is_self and not public.has_project_permission(p_project_id, uid, 'member:remove') then
        raise exception 'FORBIDDEN: Missing member:remove permission';
    end if;

    update public.project_members
    set status = case when v_is_self then 'left' else 'removed' end
    where id = p_member_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (p_project_id, uid, case when v_is_self then 'member.left' else 'member.removed' end, 'project_member', p_member_id, jsonb_build_object('user_id', v_target.user_id));
end;
$$;

-- ============================================================================
-- DOUBLE-ENTRY LEDGER CORE (INTERNAL + PUBLIC RPCS)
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
    v_vault_balance numeric(15, 2);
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
        max(case when code = '1010' then id end),
        max(case when code = '1030' then id end),
        max(case when code = '2010' then id end),
        max(case when code = '3010' then id end),
        max(case when code = '3020' then id end),
        max(case when code = '4010' then id end),
        max(case when code = '5010' then id end)
    into v_acc_1010, v_acc_1030, v_acc_2010, v_acc_3010, v_acc_3020, v_acc_4010, v_acc_5010
    from public.accounts
    where project_id = p_project_id;

    -- Lock vault account row for concurrency safety
    perform 1 from public.accounts where id = v_acc_1010 for update;

    insert into public.journal_entries (
        project_id, entry_type, description, occurred_on, photo_key,
        capital_call_id, idempotency_key, created_by, client_recorded_at, submission_id
    )
    values (
        p_project_id, p_entry_type, trim(p_description), coalesce(p_occurred_on, current_date),
        p_photo_key, p_capital_call_id, p_idempotency_key, p_actor_id,
        coalesce(p_client_recorded_at, now()), p_submission_id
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

    -- Check vault deficit flag
    select coalesce(sum(debit - credit), 0) into v_vault_balance
    from public.journal_entry_lines
    where account_id = v_acc_1010;

    -- Emit inline ledger_event for Blended Chat
    v_event_text := trim(p_description) || ' (' || p_amount::text || ')';
    insert into public.project_messages (project_id, sender_id, message_type, content, referenced_entry_id)
    values (p_project_id, p_actor_id, 'ledger_event', v_event_text, v_entry_id);

    -- Audit trail
    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (
        p_project_id, p_actor_id, 'ledger.entry_posted', 'journal_entry', v_entry_id,
        jsonb_build_object('entry_type', p_entry_type, 'amount', p_amount, 'vault_overdrawn', (v_vault_balance < 0))
    );

    return v_entry_id;
end;
$$;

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
    p_target_member_id uuid default null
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

    select status into v_project_status from public.projects where id = p_project_id;

    -- 3. Hold for Owner approval if author is no longer active or project is archived (Rule 6)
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
                'target_member_id', p_target_member_id
            ),
            coalesce(p_client_recorded_at, now()),
            v_hold_reason
        )
        returning id into v_sub_id;

        insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
        values (p_project_id, uid, 'ledger.entry_held', 'entry_submission', v_sub_id, jsonb_build_object('hold_reason', v_hold_reason));

        return jsonb_build_object('status', 'held', 'submission_id', v_sub_id, 'hold_reason', v_hold_reason);
    end if;

    -- 4. Active member posts immediately
    v_entry_id := public.internal_insert_ledger_entry(
        p_project_id, uid, p_entry_type, p_custody, p_amount, p_description,
        p_occurred_on, p_client_recorded_at, p_idempotency_key, p_photo_key,
        p_capital_call_id, p_target_member_id, null
    );

    return jsonb_build_object('status', 'posted', 'entry_id', v_entry_id);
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
    v_orig public.journal_entries%rowtype;
    v_rev_id uuid;
begin
    if coalesce(trim(p_reason), '') = '' then
        raise exception 'VALIDATION: Reversal reason is required';
    end if;

    select * into v_orig from public.journal_entries where id = p_entry_id and project_id = p_project_id;
    if v_orig.id is null then
        raise exception 'NOT_FOUND: Journal entry not found';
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
    v_rev_id uuid;
    v_new_id uuid;
begin
    v_rev_id := public.reverse_ledger_entry(p_project_id, p_entry_id, 'Edited', public.generate_uuidv7());
    v_new_id := public.internal_insert_ledger_entry(
        p_project_id, uid, p_entry_type, p_custody, p_amount, p_description,
        p_occurred_on, now(), p_new_idempotency_key, p_photo_key,
        p_capital_call_id, p_target_member_id, null
    );
    return jsonb_build_object('reversal_entry_id', v_rev_id, 'new_entry_id', v_new_id);
end;
$$;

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
            p_submission_id
        );
    end if;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (p_project_id, uid, case when p_approve then 'ledger.submission_approved' else 'ledger.submission_declined' end, 'entry_submission', p_submission_id, jsonb_build_object('entry_id', v_entry_id, 'reason', p_reason));

    return jsonb_build_object('status', case when p_approve then 'approved' else 'declined' end, 'entry_id', v_entry_id);
end;
$$;

-- ============================================================================
-- COLLECTION ROUNDS (CAPITAL CALLS)
-- ============================================================================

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
    v_avg_cap numeric(15, 2);
    v_target numeric(15, 2);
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

    with member_caps as (
        select
            pm.user_id as member_id,
            coalesce(sum(jel.credit - jel.debit), 0)::numeric(15, 2) as capital_before
        from public.project_members pm
        left join public.journal_entry_lines jel
            on jel.member_id = pm.user_id and jel.account_id = v_acc_3010
        where pm.project_id = p_project_id and pm.status = 'active'
        group by pm.user_id
    )
    select coalesce(avg(capital_before), 0) into v_avg_cap from member_caps;

    v_target := v_avg_cap + p_amount_per_member;

    with member_caps as (
        select
            pm.user_id as member_id,
            coalesce(sum(jel.credit - jel.debit), 0)::numeric(15, 2) as capital_before
        from public.project_members pm
        left join public.journal_entry_lines jel
            on jel.member_id = pm.user_id and jel.account_id = v_acc_3010
        where pm.project_id = p_project_id and pm.status = 'active'
        group by pm.user_id
    )
    select jsonb_agg(
        jsonb_build_object(
            'member_id', member_id,
            'capital_before', capital_before,
            'due', greatest(0, round(v_target - capital_before, 2))
        )
    ) into v_dues from member_caps;

    insert into public.capital_calls (project_id, title, amount_per_member, due_on, member_dues, created_by)
    values (p_project_id, trim(p_title), p_amount_per_member, p_due_on, coalesce(v_dues, '[]'::jsonb), uid)
    returning id into v_call_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (p_project_id, uid, 'capital_call.created', 'capital_call', v_call_id, jsonb_build_object('title', trim(p_title), 'amount_per_member', p_amount_per_member));

    return jsonb_build_object('id', v_call_id, 'member_dues', coalesce(v_dues, '[]'::jsonb));
end;
$$;

create or replace function public.close_capital_call(p_project_id uuid, p_call_id uuid)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
begin
    if not public.has_project_permission(p_project_id, uid, 'capital_call:manage') then
        raise exception 'FORBIDDEN: Missing capital_call:manage permission';
    end if;

    update public.capital_calls set status = 'closed' where id = p_call_id and project_id = p_project_id;
    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id)
    values (p_project_id, uid, 'capital_call.closed', 'capital_call', p_call_id);
end;
$$;

-- ============================================================================
-- READ QUERIES (SUMMARY, OVERVIEW, FEED, DETAILS, AUDIT, CHAT)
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
        coalesce(sum(case when a.code = '3010' then jel.credit - jel.debit else 0 end), 0)
    into v_vault, v_revenue, v_expenses, v_total_capital
    from public.accounts a
    left join public.journal_entry_lines jel on jel.account_id = a.id
    where a.project_id = p_project_id;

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
        'target_capital', v_project.target_capital,
        'total_revenue', v_revenue,
        'total_expenses', v_expenses,
        'net_profit', v_profit,
        'average_active_capital', round(v_avg_active_capital, 2),
        'members', v_members
    );
end;
$$;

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
begin
    select coalesce(jsonb_agg(
        jsonb_build_object(
            'id', p.id,
            'name', p.name,
            'description', p.description,
            'currency', p.currency,
            'color_hex', p.color_hex,
            'cover_photo_key', p.cover_photo_key,
            'target_capital', p.target_capital,
            'target_end_date', p.target_end_date,
            'status', p.status,
            'role_name', pr.name,
            'member_count', (select count(*) from public.project_members pm2 where pm2.project_id = p.id and pm2.status = 'active'),
            'vault_balance', (
                select coalesce(sum(jel.debit - jel.credit), 0)
                from public.accounts a
                left join public.journal_entry_lines jel on jel.account_id = a.id
                where a.project_id = p.id and a.code = '1010'
            )
        )
        order by p.created_at desc
    ), '[]'::jsonb) into v_projects
    from public.project_members pm
    join public.projects p on p.id = pm.project_id
    join public.project_roles pr on pr.id = pm.role_id
    where pm.user_id = uid and pm.status = 'active';

    select coalesce(jsonb_agg(
        jsonb_build_object(
            'member_id', pm.id,
            'project_id', p.id,
            'project_name', p.name,
            'description', p.description,
            'currency', p.currency,
            'color_hex', p.color_hex,
            'target_capital', p.target_capital,
            'member_count', (select count(*) from public.project_members pm2 where pm2.project_id = p.id and pm2.status = 'active')
        )
    ), '[]'::jsonb) into v_invites
    from public.project_members pm
    join public.projects p on p.id = pm.project_id
    where pm.user_id = uid and pm.status = 'invited';

    return jsonb_build_object('projects', v_projects, 'pending_invites', v_invites);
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

    return jsonb_build_object(
        'id', v_project.id,
        'name', v_project.name,
        'description', v_project.description,
        'currency', v_project.currency,
        'color_hex', v_project.color_hex,
        'cover_photo_key', v_project.cover_photo_key,
        'target_capital', v_project.target_capital,
        'target_end_date', v_project.target_end_date,
        'invite_code', v_project.invite_code,
        'status', v_project.status,
        'my_permissions', v_perms,
        'members', v_members
    );
end;
$$;

create or replace function public.get_project_entries(
    p_project_id uuid,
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
begin
    if not exists (
        select 1 from public.project_members
        where project_id = p_project_id and user_id = uid and status = 'active'
    ) then
        raise exception 'FORBIDDEN: Not an active member';
    end if;

    select coalesce(jsonb_agg(row_obj), '[]'::jsonb) into v_entries
    from (
        select jsonb_build_object(
            'id', je.id,
            'entry_type', je.entry_type,
            'description', je.description,
            'occurred_on', je.occurred_on,
            'photo_key', je.photo_key,
            'capital_call_id', je.capital_call_id,
            'created_by', je.created_by,
            'created_by_name', u.full_name,
            'client_recorded_at', je.client_recorded_at,
            'created_at', je.created_at,
            'reverses_entry_id', je.reverses_entry_id,
            'reversal_reason', je.reversal_reason,
            'is_voided', exists (select 1 from public.journal_entries r where r.reverses_entry_id = je.id),
            'amount', (select coalesce(sum(debit), 0) from public.journal_entry_lines where journal_entry_id = je.id)
        ) as row_obj
        from public.journal_entries je
        join public.users u on u.id = je.created_by
        where je.project_id = p_project_id
          and (p_include_voided or (je.entry_type <> 'reversal' and not exists (select 1 from public.journal_entries r where r.reverses_entry_id = je.id)))
        order by je.occurred_on desc, je.client_recorded_at desc, je.created_at desc
        limit p_limit offset p_offset
    ) q;

    return v_entries;
end;
$$;

create or replace function public.get_audit_logs(p_project_id uuid, p_limit int default 50, p_offset int default 0)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_logs jsonb;
begin
    if not public.has_project_permission(p_project_id, uid, 'audit:view') then
        raise exception 'FORBIDDEN: Missing audit:view permission';
    end if;

    select coalesce(jsonb_agg(
        jsonb_build_object(
            'id', al.id,
            'actor_id', al.actor_id,
            'actor_name', u.full_name,
            'action', al.action,
            'entity_type', al.entity_type,
            'entity_id', al.entity_id,
            'before_state', al.before_state,
            'after_state', al.after_state,
            'created_at', al.created_at
        )
        order by al.created_at desc
    ), '[]'::jsonb) into v_logs
    from (
        select * from public.audit_logs
        where project_id = p_project_id
        order by created_at desc
        limit p_limit offset p_offset
    ) al
    join public.users u on u.id = al.actor_id;

    return v_logs;
end;
$$;

-- ============================================================================
-- PROJECT CHAT RPCS
-- ============================================================================

create or replace function public.send_chat_message(
    p_project_id uuid,
    p_content text,
    p_referenced_entry_id uuid default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_msg public.project_messages%rowtype;
begin
    if not public.has_project_permission(p_project_id, uid, 'chat:send') then
        raise exception 'FORBIDDEN: Missing chat:send permission';
    end if;
    if coalesce(trim(p_content), '') = '' then
        raise exception 'VALIDATION: Message cannot be empty';
    end if;

    insert into public.project_messages (project_id, sender_id, message_type, content, referenced_entry_id)
    values (p_project_id, uid, 'text', trim(p_content), p_referenced_entry_id)
    returning * into v_msg;

    update public.project_members
    set last_read_message_id = v_msg.id
    where project_id = p_project_id and user_id = uid;

    return jsonb_build_object(
        'id', v_msg.id,
        'project_id', v_msg.project_id,
        'sender_id', v_msg.sender_id,
        'message_type', v_msg.message_type,
        'content', v_msg.content,
        'referenced_entry_id', v_msg.referenced_entry_id,
        'created_at', v_msg.created_at
    );
end;
$$;

create or replace function public.mark_messages_read(p_project_id uuid, p_last_read_message_id uuid)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
begin
    update public.project_members
    set last_read_message_id = p_last_read_message_id
    where project_id = p_project_id and user_id = uid and status = 'active';
end;
$$;
