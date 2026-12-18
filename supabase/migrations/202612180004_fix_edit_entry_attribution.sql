-- Preserve the original partner's ledger attribution when an Organizer (or any user with
-- entry:reverse:any) edits another partner's journal entry.

create or replace function public.edit_ledger_entry(
    p_project_id uuid,
    p_entry_id uuid,
    p_new_idempotency_key uuid,
    p_entry_type text,
    p_custody text,
    p_amount numeric,
    p_description text,
    p_occurred_on date,
    p_photo_key text default null,
    p_capital_call_id uuid default null,
    p_target_member_id uuid default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    uid uuid := public.require_auth_user();
    v_existing_new_id uuid;
    v_existing_rev_id uuid;
    v_orig_creator_id uuid;
    v_orig_member_id uuid;
    v_orig_payer_id uuid;
    v_rev_id uuid;
    v_new_id uuid;
    v_effective_actor uuid;
    v_effective_target uuid;
begin
    select id into v_existing_new_id
    from public.journal_entries
    where project_id = p_project_id and idempotency_key = p_new_idempotency_key;

    if v_existing_new_id is not null then
        select id into v_existing_rev_id
        from public.journal_entries
        where reverses_entry_id = p_entry_id;

        return jsonb_build_object('reversal_entry_id', v_existing_rev_id, 'new_entry_id', v_existing_new_id);
    end if;

    select created_by into v_orig_creator_id
    from public.journal_entries
    where id = p_entry_id and project_id = p_project_id;

    select jel.member_id into v_orig_member_id
    from public.journal_entry_lines jel
    where jel.journal_entry_id = p_entry_id and jel.member_id is not null
    order by jel.credit desc, jel.debit desc
    limit 1;

    if p_entry_type = 'capital_settlement' then
        select jel.member_id into v_orig_payer_id
        from public.journal_entry_lines jel
        where jel.journal_entry_id = p_entry_id and jel.member_id is not null and jel.debit > 0
        limit 1;
        v_effective_actor := coalesce(v_orig_creator_id, uid);
        v_effective_target := coalesce(p_target_member_id, v_orig_payer_id);
    else
        v_effective_actor := uid;
        v_effective_target := coalesce(p_target_member_id, v_orig_member_id, v_orig_creator_id, uid);
    end if;

    v_rev_id := public.reverse_ledger_entry(p_project_id, p_entry_id, 'Edited', public.generate_uuidv7());
    v_new_id := public.internal_insert_ledger_entry(
        p_project_id, v_effective_actor, p_entry_type, p_custody, p_amount, p_description,
        p_occurred_on, now(), p_new_idempotency_key, p_photo_key,
        p_capital_call_id, v_effective_target, null
    );
    return jsonb_build_object('reversal_entry_id', v_rev_id, 'new_entry_id', v_new_id);
end;
$$;
