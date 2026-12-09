-- Chat delivery receipts (Sent -> Delivered -> Seen).
--   * project_members.last_delivered_message_id: newest message a member's device has received.
--   * mark_messages_delivered / mark_messages_read only ever move forward, and a read implies delivered.
--   * get_project_messages returns delivered_to + recipient_count alongside read_by.
--   * project_members joins the realtime publication so receipt changes reach other clients live.

alter table public.project_members
    add column if not exists last_delivered_message_id uuid;

create or replace function public.mark_messages_delivered(p_project_id uuid, p_last_delivered_message_id uuid)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_new record;
    v_cur record;
begin
    select created_at, id into v_new
    from public.project_messages
    where id = p_last_delivered_message_id and project_id = p_project_id;
    if not found then
        return;
    end if;

    select m.created_at, m.id into v_cur
    from public.project_members pm
    join public.project_messages m on m.id = pm.last_delivered_message_id
    where pm.project_id = p_project_id and pm.user_id = uid;

    if v_cur.id is null or (v_new.created_at, v_new.id) > (v_cur.created_at, v_cur.id) then
        update public.project_members
        set last_delivered_message_id = p_last_delivered_message_id
        where project_id = p_project_id and user_id = uid and status = 'active';
    end if;
end;
$$;

create or replace function public.mark_messages_read(p_project_id uuid, p_last_read_message_id uuid)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_new record;
    v_cur_read record;
    v_cur_deliv record;
begin
    select created_at, id into v_new
    from public.project_messages
    where id = p_last_read_message_id and project_id = p_project_id;
    if not found then
        return;
    end if;

    select rm.created_at as read_at, rm.id as read_id, dm.created_at as deliv_at, dm.id as deliv_id
    into v_cur_read
    from public.project_members pm
    left join public.project_messages rm on rm.id = pm.last_read_message_id
    left join public.project_messages dm on dm.id = pm.last_delivered_message_id
    where pm.project_id = p_project_id and pm.user_id = uid and pm.status = 'active';
    if not found then
        return;
    end if;

    update public.project_members
    set last_read_message_id = case
            when v_cur_read.read_id is null
              or (v_new.created_at, v_new.id) > (v_cur_read.read_at, v_cur_read.read_id)
            then p_last_read_message_id else last_read_message_id end,
        last_delivered_message_id = case
            when v_cur_read.deliv_id is null
              or (v_new.created_at, v_new.id) > (v_cur_read.deliv_at, v_cur_read.deliv_id)
            then p_last_read_message_id else last_delivered_message_id end
    where project_id = p_project_id and user_id = uid and status = 'active';
end;
$$;

-- Sending a message means the sender has seen and received it.
create or replace function public.send_chat_message_receipt_sync()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
begin
    update public.project_members
    set last_delivered_message_id = new.id
    where project_id = new.project_id and user_id = new.sender_id;
    return new;
end;
$$;

drop trigger if exists trg_project_messages_sender_receipt on public.project_messages;
create trigger trg_project_messages_sender_receipt
after insert on public.project_messages
for each row execute function public.send_chat_message_receipt_sync();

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

do $$
begin
    if not exists (
        select 1 from pg_publication_tables
        where pubname = 'supabase_realtime'
          and schemaname = 'public'
          and tablename = 'project_members'
    ) then
        alter publication supabase_realtime add table public.project_members;
    end if;
end $$;
