-- Rich chat features:
--   1. Document/file attachments on project_messages + expanded coshare-media MIME types (up to 10 MB)
--   2. Reply / quote a message (reply_to_message_id)
--   3. Shared pinned messages (pinned_at, pinned_by)
--   4. Personal per-user message bookmarks / starred messages (chat_message_bookmarks)
--   5. Emoji reactions (chat_message_reactions) with Realtime support
--   6. In-chat search parameter on get_project_messages

-- 1. Columns on project_messages
alter table public.project_messages
    add column if not exists reply_to_message_id uuid references public.project_messages(id) on delete set null,
    add column if not exists attachment_key text,
    add column if not exists attachment_name text,
    add column if not exists attachment_mime text,
    add column if not exists attachment_size bigint,
    add column if not exists pinned_at timestamptz,
    add column if not exists pinned_by uuid references public.users(id) on delete set null;

create index if not exists project_messages_pinned_idx
    on public.project_messages (project_id, pinned_at desc)
    where pinned_at is not null;

create index if not exists project_messages_attachment_idx
    on public.project_messages (project_id, created_at desc)
    where attachment_key is not null;

-- 2. Personal bookmarks / starred messages
create table if not exists public.chat_message_bookmarks (
    user_id uuid not null references public.users(id) on delete cascade,
    project_id uuid not null references public.projects(id) on delete cascade,
    message_id uuid not null references public.project_messages(id) on delete cascade,
    created_at timestamptz not null default now(),
    primary key (user_id, message_id)
);

create index if not exists chat_message_bookmarks_user_project_idx
    on public.chat_message_bookmarks (user_id, project_id, created_at desc);

alter table public.chat_message_bookmarks enable row level security;

drop policy if exists chat_message_bookmarks_own_select on public.chat_message_bookmarks;
create policy chat_message_bookmarks_own_select
    on public.chat_message_bookmarks
    for select
    using (user_id = auth.uid());

-- 3. Emoji reactions
create table if not exists public.chat_message_reactions (
    message_id uuid not null references public.project_messages(id) on delete cascade,
    project_id uuid not null references public.projects(id) on delete cascade,
    user_id uuid not null references public.users(id) on delete cascade,
    emoji text not null check (char_length(emoji) between 1 and 16),
    created_at timestamptz not null default now(),
    primary key (message_id, user_id, emoji)
);

create index if not exists chat_message_reactions_project_message_idx
    on public.chat_message_reactions (project_id, message_id);

alter table public.chat_message_reactions enable row level security;

drop policy if exists chat_message_reactions_member_select on public.chat_message_reactions;
create policy chat_message_reactions_member_select
    on public.chat_message_reactions
    for select
    using (
        exists (
            select 1
            from public.project_members pm
            where pm.project_id = chat_message_reactions.project_id
              and pm.user_id = auth.uid()
              and pm.status = 'active'
        )
    );

-- Ensure chat_message_reactions is in supabase_realtime publication for live reaction sync
do $$
begin
    if exists (select 1 from pg_publication where pubname = 'supabase_realtime') then
        if not exists (
            select 1
            from pg_publication_tables
            where pubname = 'supabase_realtime'
              and schemaname = 'public'
              and tablename = 'chat_message_reactions'
        ) then
            alter publication supabase_realtime add table public.chat_message_reactions;
        end if;
    end if;
end $$;

-- 4. Expand coshare-media bucket allowed MIME types for common documents (up to 10 MB)
update storage.buckets
set file_size_limit = 10485760,
    allowed_mime_types = array[
        'image/jpeg',
        'image/png',
        'image/webp',
        'image/gif',
        'image/heic',
        'image/heif',
        'application/pdf',
        'application/msword',
        'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
        'application/vnd.ms-excel',
        'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
        'text/csv',
        'text/plain',
        'application/zip',
        'application/x-zip-compressed'
    ]
where id = 'coshare-media';

-- 5. Updated send_chat_message RPC
drop function if exists public.send_chat_message(uuid, text, uuid, text, uuid[], boolean);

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
    p_attachment_size bigint default null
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
    v_mentioned_ids uuid[] := '{}';
    v_reply_id uuid := null;
    v_reply_json jsonb := null;
begin
    if not public.has_project_permission(p_project_id, uid, 'chat:send') then
        raise exception 'FORBIDDEN: Missing chat:send permission';
    end if;
    if coalesce(trim(p_content), '') = '' and v_photo is null and v_attachment_key is null then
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
        attachment_size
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
        case when v_attachment_key is not null then p_attachment_size else null end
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

-- 6. Updated get_project_messages RPC (supports optional p_search)
drop function if exists public.get_project_messages(uuid, uuid, int);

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

