-- Ensure pgcrypto functions resolve in both Supabase (extensions schema) and standard Postgres (public schema)
-- and ensure deferred/trigger checks run with SECURITY DEFINER so RLS does not hide lines during commit.

alter function public.generate_uuidv7()
    set search_path = public, extensions, pg_temp;

alter function public.handle_auth_user_upsert()
    set search_path = public, auth, extensions, pg_temp;

alter function public.create_project(text, text, text, text, text, text, numeric, date)
    set search_path = public, extensions, pg_temp;

alter function public.create_project_invite(uuid, text, boolean)
    set search_path = public, extensions, pg_temp;

alter function public.enforce_journal_entry_balance()
    security definer
    set search_path = public, pg_temp;

alter function public.prevent_reversal_of_reversal()
    security definer
    set search_path = public, pg_temp;
