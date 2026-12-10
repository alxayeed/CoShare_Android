# Moving CoShare off Supabase

Everything CoShare keeps in Supabase must stay movable: data, chats, login records and photo files.
This page lists every Supabase-specific piece and what replaces it. **Update it whenever something
Supabase-specific is added.** Last updated: 2026-12-10.

## The rules (follow these when adding anything)

1. The database stores photo **keys** (a path like `<projectId>/<file>`), never links.
2. Business logic lives in plain SQL functions or in the API layer, not in Supabase-only features.
3. Anything that touches files goes through one small storage layer, so swapping provider is one file.
4. Scheduled jobs are triggered from outside Supabase (any cron that can send an HTTP request).
5. Keep the user's id stable. All rows point at it.

## What is Supabase-specific today

| Piece | Where | Replacement | Effort |
| --- | --- | --- | --- |
| Postgres tables, indexes, plain SQL functions | `supabase/migrations/*` | Any Postgres (Neon, RDS...). Restore `schema.sql` then `data.sql` from the export. | Low |
| `auth.uid()` inside SQL functions and RLS | migrations | The new backend passes the caller's id in (a session setting or a parameter). RLS can be dropped once the backend enforces access. | Medium |
| Google sign-in and user ids (`auth.users`, `auth.identities`) | Supabase Auth | New auth with **the same user ids**: import `auth_users.csv` and `auth_identities.csv`, map the Google account (`sub`) to each id. The app's Google web client id stays. | High, the biggest piece |
| Email + password accounts (`auth.users` password hashes, email confirmation, password reset) | Supabase Auth | Same as above: the exported `auth_users.csv` carries bcrypt password hashes, so email users keep their passwords when imported into the new auth. Re-create the confirmation and reset emails (a mail sender) and the two static pages `site/coshare/email-confirmed` and `site/coshare/reset-password`. Same-email Google + email accounts are one user id. | Medium |
| Storage bucket `coshare-media` | Supabase Storage | S3-compatible bucket (Cloudflare R2). Files keep the same paths. | Low |
| Upload link and photo view link | `functions/api/index.ts` (`/v1/uploads/presign`, signed photo URL) | Presigned S3/R2 links, same routes, so the app is unchanged. | Low |
| Photo archive job | `functions/archive-photos/` | Only `object_store.ts` is Supabase-specific. Re-implement it with the S3 API. | Low |
| Realtime chat signal | `supabase_realtime` publication on `project_messages` | WebSocket or Postgres LISTEN/NOTIFY in the backend. The app also refreshes on resume. | Medium |
| Edge function `api` (Deno) | `functions/api/` | The Rust backend (phase 1B). Routes are listed in `docs/API_ENDPOINTS.md`. | High, but already planned |
| Monthly schedule (`pg_cron` + `pg_net`) | `supabase/scripts/schedule_photo_archive.sql` | Any scheduler that sends the same POST (Cloudflare Worker cron, GitHub Actions, system cron). Delete the cron job from Supabase. | Low |
| Push notifications (OneSignal) | `functions/api/push.ts`, SQL `chat_push_target`, app `OneSignalPush.kt` | OneSignal is itself portable (it only needs an HTTP call and the user id). `push.ts` is plain TypeScript to port to the Rust backend; `chat_push_target` is plain Postgres and moves with the database. | Low |
| Bucket size and type limits | migration `202612110001` (`storage.buckets`) | A rule in the new storage or upload endpoint. | Low |

## Photo rules (kept in the database, so they move with it)

- Receipt photos (`journal_entries.photo_key`) are kept at full quality forever.
- Chat photos (`project_messages.photo_key`) older than 30 days are shrunk in place to a 320 px
  thumbnail by `archive-photos`; `photo_archived_at` marks it done. The key never changes.
- Runs automatically on the 1st of each month; every run is recorded in `photo_archive_runs` (checked, shrunk, bytes saved, failures, photos still waiting). Read it with `select * from photo_archive_runs order by started_at desc;`.
- The bucket accepts only jpeg, png and webp, up to 10 MB (loose on purpose: builds before 3 could upload full-size photos; tighten to 2 MB once everyone has build 3).

## Moving the photo archive job

Deployed on the live project (zwsphynnizostjffgmio) on 2026-12-10. It has four parts; this is what each
becomes after a move:

1. **The thumbnail logic** (`functions/archive-photos/index.ts`): runs on any Deno host as is. In the
   Rust backend, port `makeThumbnail` (decode, resize to 320 px, JPEG quality 60) and `archiveOne`.
2. **Where the files are read and written** (`functions/archive-photos/object_store.ts`): swap in an
   S3/R2 implementation of the two methods `download` and `overwrite`. Nothing else changes.
3. **Which photos are due and the run log**: the SQL functions `photos_due_for_archive`,
   `mark_photo_archived`, `log_photo_archive_run` and the table `photo_archive_runs` are plain
   Postgres. They move with the normal database export, history included. Only the `service_role`
   grants need adapting.
4. **The monthly trigger**: today a `pg_cron` job (`archive-photos-monthly`) calls the function over
   HTTP. After a move, delete that job (`select cron.unschedule('archive-photos-monthly')`) and
   create the same POST (`x-archive-secret` header, body `{"trigger":"schedule"}`) in the new
   scheduler, for example a Cloudflare Worker cron trigger.

The secret `ARCHIVE_SECRET` is stored as a Supabase function secret; a copy is kept in
`supabase/.temp/archive_secret` (git-ignored). Generate a new one on the new host.

## Export everything (run this any time, it only reads)

```bash
DB_URL='postgresql://postgres:<password>@<host>:<port>/postgres' \
SUPABASE_URL='https://<project-ref>.supabase.co' \
SERVICE_ROLE_KEY='<service role key>' \
supabase/scripts/export_all.sh my-export
```

It writes `data/schema.sql`, `data/data.sql`, the two login CSV files and every photo under
`media/<project>/<file>`. It is tested against the local stack. Run it once before a move and once
right after, to catch anything uploaded in between (files already copied are skipped).

## Move storage to Cloudflare R2 (the planned first step)

1. Create the R2 bucket and an access key.
2. Copy the files with the same paths (the export's `media/` folder, or rclone between the two).
3. Change the two link-making routes in `api` to presign against R2 and redeploy.
4. Run the export's photo step again to copy files uploaded during the move.
5. Keep the old Supabase bucket for a few weeks, then delete it.

## Move the database to Neon

1. Create the project, restore `schema.sql`, then `data.sql` (use a superuser role; the dump uses
   `--disable-triggers` because `journal_entries` has circular references).
2. Replace `auth.uid()` as described above, and re-create any Supabase roles the SQL grants to
   (`service_role`, `authenticated`) or remove those grants.
3. Point the API at the new connection string.
