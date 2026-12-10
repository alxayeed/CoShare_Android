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

-- Only the archive job (service role) may call these.
revoke all on function public.photos_due_for_archive(int, int) from public, anon, authenticated;
revoke all on function public.mark_photo_archived(uuid) from public, anon, authenticated;
grant execute on function public.photos_due_for_archive(int, int) to service_role;
grant execute on function public.mark_photo_archived(uuid) to service_role;

-- Bucket limits: images only, at most 10 MB each.
update storage.buckets
set file_size_limit = 10485760,
    allowed_mime_types = array['image/jpeg', 'image/png', 'image/webp']
where id = 'coshare-media';
