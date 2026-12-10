-- Push notifications for chat (sent through OneSignal by the `api` edge function).
-- This function only gathers who should be told about a new chat message. The sending itself lives in
-- functions/api/push.ts, so moving off Supabase means re-using this SQL as it is.
--   * recipients: every active member of the project except the sender
--   * only the service role (the edge function) may call it
create or replace function public.chat_push_target(p_message_id uuid)
returns jsonb
language sql
stable
security definer
set search_path = public, pg_temp
as $$
    select jsonb_build_object(
        'message_id', m.id,
        'project_id', m.project_id,
        'project_name', p.name,
        'sender_id', m.sender_id,
        'sender_name', coalesce(nullif(trim(u.full_name), ''), 'Someone'),
        'content', m.content,
        'has_photo', m.photo_key is not null,
        'recipient_ids', coalesce((
            select jsonb_agg(pm.user_id)
            from public.project_members pm
            where pm.project_id = m.project_id
              and pm.status = 'active'
              and pm.user_id <> m.sender_id
        ), '[]'::jsonb)
    )
    from public.project_messages m
    join public.projects p on p.id = m.project_id
    left join public.users u on u.id = m.sender_id
    where m.id = p_message_id;
$$;

revoke all on function public.chat_push_target(uuid) from public, anon, authenticated;
grant execute on function public.chat_push_target(uuid) to service_role;