-- 7. Toggle personal bookmark RPC
create or replace function public.toggle_bookmark_message(
    p_project_id uuid,
    p_message_id uuid
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_existed boolean := false;
begin
    if not exists (
        select 1 from public.project_members
        where project_id = p_project_id and user_id = uid and status = 'active'
    ) then
        raise exception 'FORBIDDEN: Not an active member';
    end if;

    if not exists (
        select 1 from public.project_messages
        where id = p_message_id and project_id = p_project_id
    ) then
        raise exception 'NOT_FOUND: Message not found';
    end if;

    delete from public.chat_message_bookmarks
    where user_id = uid and message_id = p_message_id
    returning true into v_existed;

    if coalesce(v_existed, false) then
        return jsonb_build_object('message_id', p_message_id, 'is_bookmarked', false);
    else
        insert into public.chat_message_bookmarks (user_id, project_id, message_id)
        values (uid, p_project_id, p_message_id)
        on conflict (user_id, message_id) do nothing;
        return jsonb_build_object('message_id', p_message_id, 'is_bookmarked', true);
    end if;
end;
$$;

-- 8. Toggle shared pin RPC
create or replace function public.toggle_pin_message(
    p_project_id uuid,
    p_message_id uuid
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_msg public.project_messages%rowtype;
    v_pinner_name text := null;
begin
    if not public.has_project_permission(p_project_id, uid, 'chat:send') then
        raise exception 'FORBIDDEN: Missing chat:send permission';
    end if;

    select * into v_msg
    from public.project_messages
    where id = p_message_id and project_id = p_project_id;

    if v_msg.id is null then
        raise exception 'NOT_FOUND: Message not found';
    end if;

    if v_msg.pinned_at is not null then
        update public.project_messages
        set pinned_at = null, pinned_by = null
        where id = p_message_id
        returning * into v_msg;
    else
        update public.project_messages
        set pinned_at = now(), pinned_by = uid
        where id = p_message_id
        returning * into v_msg;

        select u.full_name into v_pinner_name
        from public.users u
        where u.id = uid;
    end if;

    return jsonb_build_object(
        'message_id', v_msg.id,
        'is_pinned', v_msg.pinned_at is not null,
        'pinned_at', v_msg.pinned_at,
        'pinned_by', v_msg.pinned_by,
        'pinned_by_name', v_pinner_name
    );
end;
$$;

-- 9. Toggle emoji reaction RPC
create or replace function public.toggle_message_reaction(
    p_project_id uuid,
    p_message_id uuid,
    p_emoji text
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_emoji text := trim(coalesce(p_emoji, ''));
    v_deleted boolean := false;
    v_reactions jsonb;
begin
    if not exists (
        select 1 from public.project_members
        where project_id = p_project_id and user_id = uid and status = 'active'
    ) then
        raise exception 'FORBIDDEN: Not an active member';
    end if;

    if char_length(v_emoji) < 1 or char_length(v_emoji) > 16 then
        raise exception 'VALIDATION: Invalid emoji';
    end if;

    if not exists (
        select 1 from public.project_messages
        where id = p_message_id and project_id = p_project_id
    ) then
        raise exception 'NOT_FOUND: Message not found';
    end if;

    delete from public.chat_message_reactions
    where message_id = p_message_id and user_id = uid and emoji = v_emoji
    returning true into v_deleted;

    if not coalesce(v_deleted, false) then
        insert into public.chat_message_reactions (message_id, project_id, user_id, emoji)
        values (p_message_id, p_project_id, uid, v_emoji)
        on conflict (message_id, user_id, emoji) do nothing;
    end if;

    select coalesce(jsonb_agg(
        jsonb_build_object(
            'emoji', rg.emoji,
            'count', rg.cnt,
            'user_ids', rg.user_ids,
            'reacted_by_me', rg.reacted_by_me
        )
        order by rg.first_at asc, rg.emoji asc
    ), '[]'::jsonb) into v_reactions
    from (
        select
            r.emoji,
            count(*)::int as cnt,
            jsonb_agg(r.user_id order by r.created_at asc) as user_ids,
            bool_or(r.user_id = uid) as reacted_by_me,
            min(r.created_at) as first_at
        from public.chat_message_reactions r
        where r.message_id = p_message_id
        group by r.emoji
    ) rg;

    return jsonb_build_object(
        'message_id', p_message_id,
        'reactions', v_reactions
    );
end;
$$;

-- 10. Update chat_push_target to include attachment_name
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
        'attachment_name', m.attachment_name,
        'mentioned_user_ids', coalesce(to_jsonb(m.mentioned_user_ids), '[]'::jsonb),
        'mentions_all', m.mentions_all,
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

-- 11. Update get_chat_inbox to include last_attachment_name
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
            'last_attachment_name', row.last_attachment_name,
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
            last_msg.attachment_name as last_attachment_name,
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
                m.attachment_name,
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
