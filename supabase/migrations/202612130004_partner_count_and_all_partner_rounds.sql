-- Number of partners.
--   * A project can state how many partners it has (create / edit), even if some have not joined yet.
--   * Every collection round applies to ALL partners, including late joiners and empty seats, so
--     a round's expected total is amount x partners. Nobody's share is moved automatically: a late
--     joiner settles earlier rounds by paying them (or paying the partner who covered for them).
--   * A partner who skips a round simply has put in less; it shows as still to pay.
--   * Empty seats show as "Partner #n" until someone joins and takes the place.

alter table public.projects add column if not exists partner_count integer check (partner_count >= 1);
update public.projects p
set partner_count = (select count(*) from public.project_members m where m.project_id = p.id and m.status = 'active')
where partner_count is null;

drop function if exists public.update_project(uuid, text, text, text, text, numeric, date);

create or replace function public.update_project(
    p_project_id uuid,
    p_name text default null,
    p_description text default null,
    p_color_hex text default null,
    p_cover_photo_key text default null,
    p_target_capital numeric default null,
    p_target_end_date date default null,
    p_partner_count integer default null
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
    v_active integer;
begin
    if not public.has_project_permission(p_project_id, uid, 'project:update') then
        raise exception 'FORBIDDEN: Missing project:update permission';
    end if;

    select to_jsonb(p.*) into v_before from public.projects p where id = p_project_id for update;
    if v_before is null then
        raise exception 'NOT_FOUND: Project not found';
    end if;

    if p_partner_count is not null then
        select count(*) into v_active from public.project_members where project_id = p_project_id and status = 'active';
        if p_partner_count < greatest(v_active, 1) then
            raise exception 'VALIDATION: Number of partners cannot be less than the % people already in the project', v_active;
        end if;
    end if;

    update public.projects
    set name = coalesce(nullif(trim(p_name), ''), name),
        description = coalesce(p_description, description),
        color_hex = coalesce(p_color_hex, color_hex),
        cover_photo_key = coalesce(p_cover_photo_key, cover_photo_key),
        target_capital = coalesce(p_target_capital, target_capital),
        target_end_date = coalesce(p_target_end_date, target_end_date),
        partner_count = coalesce(p_partner_count, partner_count)
    where id = p_project_id
    returning to_jsonb(projects.*) into v_after;

    insert into public.audit_logs (project_id, actor_id, action, entity_type, entity_id, before_state, after_state)
    values (p_project_id, uid, 'project.updated', 'project', p_project_id, v_before, v_after);

    return v_after;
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
        'roles', v_roles,
        'all_permissions', v_all_perms
    );
end;
$$;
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
    v_empty_seats int;
    v_active int;
begin
    if not exists (
        select 1 from public.project_members
        where project_id = p_project_id and user_id = uid and status = 'active'
    ) then
        raise exception 'FORBIDDEN: Not an active member';
    end if;

    select greatest(
               coalesce((select partner_count from public.projects where id = p_project_id), 0),
               (select count(*) from public.project_members where project_id = p_project_id and status = 'active')
           ) - (select count(*) from public.project_members where project_id = p_project_id and status = 'active')
    into v_empty_seats;

    with first_call as (
        select min(created_at) as t from public.capital_calls where project_id = p_project_id and status <> 'cancelled'
    ),
    pool as (
        select jel.member_id, sum(jel.credit - jel.debit) as p
        from public.journal_entries je
        join public.journal_entry_lines jel on jel.journal_entry_id = je.id
        join public.accounts a on a.id = jel.account_id and a.code = '3010'
        where je.project_id = p_project_id
          and je.entry_type <> 'reversal'
          and (je.created_at >= (select t from first_call) or je.capital_call_id is not null)
          and not exists (select 1 from public.journal_entries r where r.reverses_entry_id = je.id)
        group by jel.member_id
    ),
    rounds as (
        select
            cc.id as call_id,
            cc.created_at as call_created_at,
            pm.user_id as member_id,
            0::numeric as capital_before,
            cc.amount_per_member as due
        from public.capital_calls cc
        join public.project_members pm on pm.project_id = cc.project_id and pm.status = 'active'
        where cc.project_id = p_project_id and cc.status <> 'cancelled'
    ),
    alloc as (
        select
            r.*,
            greatest(coalesce(p.p, 0), 0) as pool_amt,
            coalesce(sum(r.due) over (
                partition by r.member_id order by r.call_created_at, r.call_id
                rows between unbounded preceding and 1 preceding
            ), 0) as prior_due,
            sum(r.due) over (partition by r.member_id) as total_due
        from rounds r
        left join pool p on p.member_id = r.member_id
    ),
    computed as (
        select
            a.*,
            least(a.due, greatest(0, a.pool_amt - a.prior_due)) as paid,
            greatest(0, a.prior_due - a.pool_amt) as carried_in,
            greatest(0, a.pool_amt - a.total_due) as extra
        from alloc a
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
            'members', (
                select coalesce(jsonb_agg(m.j order by m.ord, m.nm), '[]'::jsonb) from (
                    select 0 as ord, coalesce(u.full_name, 'Partner') as nm,
                        jsonb_build_object(
                            'member_id', c.member_id,
                            'full_name', coalesce(u.full_name, 'Partner'),
                            'avatar_url', u.avatar_url,
                            'capital_before', c.capital_before,
                            'due', c.due,
                            'paid', c.paid,
                            'remaining', c.due - c.paid,
                            'carried_in', c.carried_in,
                            'to_pay_now', c.carried_in + (c.due - c.paid),
                            'extra', c.extra,
                            'is_placeholder', false
                        ) as j
                    from computed c
                    left join public.users u on u.id = c.member_id
                    where c.call_id = cc.id
                    union all
                    select 1, 'Partner #' || lpad((seat + (select count(*) from public.project_members where project_id = p_project_id and status = 'active'))::text, 4, '0'),
                        jsonb_build_object(
                            'member_id', 'seat-' || seat,
                            'full_name', 'Partner #' || (seat + (select count(*) from public.project_members where project_id = p_project_id and status = 'active')),
                            'capital_before', 0,
                            'due', cc.amount_per_member,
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
                        )
                    from generate_series(1, greatest(v_empty_seats, 0)) as seat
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
