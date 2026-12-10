-- Chat photo archival + upload limits for the coshare-media bucket.
--
--   * Receipt photos (journal_entries.photo_key) are never touched.
--   * Chat photos (project_messages.photo_key) older than N days are replaced in place by a small
--     thumbnail (done by the `archive-photos` function); photo_archived_at records that it happened
--     so a photo is never shrunk twice. The storage key does not change.
--   * The bucket accepts only images up to 10 MB (the app sends about 0.25 MB; builds before 3 could send full-size photos, so keep this loose until everyone updates, then tighten).
--
-- Plain SQL on purpose: these two functions work on any Postgres. Only the bucket update touches a
-- Supabase-specific table (see docs/MIGRATION.md).

alter table public.project_messages add column if not exists photo_archived_at timestamptz;

create index if not exists project_messages_photo_archive_idx
    on public.project_messages (created_at)
    where photo_key is not null and photo_archived_at is null;

-- Chat photos that are old enough, not yet archived, and not also used as a receipt.
create or replace function public.photos_due_for_archive(p_older_than_days int default 30, p_limit int default 20)
returns table (message_id uuid, project_id uuid, photo_key text)
language sql
stable
security definer
set search_path = public
as $$
    select m.id, m.project_id, m.photo_key
    from public.project_messages m
    where m.photo_key is not null
      and m.photo_archived_at is null
      and m.created_at < now() - make_interval(days => p_older_than_days)
      and not exists (
          select 1 from public.journal_entries je
          where je.project_id = m.project_id and je.photo_key = m.photo_key
      )
    order by m.created_at
    limit greatest(p_limit, 0);
$$;

create or replace function public.mark_photo_archived(p_message_id uuid)
returns void
language sql
security definer
set search_path = public
as $$
    update public.project_messages
    set photo_archived_at = now()
    where id = p_message_id and photo_archived_at is null;
$$;

-- One row per archive run, so the results can always be looked up:
--   select * from photo_archive_runs order by started_at desc;
create table if not exists public.photo_archive_runs (
    id bigint generated always as identity primary key,
    started_at timestamptz not null,
    finished_at timestamptz not null default now(),
    trigger text not null default 'schedule',
    older_than_days int not null,
    checked int not null default 0,
    archived int not null default 0,
    saved_bytes bigint not null default 0,
    remaining_due int not null default 0,
    failures jsonb not null default '[]'::jsonb
);
alter table public.photo_archive_runs enable row level security;  -- no policies: service role only

create or replace function public.log_photo_archive_run(
    p_started_at timestamptz, p_trigger text, p_older_than_days int, p_checked int, p_archived int,
    p_saved_bytes bigint, p_failures jsonb
) returns bigint
language plpgsql
security definer
set search_path = public
as $$
declare
    v_id bigint;
    v_remaining int;
begin
    select count(*) into v_remaining from public.photos_due_for_archive(p_older_than_days, 1000000);
    insert into public.photo_archive_runs
        (started_at, trigger, older_than_days, checked, archived, saved_bytes, remaining_due, failures)
    values
        (p_started_at, coalesce(p_trigger, 'schedule'), p_older_than_days, p_checked, p_archived,
         p_saved_bytes, v_remaining, coalesce(p_failures, '[]'::jsonb))
    returning id into v_id;
    return v_id;
end;
$$;

-- Only the archive job (service role) may call these.
revoke all on function public.photos_due_for_archive(int, int) from public, anon, authenticated;
revoke all on function public.mark_photo_archived(uuid) from public, anon, authenticated;
grant execute on function public.photos_due_for_archive(int, int) to service_role;
grant execute on function public.mark_photo_archived(uuid) to service_role;
revoke all on function public.log_photo_archive_run(timestamptz, text, int, int, int, bigint, jsonb) from public, anon, authenticated;
grant execute on function public.log_photo_archive_run(timestamptz, text, int, int, int, bigint, jsonb) to service_role;
revoke all on table public.photo_archive_runs from public, anon, authenticated;

-- Bucket limits: images only, at most 10 MB each.
update storage.buckets
set file_size_limit = 10485760,
    allowed_mime_types = array['image/jpeg', 'image/png', 'image/webp']
where id = 'coshare-media';
