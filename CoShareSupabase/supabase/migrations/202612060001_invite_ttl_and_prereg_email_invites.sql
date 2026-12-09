-- ============================================================================
-- Migration: 7-Day Invitation TTL & Pre-Registration Email Invitations
-- ============================================================================

-- 1. Add TTL columns on projects (invite_code_expires_at) & project_members (invite_expires_at)
alter table public.projects
    add column if not exists invite_code_expires_at timestamptz not null default (now() + interval '7 days');

alter table public.project_members
    add column if not exists invite_expires_at timestamptz;

update public.project_members
set invite_expires_at = coalesce(invite_expires_at, created_at + interval '7 days')
where status = 'invited' and invite_expires_at is null;

-- 2. Pre-registration email invites table
create table if not exists public.project_email_invites (
    id uuid primary key default public.generate_uuidv7(),
    project_id uuid not null references public.projects(id) on delete cascade,
    email text not null,
    role_id uuid not null references public.project_roles(id),
    invited_by uuid not null references public.users(id),
    status text not null default 'pending' check (status in ('pending', 'claimed', 'cancelled', 'expired')),
    expires_at timestamptz not null default (now() + interval '7 days'),
    claimed_user_id uuid references public.users(id),
    created_at timestamptz not null default now()
);

create unique index if not exists uq_project_email_invites_pending
    on public.project_email_invites(project_id, lower(email))
    where status = 'pending';

create index if not exists idx_project_email_invites_email
    on public.project_email_invites(lower(email), status, expires_at);

alter table public.project_email_invites enable row level security;

drop policy if exists "project_email_invites_select_organizer" on public.project_email_invites;
create policy "project_email_invites_select_organizer" on public.project_email_invites
for select to authenticated
using (
    public.has_project_permission(project_id, auth.uid(), 'member:invite')
    or public.has_project_permission(project_id, auth.uid(), 'member:remove')
);

-- 3. Claim pending pre-registration email invites when a user signs up or fetches Home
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
begin
    -- Mark any stale pending email invites as expired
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
            insert into public.project_members (project_id, user_id, role_id, status, invite_expires_at)
            values (v_inv.project_id, p_user_id, v_inv.role_id, 'invited', v_inv.expires_at)
            returning id into v_member_id;

            insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
            values (
                v_inv.project_id,
                p_user_id,
                'member.invite_claimed',
                'project_member',
                v_member_id,
                jsonb_build_object('email_invite_id', v_inv.id, 'expires_at', v_inv.expires_at)
            );
        elsif v_existing_status <> 'active' then
            update public.project_members
            set status = 'invited',
                role_id = v_inv.role_id,
                invite_expires_at = greatest(coalesce(invite_expires_at, v_inv.expires_at), v_inv.expires_at)
            where id = v_member_id;

            insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
            values (
                v_inv.project_id,
                p_user_id,
                'member.invite_claimed',
                'project_member',
                v_member_id,
                jsonb_build_object('email_invite_id', v_inv.id, 'expires_at', v_inv.expires_at)
            );
        end if;

        update public.project_email_invites
        set status = 'claimed',
            claimed_user_id = p_user_id
        where id = v_inv.id;
    end loop;
end;
$$;

-- 4. Update auth.users trigger function to claim pending email invites on signup / email update
create or replace function public.handle_auth_user_upsert()
returns trigger
language plpgsql
security definer
set search_path = public, auth, extensions, pg_temp
as $$
declare
    resolved_name text;
    resolved_avatar text;
    provider_name text;
    provider_sub text;
begin
    resolved_name := coalesce(
        nullif(trim(new.raw_user_meta_data ->> 'full_name'), ''),
        nullif(trim(new.raw_user_meta_data ->> 'name'), ''),
        split_part(coalesce(new.email, 'Partner'), '@', 1)
    );
    resolved_avatar := coalesce(
        new.raw_user_meta_data ->> 'avatar_url',
        new.raw_user_meta_data ->> 'picture'
    );

    insert into public.users (id, email, full_name, avatar_url)
    values (new.id, new.email, resolved_name, resolved_avatar)
    on conflict (id) do update
        set email = coalesce(excluded.email, public.users.email),
            avatar_url = coalesce(public.users.avatar_url, excluded.avatar_url),
            updated_at = now()
        where public.users.deleted_at is null;

    provider_name := coalesce(new.raw_app_meta_data ->> 'provider', 'email');
    provider_sub := coalesce(
        new.raw_user_meta_data ->> 'provider_id',
        new.raw_user_meta_data ->> 'sub',
        new.id::text
    );

    insert into public.user_auth_providers (user_id, provider, provider_user_id)
    values (new.id, provider_name, provider_sub)
    on conflict (provider, provider_user_id) do nothing;

    perform public.claim_pending_email_invites(new.id, new.email);

    return new;
end;
$$;

