-- Enforce at most one reaction per user per message (WhatsApp-style replacement on new emoji).

-- 1. Remove any pre-existing duplicate reactions by the same user on the same message,
-- keeping the most recent reaction.
delete from public.chat_message_reactions r
using (
    select
        ctid,
        row_number() over (
            partition by message_id, user_id
            order by created_at desc, emoji asc
        ) as rn
    from public.chat_message_reactions
) dup
where r.ctid = dup.ctid
  and dup.rn > 1;

-- 2. Narrow primary key from (message_id, user_id, emoji) to (message_id, user_id).
alter table public.chat_message_reactions
    drop constraint if exists chat_message_reactions_pkey;

alter table public.chat_message_reactions
    add constraint chat_message_reactions_pkey primary key (message_id, user_id);

-- 3. Update toggle_message_reaction RPC: tapping your current emoji removes it;
-- tapping a different emoji replaces your previous reaction atomically.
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
        on conflict (message_id, user_id) do update
            set emoji = excluded.emoji,
                created_at = now();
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
