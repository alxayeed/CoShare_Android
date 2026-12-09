-- Pre-approved email invites.
-- An email invite flagged auto_accept makes the person an ACTIVE partner the moment they first
-- sign in (instead of leaving an "invited" notice to accept). Used for tester / seed accounts so
-- they see their projects straight after signing in. Normal invites are unchanged.

alter table public.project_email_invites
    add column if not exists auto_accept boolean not null default false;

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
            insert into public.project_members (project_id, user_id, role_id, status, invite_expires_at, joined_at)
            values (
                v_inv.project_id, p_user_id, v_inv.role_id,
                case when v_inv.auto_accept then 'active' else 'invited' end,
                case when v_inv.auto_accept then null else v_inv.expires_at end,
                case when v_inv.auto_accept then now() else null end
            )
            returning id into v_member_id;

            insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
            values (
                v_inv.project_id,
                p_user_id,
                case when v_inv.auto_accept then 'member.auto_joined' else 'member.invite_claimed' end,
                'project_member',
                v_member_id,
                jsonb_build_object('email_invite_id', v_inv.id, 'expires_at', v_inv.expires_at)
            );
        elsif v_existing_status <> 'active' then
            update public.project_members
            set status = case when v_inv.auto_accept then 'active' else 'invited' end,
                role_id = v_inv.role_id,
                joined_at = case when v_inv.auto_accept then coalesce(joined_at, now()) else joined_at end,
                invite_expires_at = case
                    when v_inv.auto_accept then null
                    else greatest(coalesce(invite_expires_at, v_inv.expires_at), v_inv.expires_at)
                end
            where id = v_member_id;

            insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, after_state)
            values (
                v_inv.project_id,
                p_user_id,
                case when v_inv.auto_accept then 'member.auto_joined' else 'member.invite_claimed' end,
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
