-- Chat @mentions: store individually mentioned active member IDs and @All flag on project_messages,
-- return them from send_chat_message / get_project_messages, and expose them to OneSignal chat push.

alter table public.project_messages
    add column if not exists mentioned_user_ids uuid[] not null default '{}',
    add column if not exists mentions_all boolean not null default false;

drop function if exists public.send_chat_message(uuid, text, uuid, text);

create or replace function public.send_chat_message(
    p_project_id uuid,
    p_content text,
    p_referenced_entry_id uuid default null,
    p_photo_key text default null,
    p_mentioned_user_ids uuid[] default '{}',
    p_mentions_all boolean default false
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
    v_mentioned_ids uuid[] := '{}';
begin
    if not public.has_project_permission(p_project_id, uid, 'chat:send') then
        raise exception 'FORBIDDEN: Missing chat:send permission';
    end if;
    if coalesce(trim(p_content), '') = '' and v_photo is null then
        raise exception 'VALIDATION: Message cannot be empty';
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
        mentions_all
    )
    values (
        p_project_id,
        uid,
        'text',
        coalesce(trim(p_content), ''),
        p_referenced_entry_id,
        v_photo,
        coalesce(v_mentioned_ids, '{}'::uuid[]),
        coalesce(p_mentions_all, false)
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
        'mentioned_user_ids', coalesce(to_jsonb(v_msg.mentioned_user_ids), '[]'::jsonb),
        'mentions_all', v_msg.mentions_all,
        'created_at', v_msg.created_at
    );
end;
$$;

create or replace function public.get_project_messages(
    p_project_id uuid,
    p_after_id uuid default null,
    p_limit int default 50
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
                    jsonb_build_object('user_id', ru.id, 'full_name', ru.full_name, 'avatar_url', ru.avatar_url)
                    order by ru.full_name
                ), '[]'::jsonb)
                from public.project_members rpm
                join public.users ru on ru.id = rpm.user_id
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
    left join public.journal_entries je on je.id = m.referenced_entry_id;

    return v_messages;
end;
$$;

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
