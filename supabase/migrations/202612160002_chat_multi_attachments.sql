-- Multi-attachment support per chat message (up to 5 images and 3 files per message).
-- Keeps legacy photo_key and attachment_* columns populated with the first image/file for
-- backward compatibility with inbox previews, archival jobs, and older clients.

alter table public.project_messages
    add column if not exists attachments jsonb not null default '[]'::jsonb;

create index if not exists project_messages_attachments_gin_idx
    on public.project_messages using gin (attachments)
    where jsonb_array_length(attachments) > 0;

-- Updated send_chat_message RPC with p_attachments jsonb array
drop function if exists public.send_chat_message(uuid, text, uuid, text, uuid[], boolean, uuid, text, text, text, bigint);

create or replace function public.send_chat_message(
    p_project_id uuid,
    p_content text,
    p_referenced_entry_id uuid default null,
    p_photo_key text default null,
    p_mentioned_user_ids uuid[] default '{}',
    p_mentions_all boolean default false,
    p_reply_to_message_id uuid default null,
    p_attachment_key text default null,
    p_attachment_name text default null,
    p_attachment_mime text default null,
    p_attachment_size bigint default null,
    p_attachments jsonb default '[]'::jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_msg public.project_messages%rowtype;
    v_photo text := nullif(trim(coalesce(p_photo_key, '')), '');
    v_attachment_key text := nullif(trim(coalesce(p_attachment_key, '')), '');
    v_attachment_name text := nullif(trim(coalesce(p_attachment_name, '')), '');
    v_attachment_mime text := nullif(trim(coalesce(p_attachment_mime, '')), '');
    v_attachment_size bigint := case when v_attachment_key is not null then p_attachment_size else null end;
    v_attachments jsonb := '[]'::jsonb;
    v_img_count int := 0;
    v_file_count int := 0;
    v_first_img jsonb := null;
    v_first_file jsonb := null;
    v_mentioned_ids uuid[] := '{}';
    v_reply_id uuid := null;
    v_reply_json jsonb := null;
begin
    if not public.has_project_permission(p_project_id, uid, 'chat:send') then
        raise exception 'FORBIDDEN: Missing chat:send permission';
    end if;

    -- Normalize incoming p_attachments if it is a JSON array
    if p_attachments is not null and jsonb_typeof(p_attachments) = 'array' and jsonb_array_length(p_attachments) > 0 then
        select coalesce(jsonb_agg(
            jsonb_build_object(
                'kind', case when lower(coalesce(elem->>'kind', '')) = 'image' then 'image' else 'file' end,
                'key', trim(elem->>'key'),
                'name', nullif(trim(coalesce(elem->>'name', '')), ''),
                'mime', nullif(trim(coalesce(elem->>'mime', '')), ''),
                'size', case when (elem->>'size') ~ '^[0-9]+$' then (elem->>'size')::bigint else null end
            )
        ), '[]'::jsonb)
        into v_attachments
        from jsonb_array_elements(p_attachments) as elem
        where nullif(trim(coalesce(elem->>'key', '')), '') is not null;
    else
        -- Backfill array from legacy single-attachment arguments if provided
        if v_photo is not null then
            v_attachments := v_attachments || jsonb_build_array(
                jsonb_build_object('kind', 'image', 'key', v_photo, 'name', null, 'mime', 'image/jpeg', 'size', null)
            );
        end if;
        if v_attachment_key is not null then
            v_attachments := v_attachments || jsonb_build_array(
                jsonb_build_object('kind', 'file', 'key', v_attachment_key, 'name', v_attachment_name, 'mime', v_attachment_mime, 'size', v_attachment_size)
            );
        end if;
    end if;

    select
        count(*) filter (where elem->>'kind' = 'image'),
        count(*) filter (where elem->>'kind' = 'file')
    into v_img_count, v_file_count
    from jsonb_array_elements(v_attachments) as elem;

    if v_img_count > 5 then
        raise exception 'VALIDATION: At most 5 images allowed per message';
    end if;
    if v_file_count > 3 then
        raise exception 'VALIDATION: At most 3 files allowed per message';
    end if;

    -- Keep legacy single columns synced with first image / first file
    if v_photo is null and v_img_count > 0 then
        select elem into v_first_img
        from jsonb_array_elements(v_attachments) as elem
        where elem->>'kind' = 'image'
        limit 1;
        v_photo := v_first_img->>'key';
    end if;

    if v_attachment_key is null and v_file_count > 0 then
        select elem into v_first_file
        from jsonb_array_elements(v_attachments) as elem
        where elem->>'kind' = 'file'
        limit 1;
        v_attachment_key := v_first_file->>'key';
        v_attachment_name := v_first_file->>'name';
        v_attachment_mime := v_first_file->>'mime';
        v_attachment_size := case when (v_first_file->>'size') ~ '^[0-9]+$' then (v_first_file->>'size')::bigint else null end;
    end if;

    if coalesce(trim(p_content), '') = '' and v_photo is null and v_attachment_key is null and jsonb_array_length(v_attachments) = 0 then
        raise exception 'VALIDATION: Message cannot be empty';
    end if;

    if p_reply_to_message_id is not null then
        select rm.id,
               jsonb_build_object(
                   'id', rm.id,
                   'sender_id', rm.sender_id,
                   'sender_name', coalesce(nullif(trim(ru.full_name), ''), 'Partner'),
                   'content', rm.content,
                   'has_photo', rm.photo_key is not null,
                   'attachment_name', rm.attachment_name
               )
        into v_reply_id, v_reply_json
        from public.project_messages rm
        left join public.users ru on ru.id = rm.sender_id
        where rm.id = p_reply_to_message_id
          and rm.project_id = p_project_id;
    end if;

    select coalesce(array_agg(distinct pm.user_id), '{}'::uuid[])
    into v_mentioned_ids
    from public.project_members pm
    where pm.project_id = p_project_id
      and pm.status = 'active'
      and pm.user_id <> uid
      and pm.user_id = any(coalesce(p_mentioned_user_ids, '{}'::uuid[]));

    insert into public.project_messages (
        project_id,
        sender_id,
        message_type,
        content,
        referenced_entry_id,
        photo_key,
        mentioned_user_ids,
        mentions_all,
        reply_to_message_id,
        attachment_key,
        attachment_name,
        attachment_mime,
        attachment_size,
        attachments
    )
    values (
        p_project_id,
        uid,
        'text',
        coalesce(trim(p_content), ''),
        p_referenced_entry_id,
        v_photo,
        coalesce(v_mentioned_ids, '{}'::uuid[]),
        coalesce(p_mentions_all, false),
        v_reply_id,
        v_attachment_key,
        v_attachment_name,
        v_attachment_mime,
        v_attachment_size,
        v_attachments
    )
    returning * into v_msg;

    update public.project_members
    set last_read_message_id = v_msg.id
    where project_id = p_project_id and user_id = uid;

    return jsonb_build_object(
        'id', v_msg.id,
        'project_id', v_msg.project_id,
        'sender_id', v_msg.sender_id,
        'message_type', v_msg.message_type,
        'content', v_msg.content,
        'referenced_entry_id', v_msg.referenced_entry_id,
        'photo_key', v_msg.photo_key,
        'attachment_key', v_msg.attachment_key,
        'attachment_name', v_msg.attachment_name,
        'attachment_mime', v_msg.attachment_mime,
        'attachment_size', v_msg.attachment_size,
        'attachments', v_msg.attachments,
        'reply_to_message_id', v_msg.reply_to_message_id,
        'reply_to', v_reply_json,
        'pinned_at', v_msg.pinned_at,
        'pinned_by', v_msg.pinned_by,
        'pinned_by_name', null,
        'is_bookmarked', false,
        'reactions', '[]'::jsonb,
        'mentioned_user_ids', coalesce(to_jsonb(v_msg.mentioned_user_ids), '[]'::jsonb),
        'mentions_all', v_msg.mentions_all,
        'created_at', v_msg.created_at
    );
end;
$$;

-- Update get_project_messages to include attachments jsonb and search across attachment names in jsonb
create or replace function public.get_project_messages(
    p_project_id uuid,
    p_after_id uuid default null,
    p_limit int default 50,
    p_search text default null
)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_after_created_at timestamptz := null;
    v_search text := nullif(trim(coalesce(p_search, '')), '');
    v_messages jsonb;
begin
    if not exists (
        select 1 from public.project_members
        where project_id = p_project_id and user_id = uid and status = 'active'
    ) then
        raise exception 'FORBIDDEN: Not an active member';
    end if;

    if p_after_id is not null then
        select created_at into v_after_created_at
        from public.project_messages
        where id = p_after_id and project_id = p_project_id;
    end if;

    with selected as (
        select m.*
        from public.project_messages m
        where m.project_id = p_project_id
          and (
              v_after_created_at is null
              or (m.created_at, m.id) > (v_after_created_at, p_after_id)
          )
          and (
              v_search is null
              or m.content ilike '%' || v_search || '%'
              or coalesce(m.attachment_name, '') ilike '%' || v_search || '%'
              or exists (
                  select 1
                  from jsonb_array_elements(coalesce(m.attachments, '[]'::jsonb)) as a
                  where coalesce(a->>'name', '') ilike '%' || v_search || '%'
              )
          )
        order by
            case when v_after_created_at is null then m.created_at end desc,
            case when v_after_created_at is not null then m.created_at end asc,
            m.id asc
        limit p_limit
    )
    select coalesce(jsonb_agg(
        jsonb_build_object(
            'id', m.id,
            'project_id', m.project_id,
            'sender_id', m.sender_id,
            'sender_name', u.full_name,
            'sender_avatar_url', u.avatar_url,
            'message_type', m.message_type,
            'content', m.content,
            'referenced_entry_id', m.referenced_entry_id,
            'photo_key', m.photo_key,
            'attachment_key', m.attachment_key,
            'attachment_name', m.attachment_name,
            'attachment_mime', m.attachment_mime,
            'attachment_size', m.attachment_size,
            'attachments', coalesce(m.attachments, '[]'::jsonb),
            'reply_to_message_id', m.reply_to_message_id,
            'reply_to', case when rm.id is not null then jsonb_build_object(
                'id', rm.id,
                'sender_id', rm.sender_id,
                'sender_name', coalesce(nullif(trim(ru.full_name), ''), 'Partner'),
                'content', rm.content,
                'has_photo', rm.photo_key is not null,
                'attachment_name', rm.attachment_name
            ) else null end,
            'pinned_at', m.pinned_at,
            'pinned_by', m.pinned_by,
            'pinned_by_name', pu.full_name,
            'is_bookmarked', exists (
                select 1 from public.chat_message_bookmarks bm
                where bm.message_id = m.id and bm.user_id = uid
            ),
            'reactions', coalesce((
                select jsonb_agg(
                    jsonb_build_object(
                        'emoji', rg.emoji,
                        'count', rg.cnt,
                        'user_ids', rg.user_ids,
                        'reacted_by_me', rg.reacted_by_me
                    )
                    order by rg.first_at asc, rg.emoji asc
                )
                from (
                    select
                        r.emoji,
                        count(*)::int as cnt,
                        jsonb_agg(r.user_id order by r.created_at asc) as user_ids,
                        bool_or(r.user_id = uid) as reacted_by_me,
                        min(r.created_at) as first_at
                    from public.chat_message_reactions r
                    where r.message_id = m.id
                    group by r.emoji
                ) rg
            ), '[]'::jsonb),
            'mentioned_user_ids', coalesce(to_jsonb(m.mentioned_user_ids), '[]'::jsonb),
            'mentions_all', m.mentions_all,
            'referenced_entry', case when je.id is not null then jsonb_build_object(
                'id', je.id,
                'entry_type', je.entry_type,
                'description', je.description,
                'amount', (select coalesce(sum(jel.debit), 0) from public.journal_entry_lines jel where jel.journal_entry_id = je.id)
            ) else null end,
            'read_by', (
                select coalesce(jsonb_agg(
                    jsonb_build_object('user_id', rdu.id, 'full_name', rdu.full_name, 'avatar_url', rdu.avatar_url)
                    order by rdu.full_name
                ), '[]'::jsonb)
                from public.project_members rpm
                join public.users rdu on rdu.id = rpm.user_id
                join public.project_messages rmsg on rmsg.id = rpm.last_read_message_id
                where rpm.project_id = p_project_id
                  and rpm.status = 'active'
                  and rpm.user_id <> m.sender_id
                  and (rmsg.created_at, rmsg.id) >= (m.created_at, m.id)
            ),
            'delivered_to', (
                select coalesce(jsonb_agg(
                    jsonb_build_object('user_id', du.id, 'full_name', du.full_name, 'avatar_url', du.avatar_url)
                    order by du.full_name
                ), '[]'::jsonb)
                from public.project_members dpm
                join public.users du on du.id = dpm.user_id
                join public.project_messages dmsg on dmsg.id = dpm.last_delivered_message_id
                where dpm.project_id = p_project_id
                  and dpm.status = 'active'
                  and dpm.user_id <> m.sender_id
                  and (dmsg.created_at, dmsg.id) >= (m.created_at, m.id)
            ),
            'recipient_count', (
                select count(*)
                from public.project_members cpm
                where cpm.project_id = p_project_id
                  and cpm.status = 'active'
                  and cpm.user_id <> m.sender_id
            ),
            'created_at', m.created_at
        )
        order by m.created_at asc, m.id asc
    ), '[]'::jsonb) into v_messages
    from selected m
    join public.users u on u.id = m.sender_id
    left join public.project_messages rm on rm.id = m.reply_to_message_id
    left join public.users ru on ru.id = rm.sender_id
    left join public.users pu on pu.id = m.pinned_by
    left join public.journal_entries je on je.id = m.referenced_entry_id;

    return v_messages;
end;
$$;