-- 5. Update create_project_invite to support BOTH registered and unregistered emails + 7-day TTL
create or replace function public.create_project_invite(
    p_project_id uuid,
    p_email text default null,
    p_refresh_code boolean default false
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
begin
    if not public.has_project_permission(p_project_id, uid, 'member:invite') then
        raise exception 'FORBIDDEN: Missing member:invite permission';
    end if;

    -- Keep stale pending email invites marked expired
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

            insert into public.project_members (project_id, user_id, role_id, status, invite_expires_at)
            values (p_project_id, v_target_user_id, v_partner_role_id, 'invited', v_invite_expires_at)
            on conflict (project_id, user_id) do update
                set status = case
                    when public.project_members.status in ('invited', 'pending_approval', 'rejected', 'left', 'removed') then 'invited'
                    else public.project_members.status
                end,
                invite_expires_at = v_invite_expires_at
            returning id into v_member_id;

            -- Ensure any matching pre-reg row is marked claimed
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
                jsonb_build_object('user_id', v_target_user_id, 'expires_at', v_invite_expires_at)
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
            insert into public.project_email_invites (project_id, email, role_id, invited_by, status, expires_at)
            values (p_project_id, v_clean_email, v_partner_role_id, uid, 'pending', v_invite_expires_at)
            on conflict (project_id, lower(email)) where status = 'pending' do update
                set invited_by = excluded.invited_by,
                    role_id = excluded.role_id,
                    expires_at = v_invite_expires_at
            returning id into v_email_invite_id;

            insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
            values (
                p_project_id,
                uid,
                'member.email_invited',
                'project_email_invite',
                v_email_invite_id,
                jsonb_build_object('email_invite_id', v_email_invite_id, 'expires_at', v_invite_expires_at)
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

-- 6. Cancel pre-registration email invite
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
        public.has_project_permission(p_project_id, uid, 'member:remove')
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

-- 7. Enforce invite_code TTL on preview and join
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

    if v_project.invite_code_expires_at is not null and v_project.invite_code_expires_at <= now() then
        raise exception 'VALIDATION: This invite code has expired. Ask an organizer to generate a new code.';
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
        'invite_code_expires_at', v_project.invite_code_expires_at,
        'my_membership_status', v_my_status,
        'partners', v_partners
    );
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
    v_code_expires_at timestamptz;
    v_partner_role_id uuid;
    v_member_id uuid;
begin
    select id, name, invite_code_expires_at
    into v_project_id, v_project_name, v_code_expires_at
    from public.projects
    where upper(invite_code) = upper(trim(p_invite_code)) and status = 'active';

    if v_project_id is null then
        raise exception 'NOT_FOUND: Invalid or archived invite code';
    end if;

    if v_code_expires_at is not null and v_code_expires_at <= now() then
        raise exception 'VALIDATION: This invite code has expired. Ask an organizer to generate a new code.';
    end if;

    select id into v_partner_role_id from public.project_roles where project_id = v_project_id and name = 'Partner';

    insert into public.project_members (project_id, user_id, role_id, status)
    values (v_project_id, uid, v_partner_role_id, 'pending_approval')
    on conflict (project_id, user_id) do update
        set status = case
            when public.project_members.status = 'active' then 'active'
            when public.project_members.status = 'invited'
                 and (public.project_members.invite_expires_at is null or public.project_members.invite_expires_at > now())
                then 'active'
            else 'pending_approval'
        end,
        joined_at = case
            when public.project_members.status = 'invited'
                 and (public.project_members.invite_expires_at is null or public.project_members.invite_expires_at > now())
                then now()
            else public.project_members.joined_at
        end,
        invite_expires_at = null
    returning id into v_member_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id)
    values (v_project_id, uid, 'member.join_requested', 'project_member', v_member_id);

    return jsonb_build_object('project_id', v_project_id, 'project_name', v_project_name, 'member_id', v_member_id);
end;
$$;

-- 8. Enforce invite TTL on respond_to_membership and clear invite_expires_at on resolution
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
        if p_accept and v_target.invite_expires_at is not null and v_target.invite_expires_at <= now() then
            raise exception 'CONFLICT: This invitation has expired. Ask an organizer to invite you again.';
        end if;
        update public.project_members
        set status = case when p_accept then 'active' else 'rejected' end,
            joined_at = case when p_accept then now() else null end,
            invite_expires_at = null
        where id = p_member_id;
    elsif v_target.status = 'pending_approval' and public.has_project_permission(p_project_id, uid, 'member:approve') then
        update public.project_members
        set status = case when p_accept then 'active' else 'rejected' end,
            joined_at = case when p_accept then now() else null end,
            invite_expires_at = null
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
    set status = case when v_is_self then 'left' else 'removed' end,
        invite_expires_at = null
    where id = p_member_id;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
    values (p_project_id, uid, case when v_is_self then 'member.left' else 'member.removed' end, 'project_member', p_member_id, jsonb_build_object('user_id', v_target.user_id));
end;
$$;

-- 9. Update get_projects_overview() to claim any pending email invites + filter expired invites + expose expires_at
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

-- 10. Update get_project_details() to include invite_expires_at, invite_code_expires_at, and active pre-reg email_invites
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
        or public.has_project_permission(p_project_id, uid, 'member:remove');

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
                'created_at', ei.created_at
            )
            order by ei.created_at desc
        ), '[]'::jsonb) into v_email_invites
        from public.project_email_invites ei
        join public.project_roles pr on pr.id = ei.role_id
        where ei.project_id = p_project_id
          and ei.status = 'pending'
          and ei.expires_at > now();
    else
        v_email_invites := '[]'::jsonb;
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
        'roles', v_roles,
        'all_permissions', v_all_perms
    );
end;
$$;
