-- Fix RLS on project_members and project_messages so Supabase Realtime postgres_changes
-- delivers live INSERT events to active project members (and storage/users RLS policies
-- referencing project_members resolve cleanly without default-deny).

create or replace function public.is_active_project_member(
    p_project_id uuid,
    p_user_id uuid
)
returns boolean
language sql
stable
security definer
set search_path = public, pg_temp
as $$
    select exists (
        select 1
        from public.project_members pm
        where pm.project_id = p_project_id
          and pm.user_id = p_user_id
          and pm.status = 'active'
    );
$$;

drop policy if exists "project_members_select_self_or_comember" on public.project_members;
create policy "project_members_select_self_or_comember" on public.project_members
for select to authenticated
using (
    user_id = auth.uid()
    or public.is_active_project_member(project_id, auth.uid())
);

drop policy if exists "project_messages_select_active_member" on public.project_messages;
create policy "project_messages_select_active_member" on public.project_messages
for select to authenticated
using (
    public.is_active_project_member(project_id, auth.uid())
);

do $$
begin
    if not exists (
        select 1 from pg_publication_tables
        where pubname = 'supabase_realtime'
          and schemaname = 'public'
          and tablename = 'project_messages'
    ) then
        alter publication supabase_realtime add table public.project_messages;
    end if;
end $$;
