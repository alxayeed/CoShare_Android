-- Adds testers to every ACTIVE project the owner belongs to, as Partners.
--
--   * Tester already has an account  -> becomes an active member immediately.
--   * Tester has not signed in yet   -> a pre-approved (auto_accept) email invite is stored; they
--                                       become an active member the moment they first sign in.
--
-- Emails are passed on the command line so they never live in git:
--
--   psql "$DB_URL" -v owner_email='you@example.com' \
--        -v tester_emails='a@example.com,b@example.com' \
--        -v ON_ERROR_STOP=1 -f supabase/scripts/add_tester_invites.sql
--
-- Safe to re-run.

select set_config('app.owner_email', lower(:'owner_email'), false);
select set_config('app.tester_emails', lower(:'tester_emails'), false);

do $$
declare
    v_owner uuid;
    v_email text;
    v_project record;
    v_role uuid;
    v_user uuid;
    v_added int := 0;
    v_invited int := 0;
begin
    select id into v_owner from public.users
    where lower(email) = current_setting('app.owner_email') and deleted_at is null;
    if v_owner is null then
        raise exception 'Owner % not found', current_setting('app.owner_email');
    end if;

    for v_project in
        select p.id, p.name
        from public.projects p
        join public.project_members pm on pm.project_id = p.id and pm.user_id = v_owner and pm.status = 'active'
        where p.status = 'active'
    loop
        select id into v_role from public.project_roles
        where project_id = v_project.id and name = 'Partner';

        foreach v_email in array string_to_array(current_setting('app.tester_emails'), ',') loop
            v_email := trim(v_email);
            continue when v_email = '';

            select id into v_user from public.users
            where lower(email) = v_email and deleted_at is null;

            if v_user is not null then
                insert into public.project_members (project_id, user_id, role_id, status, joined_at)
                values (v_project.id, v_user, v_role, 'active', now())
                on conflict (project_id, user_id) do update
                    set status = 'active', joined_at = coalesce(public.project_members.joined_at, now());
                v_added := v_added + 1;
            else
                insert into public.project_email_invites
                    (project_id, email, role_id, invited_by, status, expires_at, auto_accept)
                values (v_project.id, v_email, v_role, v_owner, 'pending', now() + interval '180 days', true)
                on conflict (project_id, lower(email)) where status = 'pending' do update
                    set auto_accept = true,
                        role_id = excluded.role_id,
                        expires_at = excluded.expires_at;
                v_invited := v_invited + 1;
            end if;
        end loop;
    end loop;

    raise notice 'Active members added: %, pre-approved invites stored: %', v_added, v_invited;
end $$;
