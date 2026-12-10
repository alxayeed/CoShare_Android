-- Remember on the server that a person has been shown the guided tour, so it is offered once per
-- account (not once per phone, install or sign-in).

alter table public.users add column if not exists tour_completed_at timestamptz;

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
        'created_at', u.created_at,
        'tour_completed', (u.tour_completed_at is not null)
    ) into result
    from public.users u
    where u.id = uid and u.deleted_at is null;

    if result is null then
        raise exception 'NOT_FOUND: User profile not found';
    end if;
    return result;
end;
$$;

create or replace function public.complete_my_tour()
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
begin
    update public.users
    set tour_completed_at = coalesce(tour_completed_at, now())
    where id = uid and deleted_at is null;
end;
$$;

