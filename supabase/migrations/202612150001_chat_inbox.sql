-- Global Chat Inbox across all active memberships that have at least one message.
-- Projects with an empty chat are excluded by inner-joining the latest project_messages row.

create index if not exists project_messages_project_created_id_idx
    on public.project_messages (project_id, created_at desc, id desc);

create or replace function public.get_chat_inbox()
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_items jsonb;
begin
    select coalesce(jsonb_agg(
        jsonb_build_object(
            'project_id', row.project_id,
            'project_name', row.project_name,
            'color_hex', row.color_hex,
            'cover_photo_key', row.cover_photo_key,
            'project_status', row.project_status,
            'member_count', row.member_count,
            'last_message_id', row.last_message_id,
            'last_sender_id', row.last_sender_id,
            'last_sender_name', row.last_sender_name,
            'last_message_type', row.last_message_type,
            'last_content', row.last_content,
            'last_has_photo', row.last_has_photo,
            'last_mentioned_me', row.last_mentioned_me,
            'last_created_at', row.last_created_at,
            'unread_count', row.unread_count,
            'unread_mention_count', row.unread_mention_count
        )
        order by row.last_created_at desc, row.last_message_id desc
    ), '[]'::jsonb) into v_items
    from (
        select
            p.id as project_id,
            p.name as project_name,
            p.color_hex,
            p.cover_photo_key,
            p.status as project_status,
            (
                select count(*)
                from public.project_members pm2
                where pm2.project_id = p.id and pm2.status = 'active'
            ) as member_count,
            last_msg.id as last_message_id,
            last_msg.sender_id as last_sender_id,
            last_msg.sender_name as last_sender_name,
            last_msg.message_type as last_message_type,
            last_msg.content as last_content,
            (last_msg.photo_key is not null) as last_has_photo,
            (
                last_msg.sender_id <> uid
                and (
                    last_msg.mentions_all
                    or uid = any(last_msg.mentioned_user_ids)
                )
            ) as last_mentioned_me,
            last_msg.created_at as last_created_at,
            (
                select count(*)
                from public.project_messages um
                where um.project_id = p.id
                  and um.sender_id <> uid
                  and (
                      rmsg.id is null
                      or (um.created_at, um.id) > (rmsg.created_at, rmsg.id)
                  )
            ) as unread_count,
            (
                select count(*)
                from public.project_messages um
                where um.project_id = p.id
                  and um.sender_id <> uid
                  and (
                      rmsg.id is null
                      or (um.created_at, um.id) > (rmsg.created_at, rmsg.id)
                  )
                  and (
                      um.mentions_all
                      or uid = any(um.mentioned_user_ids)
                  )
            ) as unread_mention_count
        from public.project_members pm
        join public.projects p on p.id = pm.project_id
        left join public.project_messages rmsg on rmsg.id = pm.last_read_message_id
        join lateral (
            select
                m.id,
                m.sender_id,
                coalesce(nullif(trim(u.full_name), ''), 'Partner') as sender_name,
                m.message_type,
                m.content,
                m.photo_key,
                m.mentioned_user_ids,
                m.mentions_all,
                m.created_at
            from public.project_messages m
            left join public.users u on u.id = m.sender_id
            where m.project_id = p.id
            order by m.created_at desc, m.id desc
            limit 1
        ) last_msg on true
        where pm.user_id = uid
          and pm.status = 'active'
    ) row;

    return v_items;
end;
$$;
