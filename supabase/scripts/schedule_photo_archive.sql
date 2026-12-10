-- Schedules the monthly photo archive run inside Supabase (pg_cron + pg_net, both on the free plan).
-- Run once per project; secrets are passed on the command line so they never reach git:
--
--   psql "$(cat supabase/.temp/pooler-url)" -v ON_ERROR_STOP=1 \
--     -v project_url='https://<project-ref>.supabase.co' \
--     -v archive_secret='<the ARCHIVE_SECRET you set>' \
--     -v anon_key='<anon key>' \
--     -f supabase/scripts/schedule_photo_archive.sql
--
-- Runs at 03:00 UTC on the 1st of every month. Results land in photo_archive_runs.
-- This is the one Supabase-only part of the job: when moving, replace it with any scheduler that sends
-- the same POST (see docs/MIGRATION.md).
create extension if not exists pg_cron;
create extension if not exists pg_net with schema extensions;

select cron.unschedule('archive-photos-monthly')
where exists (select 1 from cron.job where jobname = 'archive-photos-monthly');

select cron.schedule(
    'archive-photos-monthly',
    '0 3 1 * *',
    format(
        $job$select net.http_post(
            url := %L,
            headers := jsonb_build_object('Content-Type', 'application/json', 'x-archive-secret', %L, 'apikey', %L),
            body := '{"trigger":"schedule"}'::jsonb,
            timeout_milliseconds := 150000
        )$job$,
        :'project_url' || '/functions/v1/archive-photos', :'archive_secret', :'anon_key'
    )
);
