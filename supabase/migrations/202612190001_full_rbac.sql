-- Full RBAC Migration:
-- 1. Adds 11 granular permissions (summary:view, ledger:view, capital_call:close, capital_call:delete,
--    invite:cancel, seat:manage, project:transfer_ownership, chat:view, chat:pin, chat:delete:any, chat:mention_all)
-- 2. Seeds Viewer system role alongside Organizer and Partner on new & existing projects
-- 3. Adds create_project_role, update_project_role, delete_project_role, assign_member_role RPCs
-- 4. Enforces granular permissions across Round, Chat, Summary, Ledger, Invite, and Ownership RPCs

-- ============================================================================
-- 1. PERMISSIONS CATALOG & BACKFILL
-- ============================================================================

insert into public.permissions (key, description, module)
values
    ('summary:view', 'View project cash, profit/loss, and partner equity summary', 'ledger'),
    ('ledger:view', 'View transaction feed and entry details', 'ledger'),
    ('capital_call:close', 'Close/lock collection rounds and resolve unpaid shares', 'ledger'),
    ('capital_call:delete', 'Delete open collection rounds', 'ledger'),
    ('invite:cancel', 'Cancel pending email invites and rotate join code', 'member'),
    ('seat:manage', 'Create, map, or claim placeholder partner seats', 'member'),
    ('project:transfer_ownership', 'Transfer primary project ownership to another partner', 'project'),
    ('chat:view', 'Read project chat and Media/Docs/Links Hub', 'chat'),
    ('chat:pin', 'Pin or unpin announcement messages in chat', 'chat'),
    ('chat:delete:any', 'Delete any partner message in project chat', 'chat'),
    ('chat:mention_all', 'Use @All broadcast mention in project chat', 'chat')
on conflict (key) do update
    set description = excluded.description,
        module = excluded.module;

-- Grant all permissions to every existing Organizer role
insert into public.project_role_permissions (role_id, permission_id)
select pr.id, p.id
from public.project_roles pr
cross join public.permissions p
where pr.name = 'Organizer'
on conflict do nothing;

-- Grant default view permissions to existing Partner roles
insert into public.project_role_permissions (role_id, permission_id)
select pr.id, p.id
from public.project_roles pr
join public.permissions p on p.key in ('summary:view', 'ledger:view', 'chat:view')
where pr.name = 'Partner'
on conflict do nothing;

-- Seed Viewer system role on every existing project that lacks one
insert into public.project_roles (project_id, name, is_system_default)
select proj.id, 'Viewer', true
from public.projects proj
where not exists (
    select 1 from public.project_roles pr
    where pr.project_id = proj.id and pr.name = 'Viewer'
);

insert into public.project_role_permissions (role_id, permission_id)
select pr.id, p.id
from public.project_roles pr
join public.permissions p on p.key in ('summary:view', 'ledger:view', 'chat:view', 'audit:view')
where pr.name = 'Viewer'
on conflict do nothing;

-- ============================================================================
-- 2. UPDATE CREATE_PROJECT TO SEED ORGANIZER, PARTNER, AND VIEWER ROLES
-- ============================================================================

