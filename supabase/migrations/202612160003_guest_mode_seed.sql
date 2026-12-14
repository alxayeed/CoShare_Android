-- Guest Mode demo project seeder.
-- Called by the Edge Function (service_role) when a tester taps "Continue as Guest".
-- Creates a private, isolated, full-featured demo project for the guest user with
-- 3 partners, 2 collection rounds (1 closed, 1 open), balanced ledger entries, and
-- rich chat messages (pinned, bookmarked, replied, @mentioned, reacted, linked).

create or replace function public.seed_guest_demo_project(
    p_guest_user_id uuid,
    p_partner1_id uuid,
    p_partner2_id uuid
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions, pg_temp
as $$
declare
    v_project_id uuid;
    v_org_role_id uuid;
    v_partner_role_id uuid;
    v_invite_code text;
    v_round1_id uuid;
    v_round2_id uuid;
    v_expense_pump_id uuid;
    v_income_harvest_id uuid;
    v_msg1_id uuid;
    v_msg2_id uuid;
    v_msg3_id uuid;
    v_msg4_id uuid;
    v_msg5_id uuid;
    v_dues_r1 jsonb;
    v_dues_r2 jsonb;
begin
    v_invite_code := 'DEMO-' || upper(substr(replace(gen_random_uuid()::text, '-', ''), 1, 6));

    -- Mark onboarding tour completed for guest so they can explore immediately
    update public.users
    set tour_completed_at = coalesce(tour_completed_at, now())
    where id = p_guest_user_id;

    -- 1. Create isolated demo project
    insert into public.projects (
        name,
        description,
        project_type,
        currency,
        color_hex,
        target_capital,
        target_end_date,
        partner_count,
        invite_code,
        created_by
    )
    values (
        'Green Valley Agro (Demo)',
        'Interactive guest sandbox with sample partners, collection rounds, expenses, revenue, and chat. Feel free to add, edit, or test anything!',
        'shared_business',
        'BDT',
        '#0891B2',
        300000,
        current_date + interval '90 days',
        3,
        v_invite_code,
        p_guest_user_id
    )
    returning id into v_project_id;

    -- 2. Chart of Accounts
    insert into public.accounts (project_id, code, name, account_type, normal_balance) values
        (v_project_id, '1010', 'Project Cash Vault', 'asset', 'debit'),
        (v_project_id, '1030', 'Member Cash Custody', 'asset', 'debit'),
        (v_project_id, '2010', 'Member Advances Payable', 'liability', 'credit'),
        (v_project_id, '3010', 'Contributed Capital', 'equity', 'credit'),
        (v_project_id, '3020', 'Member Drawings', 'equity', 'debit'),
        (v_project_id, '4010', 'Sales Revenue', 'revenue', 'credit'),
        (v_project_id, '5010', 'Operational Expenses', 'expense', 'debit');

    -- 3. Roles & permissions
    insert into public.project_roles (project_id, name, is_system_default)
    values (v_project_id, 'Organizer', true)
    returning id into v_org_role_id;

    insert into public.project_roles (project_id, name, is_system_default)
    values (v_project_id, 'Partner', true)
    returning id into v_partner_role_id;

    insert into public.project_role_permissions (role_id, permission_id)
    select v_org_role_id, id from public.permissions;

    insert into public.project_role_permissions (role_id, permission_id)
    select v_partner_role_id, id
    from public.permissions
    where key in ('entry:create:personal', 'entry:create:vault', 'entry:reverse:own', 'chat:send', 'audit:view');

    -- 4. Members: Guest (Organizer) + 2 Demo Partners
    insert into public.project_members (project_id, user_id, role_id, status, joined_at) values
        (v_project_id, p_guest_user_id, v_org_role_id, 'active', now() - interval '45 days'),
        (v_project_id, p_partner1_id, v_partner_role_id, 'active', now() - interval '44 days'),
        (v_project_id, p_partner2_id, v_partner_role_id, 'active', now() - interval '44 days');

    -- 5. Collection Round 1 (Closed — everyone paid 50,000)
    v_dues_r1 := jsonb_build_array(
        jsonb_build_object('member_id', p_guest_user_id, 'capital_before', 0, 'due', 50000),
        jsonb_build_object('member_id', p_partner1_id, 'capital_before', 0, 'due', 50000),
        jsonb_build_object('member_id', p_partner2_id, 'capital_before', 0, 'due', 50000)
    );
    insert into public.capital_calls (
        project_id, title, amount_per_member, due_on, member_dues, status, created_by, created_at
    )
    values (
        v_project_id,
        'Seed & Land Prep Round',
        50000,
        current_date - interval '25 days',
        v_dues_r1,
        'closed',
        p_guest_user_id,
        now() - interval '40 days'
    )
    returning id into v_round1_id;

    -- Round 1 deposits
    perform public.internal_insert_ledger_entry(
        v_project_id, p_guest_user_id, 'capital_deposit', 'vault', 50000,
        'Round 1 contribution — Seed & Land Prep',
        current_date - 35, now() - interval '35 days', gen_random_uuid(), null, v_round1_id, null, null
    );
    perform public.internal_insert_ledger_entry(
        v_project_id, p_partner1_id, 'capital_deposit', 'vault', 50000,
        'Round 1 contribution — Seed & Land Prep',
        current_date - 34, now() - interval '34 days', gen_random_uuid(), null, v_round1_id, null, null
    );
    perform public.internal_insert_ledger_entry(
        v_project_id, p_partner2_id, 'capital_deposit', 'vault', 50000,
        'Round 1 contribution — Seed & Land Prep',
        current_date - 33, now() - interval '33 days', gen_random_uuid(), null, v_round1_id, null, null
    );

    -- 6. Collection Round 2 (Open — Guest & Nadia paid 30,000, Rafiul paid 15,000)
    v_dues_r2 := jsonb_build_array(
        jsonb_build_object('member_id', p_guest_user_id, 'capital_before', 50000, 'due', 30000),
        jsonb_build_object('member_id', p_partner1_id, 'capital_before', 50000, 'due', 30000),
        jsonb_build_object('member_id', p_partner2_id, 'capital_before', 50000, 'due', 30000)
    );
    insert into public.capital_calls (
        project_id, title, amount_per_member, due_on, member_dues, status, created_by, created_at
    )
    values (
        v_project_id,
        'Irrigation & Equipment Round',
        30000,
        current_date + interval '10 days',
        v_dues_r2,
        'open',
        p_guest_user_id,
        now() - interval '14 days'
    )
    returning id into v_round2_id;

    perform public.internal_insert_ledger_entry(
        v_project_id, p_guest_user_id, 'capital_deposit', 'vault', 30000,
        'Round 2 contribution — Irrigation & Equipment',
        current_date - 12, now() - interval '12 days', gen_random_uuid(), null, v_round2_id, null, null
    );
    perform public.internal_insert_ledger_entry(
        v_project_id, p_partner1_id, 'capital_deposit', 'vault', 30000,
        'Round 2 contribution — Irrigation & Equipment',
        current_date - 10, now() - interval '10 days', gen_random_uuid(), null, v_round2_id, null, null
    );
    perform public.internal_insert_ledger_entry(
        v_project_id, p_partner2_id, 'capital_deposit', 'vault', 15000,
        'Partial Round 2 deposit — balance coming Friday',
        current_date - 8, now() - interval '8 days', gen_random_uuid(), null, v_round2_id, null, null
    );

    -- 7. Expenses & Revenue
    v_expense_pump_id := public.internal_insert_ledger_entry(
        v_project_id, p_partner1_id, 'expense', 'vault', 42000,
        'Deep tube-well pump & PVC piping installation',
        current_date - 7, now() - interval '7 days', gen_random_uuid(), null, null, null, null
    );
    perform public.internal_insert_ledger_entry(
        v_project_id, p_guest_user_id, 'expense', 'personal', 18500,
        'Organic fertilizer & hybrid seeds (paid from pocket)',
        current_date - 5, now() - interval '5 days', gen_random_uuid(), null, null, null, null
    );
    v_income_harvest_id := public.internal_insert_ledger_entry(
        v_project_id, p_partner2_id, 'income', 'vault', 64000,
        'First early-harvest wholesale delivery to Bogura market',
        current_date - 2, now() - interval '2 days', gen_random_uuid(), null, null, null, null
    );

    -- 8. Rich chat messages (pinned, referenced entry, reply, @mention, bookmark, reactions, link)
    insert into public.project_messages (
        project_id, sender_id, message_type, content, pinned_at, pinned_by, created_at
    )
    values (
        v_project_id,
        p_partner1_id,
        'text',
        'Welcome to Green Valley Agro! Season checklist & supplier sheet: https://coshare.app/demo-checklist',
        now() - interval '6 days',
        p_guest_user_id,
        now() - interval '6 days'
    )
    returning id into v_msg1_id;

    insert into public.project_messages (
        project_id, sender_id, message_type, content, referenced_entry_id, created_at
    )
    values (
        v_project_id,
        p_partner2_id,
        'text',
        'Pump installation is done and tested at full pressure. Logged the vault expense here.',
        v_expense_pump_id,
        now() - interval '5 days'
    )
    returning id into v_msg2_id;

    insert into public.project_messages (
        project_id, sender_id, message_type, content, reply_to_message_id, created_at
    )
    values (
        v_project_id,
        p_guest_user_id,
        'text',
        'Awesome work! I covered the fertilizer & seeds from pocket — already added to the ledger.',
        v_msg2_id,
        now() - interval '4 days'
    )
    returning id into v_msg3_id;

    insert into public.project_messages (
        project_id, sender_id, message_type, content, mentioned_user_ids, mentions_all, created_at
    )
    values (
        v_project_id,
        p_partner1_id,
        'text',
        '@Guest Explorer Irrigation round is almost complete — only 15,000 remaining from Rafiul.',
        array[p_guest_user_id],
        false,
        now() - interval '2 days'
    )
    returning id into v_msg4_id;

    insert into public.project_messages (
        project_id, sender_id, message_type, content, referenced_entry_id, created_at
    )
    values (
        v_project_id,
        p_partner2_id,
        'text',
        'First harvest wholesale payment of 64,000 BDT is in the vault! Great start to the season.',
        v_income_harvest_id,
        now() - interval '1 day'
    )
    returning id into v_msg5_id;

    -- Bookmark one message for the guest so Starred tab is populated right away
    insert into public.chat_message_bookmarks (user_id, project_id, message_id)
    values (p_guest_user_id, v_project_id, v_msg1_id)
    on conflict do nothing;

    -- Sample emoji reactions
    insert into public.chat_message_reactions (message_id, project_id, user_id, emoji) values
        (v_msg3_id, v_project_id, p_partner1_id, '👍'),
        (v_msg3_id, v_project_id, p_partner2_id, '✅'),
        (v_msg5_id, v_project_id, p_partner1_id, '🎉'),
        (v_msg5_id, v_project_id, p_guest_user_id, '🎉')
    on conflict do nothing;

    -- Mark messages up to msg3 as read by guest so msg4 (@mention) & msg5 show realistic unread/mention badges!
    update public.project_members
    set last_read_message_id = v_msg3_id,
        last_delivered_message_id = v_msg5_id
    where project_id = v_project_id and user_id = p_guest_user_id;

    update public.project_members
    set last_read_message_id = v_msg5_id,
        last_delivered_message_id = v_msg5_id
    where project_id = v_project_id and user_id in (p_partner1_id, p_partner2_id);

    return jsonb_build_object(
        'project_id', v_project_id,
        'invite_code', v_invite_code
    );
end;
$$;

revoke all on function public.seed_guest_demo_project(uuid, uuid, uuid) from public, anon, authenticated;
grant execute on function public.seed_guest_demo_project(uuid, uuid, uuid) to service_role;