create or replace function public.create_project(
    p_name text,
    p_description text default null,
    p_project_type text default 'shared_business',
    p_currency text default 'BDT',
    p_color_hex text default '#0891B2',
    p_cover_photo_key text default null,
    p_target_capital numeric default null,
    p_target_end_date date default null,
    p_partner_count integer default null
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
    v_viewer_role_id uuid;
    v_invite_code text;
begin
    if coalesce(trim(p_name), '') = '' then
        raise exception 'VALIDATION: Project name is required';
    end if;
    if p_partner_count is not null and (p_partner_count < 1 or p_partner_count > 999) then
        raise exception 'VALIDATION: Number of partners must be between 1 and 999';
    end if;

    v_invite_code := 'CSH-' || upper(substr(encode(gen_random_bytes(4), 'hex'), 1, 6));

    insert into public.projects (
        name, description, project_type, currency, color_hex, cover_photo_key,
        target_capital, target_end_date, partner_count, invite_code, invite_code_expires_at, created_by
    )
    values (
        trim(p_name),
        nullif(trim(coalesce(p_description, '')), ''),
        coalesce(nullif(trim(p_project_type), ''), 'shared_business'),
        coalesce(nullif(trim(p_currency), ''), 'BDT'),
        coalesce(nullif(trim(p_color_hex), ''), '#0891B2'),
        nullif(trim(coalesce(p_cover_photo_key, '')), ''),
        p_target_capital,
        p_target_end_date,
        p_partner_count,
        v_invite_code,
        now() + interval '7 days',
        uid
    )
    returning id into v_project_id;

    insert into public.accounts (project_id, code, name, account_type, normal_balance) values
        (v_project_id, '1010', 'Project Cash Vault', 'asset', 'debit'),
        (v_project_id, '1030', 'Member Cash Held', 'asset', 'debit'),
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

    insert into public.project_roles (project_id, name, is_system_default)
    values (v_project_id, 'Viewer', true)
    returning id into v_viewer_role_id;

    insert into public.project_role_permissions (role_id, permission_id)
    select v_org_role_id, id from public.permissions;

    insert into public.project_role_permissions (role_id, permission_id)
    select v_partner_role_id, id
    from public.permissions
    where key in (
        'summary:view',
        'ledger:view',
        'entry:create:personal',
        'entry:create:vault',
        'entry:reverse:own',
        'chat:view',
        'chat:send',
        'audit:view'
    );

    insert into public.project_role_permissions (role_id, permission_id)
    select v_viewer_role_id, id
    from public.permissions
    where key in ('summary:view', 'ledger:view', 'chat:view', 'audit:view');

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
-- 3. ROLE MANAGEMENT RPCS (role:manage)
-- ============================================================================

create or replace function public.create_project_role(
    p_project_id uuid,
    p_name text,
    p_permission_keys text[] default '{}'
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_clean_name text := trim(coalesce(p_name, ''));
    v_role_id uuid;
    v_perms jsonb;
begin
    if not public.has_project_permission(p_project_id, uid, 'role:manage') then
        raise exception 'FORBIDDEN: Missing role:manage permission';
    end if;
    if v_clean_name = '' then
        raise exception 'VALIDATION: Role name is required';
    end if;
    if length(v_clean_name) > 40 then
        raise exception 'VALIDATION: Role name must be 40 characters or less';
    end if;
    if exists (
        select 1 from public.project_roles
        where project_id = p_project_id and lower(name) = lower(v_clean_name)
    ) then
        raise exception 'CONFLICT: A role with this name already exists';
    end if;

    insert into public.project_roles (project_id, name, is_system_default)
    values (p_project_id, v_clean_name, false)
    returning id into v_role_id;

    if p_permission_keys is not null and array_length(p_permission_keys, 1) > 0 then
        insert into public.project_role_permissions (role_id, permission_id)
        select v_role_id, p.id
        from public.permissions p
        where p.key = any(p_permission_keys)
          and p.key <> 'project:transfer_ownership'
        on conflict do nothing;
    end if;

    select coalesce(jsonb_agg(perm.key order by perm.key), '[]'::jsonb) into v_perms
    from public.project_role_permissions prp
    join public.permissions perm on perm.id = prp.permission_id
    where prp.role_id = v_role_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (
        p_project_id, uid, 'role.created', 'project_role', v_role_id,
        jsonb_build_object('name', v_clean_name, 'permissions', v_perms)
    );

    return jsonb_build_object(
        'id', v_role_id,
        'name', v_clean_name,
        'is_system_default', false,
        'permissions', v_perms
    );
end;
$$;

create or replace function public.update_project_role(
    p_project_id uuid,
    p_role_id uuid,
    p_name text default null,
    p_permission_keys text[] default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_role public.project_roles%rowtype;
    v_next_name text;
    v_perms jsonb;
begin
    if not public.has_project_permission(p_project_id, uid, 'role:manage') then
        raise exception 'FORBIDDEN: Missing role:manage permission';
    end if;

    select * into v_role
    from public.project_roles
    where id = p_role_id and project_id = p_project_id
    for update;

    if v_role.id is null then
        raise exception 'NOT_FOUND: Role not found';
    end if;
    if v_role.name = 'Organizer' then
        raise exception 'FORBIDDEN: The Organizer system role cannot be modified';
    end if;

    v_next_name := case
        when v_role.is_system_default then v_role.name
        when p_name is not null and trim(p_name) <> '' then trim(p_name)
        else v_role.name
    end;

    if v_next_name <> v_role.name then
        if length(v_next_name) > 40 then
            raise exception 'VALIDATION: Role name must be 40 characters or less';
        end if;
        if exists (
            select 1 from public.project_roles
            where project_id = p_project_id and id <> p_role_id and lower(name) = lower(v_next_name)
        ) then
            raise exception 'CONFLICT: A role with this name already exists';
        end if;
        update public.project_roles set name = v_next_name where id = p_role_id;
    end if;

    if p_permission_keys is not null then
        delete from public.project_role_permissions where role_id = p_role_id;
        if array_length(p_permission_keys, 1) > 0 then
            insert into public.project_role_permissions (role_id, permission_id)
            select p_role_id, p.id
            from public.permissions p
            where p.key = any(p_permission_keys)
              and p.key <> 'project:transfer_ownership'
            on conflict do nothing;
        end if;
    end if;

    select coalesce(jsonb_agg(perm.key order by perm.key), '[]'::jsonb) into v_perms
    from public.project_role_permissions prp
    join public.permissions perm on perm.id = prp.permission_id
    where prp.role_id = p_role_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (
        p_project_id, uid, 'role.updated', 'project_role', p_role_id,
        jsonb_build_object('name', v_next_name, 'permissions', v_perms)
    );

    return jsonb_build_object(
        'id', p_role_id,
        'name', v_next_name,
        'is_system_default', v_role.is_system_default,
        'permissions', v_perms
    );
end;
$$;

create or replace function public.delete_project_role(
    p_project_id uuid,
    p_role_id uuid,
    p_fallback_role_id uuid default null
)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_role public.project_roles%rowtype;
    v_fallback_id uuid;
begin
    if not public.has_project_permission(p_project_id, uid, 'role:manage') then
        raise exception 'FORBIDDEN: Missing role:manage permission';
    end if;

    select * into v_role
    from public.project_roles
    where id = p_role_id and project_id = p_project_id
    for update;

    if v_role.id is null then
        raise exception 'NOT_FOUND: Role not found';
    end if;
    if v_role.is_system_default then
        raise exception 'FORBIDDEN: System default roles cannot be deleted';
    end if;

    if p_fallback_role_id is not null and p_fallback_role_id <> p_role_id then
        select id into v_fallback_id
        from public.project_roles
        where id = p_fallback_role_id and project_id = p_project_id and name <> 'Organizer';
    end if;
    if v_fallback_id is null then
        select id into v_fallback_id
        from public.project_roles
        where project_id = p_project_id and name = 'Partner'
        limit 1;
    end if;

    update public.project_members
    set role_id = v_fallback_id
    where project_id = p_project_id and role_id = p_role_id;

    update public.project_email_invites
    set role_id = v_fallback_id
    where project_id = p_project_id and role_id = p_role_id;

    delete from public.project_roles where id = p_role_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, before_state)
    values (
        p_project_id, uid, 'role.deleted', 'project_role', p_role_id,
        jsonb_build_object('name', v_role.name, 'fallback_role_id', v_fallback_id)
    );
end;
$$;

create or replace function public.assign_member_role(
    p_project_id uuid,
    p_member_id uuid,
    p_role_id uuid
)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_member public.project_members%rowtype;
    v_old_role public.project_roles%rowtype;
    v_new_role public.project_roles%rowtype;
    v_organizer_count int;
begin
    if not public.has_project_permission(p_project_id, uid, 'role:manage') then
        raise exception 'FORBIDDEN: Missing role:manage permission';
    end if;

    select * into v_member
    from public.project_members
    where id = p_member_id and project_id = p_project_id
    for update;

    if v_member.id is null then
        raise exception 'NOT_FOUND: Member not found';
    end if;

    select * into v_old_role from public.project_roles where id = v_member.role_id;
    select * into v_new_role from public.project_roles where id = p_role_id and project_id = p_project_id;

    if v_new_role.id is null then
        raise exception 'NOT_FOUND: Target role not found';
    end if;

    if v_new_role.name = 'Organizer' and v_old_role.name <> 'Organizer' then
        if not public.has_project_permission(p_project_id, uid, 'project:transfer_ownership') then
            raise exception 'FORBIDDEN: Missing project:transfer_ownership permission';
        end if;
    end if;

    if v_old_role.name = 'Organizer' and v_new_role.name <> 'Organizer' then
        select count(*) into v_organizer_count
        from public.project_members pm
        join public.project_roles pr on pr.id = pm.role_id
        where pm.project_id = p_project_id and pm.status = 'active' and pr.name = 'Organizer';

        if v_organizer_count <= 1 then
            raise exception 'CONFLICT: Project must retain at least one Organizer';
        end if;
    end if;

    update public.project_members
    set role_id = p_role_id
    where id = p_member_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, before_state, after_state)
    values (
        p_project_id, uid, 'member.role_changed', 'project_member', p_member_id,
        jsonb_build_object('role_id', v_old_role.id, 'role_name', v_old_role.name),
        jsonb_build_object('role_id', v_new_role.id, 'role_name', v_new_role.name)
    );
end;
$$;

-- ============================================================================
-- 4. GRANULAR PERMISSION ENFORCEMENT ON EXISTING RPCS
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
    if not (
        public.has_project_permission(p_project_id, uid, 'capital_call:close')
        or public.has_project_permission(p_project_id, uid, 'capital_call:manage')
    ) then
        raise exception 'FORBIDDEN: Missing capital_call:close permission';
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
    if not (
        public.has_project_permission(p_project_id, uid, 'capital_call:delete')
        or public.has_project_permission(p_project_id, uid, 'capital_call:manage')
    ) then
        raise exception 'FORBIDDEN: Missing capital_call:delete permission';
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

create or replace function public.cancel_email_invite(
    p_project_id uuid,
    p_email_invite_id uuid
)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_updated_id uuid;
begin
    if not (
        public.has_project_permission(p_project_id, uid, 'invite:cancel')
        or public.has_project_permission(p_project_id, uid, 'member:remove')
        or public.has_project_permission(p_project_id, uid, 'member:invite')
    ) then
        raise exception 'FORBIDDEN: Missing permission to cancel email invite';
    end if;

    update public.project_email_invites
    set status = 'cancelled'
    where id = p_email_invite_id
      and project_id = p_project_id
      and status = 'pending'
    returning id into v_updated_id;

    if v_updated_id is null then
        raise exception 'NOT_FOUND: Pending email invitation not found';
    end if;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (
        p_project_id,
        uid,
        'member.email_invite_cancelled',
        'project_email_invite',
        v_updated_id,
        jsonb_build_object('email_invite_id', v_updated_id)
    );
end;
$$;

create or replace function public.toggle_pin_message(
    p_project_id uuid,
    p_message_id uuid
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_msg public.project_messages%rowtype;
    v_pinner_name text := null;
begin
    if not (
        public.has_project_permission(p_project_id, uid, 'chat:pin')
        or public.has_project_permission(p_project_id, uid, 'chat:send')
    ) then
        raise exception 'FORBIDDEN: Missing chat:pin permission';
    end if;

    select * into v_msg
    from public.project_messages
    where id = p_message_id and project_id = p_project_id;

    if v_msg.id is null then
        raise exception 'NOT_FOUND: Message not found';
    end if;

    if v_msg.pinned_at is not null then
        update public.project_messages
        set pinned_at = null, pinned_by = null
        where id = p_message_id
        returning * into v_msg;
    else
        update public.project_messages
        set pinned_at = now(), pinned_by = uid
        where id = p_message_id
        returning * into v_msg;

        select u.full_name into v_pinner_name
        from public.users u
        where u.id = uid;
    end if;

    return jsonb_build_object(
        'message_id', v_msg.id,
        'is_pinned', v_msg.pinned_at is not null,
        'pinned_at', v_msg.pinned_at,
        'pinned_by', v_msg.pinned_by,
        'pinned_by_name', v_pinner_name
    );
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
    v_caller_member_id uuid;
    v_target_member_id uuid;
begin
    if not public.has_project_permission(p_project_id, uid, 'project:transfer_ownership') then
        raise exception 'FORBIDDEN: Missing project:transfer_ownership permission';
    end if;
    if p_new_owner_user_id = uid then
        raise exception 'VALIDATION: Cannot transfer ownership to yourself';
    end if;

    select id into v_org_role_id from public.project_roles where project_id = p_project_id and name = 'Organizer';
    select id into v_partner_role_id from public.project_roles where project_id = p_project_id and name = 'Partner';

    select id into v_caller_member_id
    from public.project_members
    where project_id = p_project_id and user_id = uid and role_id = v_org_role_id and status = 'active';
    if v_caller_member_id is null then
        raise exception 'FORBIDDEN: Only the Organizer can transfer ownership';
    end if;

    select id into v_target_member_id
    from public.project_members
    where project_id = p_project_id and user_id = p_new_owner_user_id and status = 'active';
    if v_target_member_id is null then
        raise exception 'NOT_FOUND: Target partner is not active in this project';
    end if;

    update public.project_members set role_id = v_partner_role_id where id = v_caller_member_id;
    update public.project_members set role_id = v_org_role_id where id = v_target_member_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (
        p_project_id, uid, 'project.ownership_transferred', 'project', p_project_id,
        jsonb_build_object('from_user_id', uid, 'to_user_id', p_new_owner_user_id)
    );
end;
$$;
