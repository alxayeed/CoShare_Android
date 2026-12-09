-- CoShare Phase 1 MVP: 16-Table PostgreSQL Schema, Immutability Triggers, Deferred Balance Check, Auth Sync & RLS

create extension if not exists pgcrypto;

-- Time-ordered UUIDv7 generator for PostgreSQL 17
create or replace function public.generate_uuidv7()
returns uuid
language plpgsql
volatile
as $$
declare
    unix_ts_ms bytea;
    uuid_bytes bytea;
begin
    unix_ts_ms := substring(int8send(floor(extract(epoch from clock_timestamp()) * 1000)::bigint) from 3 for 6);
    uuid_bytes := unix_ts_ms || gen_random_bytes(10);
    uuid_bytes := set_byte(uuid_bytes, 6, (get_byte(uuid_bytes, 6) & 15) | 112); -- version 7
    uuid_bytes := set_byte(uuid_bytes, 8, (get_byte(uuid_bytes, 8) & 63) | 128); -- variant RFC 4122
    return encode(uuid_bytes, 'hex')::uuid;
end;
$$;

-- ============================================================================
-- 1. IDENTITY & DEVICES (4 tables)
-- ============================================================================

create table public.users (
    id uuid primary key default public.generate_uuidv7(),
    email text unique,
    phone_country_code text,
    phone text unique,
    password_hash text,
    full_name text not null,
    bio text,
    avatar_url text,
    deleted_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint users_identity_check check (deleted_at is not null or email is not null or phone is not null)
);

create table public.user_auth_providers (
    id uuid primary key default public.generate_uuidv7(),
    user_id uuid not null references public.users(id),
    provider text not null,
    provider_user_id text not null,
    created_at timestamptz not null default now(),
    constraint uq_auth_provider unique (provider, provider_user_id)
);

create table public.user_devices (
    id uuid primary key default public.generate_uuidv7(),
    user_id uuid not null references public.users(id),
    fcm_token text not null unique,
    platform text not null check (platform in ('android', 'ios', 'web')),
    updated_at timestamptz not null default now()
);

create table public.refresh_tokens (
    id uuid primary key default public.generate_uuidv7(),
    user_id uuid not null references public.users(id),
    token_hash text not null unique,
    family_id uuid not null,
    expires_at timestamptz not null,
    revoked_at timestamptz,
    replaced_by uuid references public.refresh_tokens(id),
    created_at timestamptz not null default now()
);

-- ============================================================================
-- 2. PROJECTS & DYNAMIC RBAC (5 tables)
-- ============================================================================

create table public.projects (
    id uuid primary key default public.generate_uuidv7(),
    name text not null,
    description text,
    project_type text not null default 'shared_business',
    currency text not null default 'BDT',
    color_hex text not null default '#0891B2',
    cover_photo_key text,
    target_capital numeric(15, 2),
    target_end_date date,
    settings jsonb not null default '{"profit_split":"pro_rata_capital"}'::jsonb,
    invite_code text not null unique,
    status text not null default 'active' check (status in ('active', 'archived')),
    created_by uuid not null references public.users(id),
    created_at timestamptz not null default now()
);

create table public.permissions (
    id uuid primary key default public.generate_uuidv7(),
    key text not null unique,
    description text not null,
    module text not null
);

create table public.project_roles (
    id uuid primary key default public.generate_uuidv7(),
    project_id uuid not null references public.projects(id),
    name text not null,
    is_system_default boolean not null default false,
    created_at timestamptz not null default now(),
    constraint uq_project_role_name unique (project_id, name)
);

create table public.project_role_permissions (
    role_id uuid not null references public.project_roles(id),
    permission_id uuid not null references public.permissions(id),
    primary key (role_id, permission_id)
);

create table public.project_members (
    id uuid primary key default public.generate_uuidv7(),
    project_id uuid not null references public.projects(id),
    user_id uuid not null references public.users(id),
    role_id uuid not null references public.project_roles(id),
    status text not null check (status in ('pending_approval', 'invited', 'active', 'rejected', 'left', 'removed')),
    last_read_message_id uuid,
    joined_at timestamptz,
    created_at timestamptz not null default now(),
    constraint uq_project_member unique (project_id, user_id)
);

create index idx_project_members_user on public.project_members(user_id, status);
create index idx_project_members_project on public.project_members(project_id, status);

-- ============================================================================
-- 3. DOUBLE-ENTRY FINANCIAL LEDGER (5 tables)
-- ============================================================================

create table public.accounts (
    id uuid primary key default public.generate_uuidv7(),
    project_id uuid not null references public.projects(id),
    code text not null,
    name text not null,
    account_type text not null check (account_type in ('asset', 'liability', 'equity', 'revenue', 'expense')),
    normal_balance text not null check (normal_balance in ('debit', 'credit')),
    constraint uq_project_account_code unique (project_id, code)
);

create table public.capital_calls (
    id uuid primary key default public.generate_uuidv7(),
    project_id uuid not null references public.projects(id),
    title text not null,
    amount_per_member numeric(15, 2) not null check (amount_per_member > 0),
    due_on date,
    member_dues jsonb not null,
    status text not null default 'open' check (status in ('open', 'closed')),
    created_by uuid not null references public.users(id),
    created_at timestamptz not null default now()
);

create table public.entry_submissions (
    id uuid primary key default public.generate_uuidv7(),
    project_id uuid not null references public.projects(id),
    submitted_by uuid not null references public.users(id),
    idempotency_key uuid not null,
    payload jsonb not null,
    client_recorded_at timestamptz not null,
    hold_reason text not null check (hold_reason in ('author_inactive', 'project_archived')),
    status text not null default 'pending' check (status in ('pending', 'approved', 'declined')),
    decided_by uuid references public.users(id),
    decision_reason text,
    decided_at timestamptz,
    created_at timestamptz not null default now(),
    constraint uq_entry_submission_idempotency unique (project_id, idempotency_key)
);

create table public.journal_entries (
    id uuid primary key default public.generate_uuidv7(),
    project_id uuid not null references public.projects(id),
    entry_type text not null check (
        entry_type in (
            'capital_deposit',
            'expense',
            'income',
            'handover',
            'advance_repayment',
            'advance_to_capital',
            'capital_settlement',
            'profit_distribution',
            'reversal'
        )
    ),
    description text not null,
    occurred_on date not null,
    photo_key text,
    capital_call_id uuid references public.capital_calls(id),
    idempotency_key uuid not null,
    reverses_entry_id uuid references public.journal_entries(id),
    reversal_reason text,
    created_by uuid not null references public.users(id),
    client_recorded_at timestamptz not null,
    review_flag text check (review_flag is null or review_flag in ('vault_overdrawn')),
    submission_id uuid unique references public.entry_submissions(id),
    created_at timestamptz not null default now(),
    constraint uq_journal_entry_idempotency unique (project_id, idempotency_key),
    constraint uq_reverses_entry unique (reverses_entry_id)
);

create index idx_journal_entries_feed on public.journal_entries(project_id, occurred_on desc, client_recorded_at desc);

create table public.journal_entry_lines (
    id uuid primary key default public.generate_uuidv7(),
    journal_entry_id uuid not null references public.journal_entries(id),
    account_id uuid not null references public.accounts(id),
    member_id uuid references public.users(id),
    debit numeric(15, 2) not null default 0,
    credit numeric(15, 2) not null default 0,
    constraint chk_line_non_negative_exclusive check (debit >= 0 and credit >= 0 and not (debit > 0 and credit > 0))
);

create index idx_journal_entry_lines_entry on public.journal_entry_lines(journal_entry_id);
create index idx_journal_entry_lines_account on public.journal_entry_lines(account_id, member_id);

-- ============================================================================
-- 4. REAL-TIME CHAT & GOVERNANCE AUDIT (2 tables)
-- ============================================================================

create table public.project_messages (
    id uuid primary key default public.generate_uuidv7(),
    project_id uuid not null references public.projects(id),
    sender_id uuid not null references public.users(id),
    message_type text not null default 'text' check (message_type in ('text', 'ledger_event')),
    content text not null,
    referenced_entry_id uuid references public.journal_entries(id),
    created_at timestamptz not null default now()
);

create index idx_project_messages_feed on public.project_messages(project_id, created_at asc, id asc);

create table public.audit_logs (
    id uuid primary key default public.generate_uuidv7(),
    project_id uuid references public.projects(id),
    actor_id uuid not null references public.users(id),
    action text not null,
    entity_type text not null,
    entity_id uuid not null,
    before_state jsonb,
    after_state jsonb,
    metadata jsonb not null default '{}'::jsonb,
    created_at timestamptz not null default now()
);

create index idx_audit_logs_project on public.audit_logs(project_id, created_at desc);

-- ============================================================================
-- 5. IMMUTABILITY & DOUBLE-ENTRY TRIGGERS
-- ============================================================================

create or replace function public.prevent_row_mutation()
returns trigger
language plpgsql
as $$
begin
    raise exception 'Table % is append-only; UPDATE and DELETE are prohibited', tg_table_name;
end;
$$;

create trigger trg_journal_entries_immutable
before update or delete on public.journal_entries
for each row execute function public.prevent_row_mutation();

create trigger trg_journal_entry_lines_immutable
before update or delete on public.journal_entry_lines
for each row execute function public.prevent_row_mutation();

create trigger trg_audit_logs_immutable
before update or delete on public.audit_logs
for each row execute function public.prevent_row_mutation();

create or replace function public.prevent_reversal_of_reversal()
returns trigger
language plpgsql
as $$
declare
    target_type text;
begin
    if new.reverses_entry_id is not null then
        select entry_type into target_type
        from public.journal_entries
        where id = new.reverses_entry_id;

        if target_type is null then
            raise exception 'Reversed entry % not found', new.reverses_entry_id;
        end if;
        if target_type = 'reversal' then
            raise exception 'A reversal entry cannot itself be reversed';
        end if;
    end if;
    return new;
end;
$$;

create trigger trg_no_reversal_of_reversal
before insert on public.journal_entries
for each row execute function public.prevent_reversal_of_reversal();

create or replace function public.enforce_journal_entry_balance()
returns trigger
language plpgsql
as $$
declare
    line_count int;
    total_debit numeric(15, 2);
    total_credit numeric(15, 2);
begin
    select count(*), coalesce(sum(debit), 0), coalesce(sum(credit), 0)
    into line_count, total_debit, total_credit
    from public.journal_entry_lines
    where journal_entry_id = new.journal_entry_id;

    if line_count < 2 then
        raise exception 'Journal entry % must have at least 2 lines (found %)', new.journal_entry_id, line_count;
    end if;

    if total_debit <= 0 or total_debit <> total_credit then
        raise exception 'Journal entry % is unbalanced (debit=%, credit=%)', new.journal_entry_id, total_debit, total_credit;
    end if;

    return null;
end;
$$;

create constraint trigger trg_journal_entry_lines_balanced
after insert on public.journal_entry_lines
deferrable initially deferred
for each row execute function public.enforce_journal_entry_balance();

create or replace function public.guard_entry_submission_mutation()
returns trigger
language plpgsql
as $$
begin
    if tg_op = 'DELETE' then
        raise exception 'entry_submissions cannot be deleted';
    end if;

    if old.status <> 'pending' then
        raise exception 'entry_submissions % has already been decided (%)', old.id, old.status;
    end if;

    if new.payload is distinct from old.payload
       or new.submitted_by is distinct from old.submitted_by
       or new.client_recorded_at is distinct from old.client_recorded_at
       or new.project_id is distinct from old.project_id
       or new.idempotency_key is distinct from old.idempotency_key then
        raise exception 'Immutable submission fields cannot be altered';
    end if;

    if new.status not in ('approved', 'declined') then
        raise exception 'Invalid submission status transition to %', new.status;
    end if;

    if new.status = 'declined' and coalesce(trim(new.decision_reason), '') = '' then
        raise exception 'Declining a submission requires a decision_reason';
    end if;

    return new;
end;
$$;

create trigger trg_entry_submissions_guard
before update or delete on public.entry_submissions
for each row execute function public.guard_entry_submission_mutation();

-- ============================================================================
-- 6. SEED PHASE 1 PERMISSIONS DICTIONARY (15 permissions)
-- ============================================================================

insert into public.permissions (key, description, module) values
    ('project:update', 'Edit project name, description, cover photo, color scheme, target capital/date', 'project'),
    ('project:archive', 'Archive/close project', 'project'),
    ('member:invite', 'Generate invite links and send in-app invites', 'member'),
    ('member:approve', 'Approve or reject join requests', 'member'),
    ('member:remove', 'Remove a partner from the project', 'member'),
    ('role:manage', 'Create/edit custom roles and assign roles', 'role'),
    ('entry:create:personal', 'Log out-of-pocket expenses and income held by self', 'ledger'),
    ('entry:create:vault', 'Log expenses and income directly against Project Cash Vault', 'ledger'),
    ('entry:reverse:own', 'Void/reverse/edit entries created by self', 'ledger'),
    ('entry:reverse:any', 'Void/reverse/edit any partner entry', 'ledger'),
    ('chat:send', 'Send messages and attach receipts in project chat', 'chat'),
    ('audit:view', 'View immutable project audit log', 'audit'),
    ('entry:approve_held', 'Approve or decline offline entries held for review', 'ledger'),
    ('capital_call:manage', 'Create and close collection rounds', 'ledger'),
    ('entry:distribute', 'Pay out profit distributions from the vault', 'ledger')
on conflict (key) do nothing;

-- ============================================================================
-- 7. AUTH.USERS -> PUBLIC.USERS SYNC TRIGGER
-- ============================================================================

create or replace function public.handle_auth_user_upsert()
returns trigger
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    resolved_name text;
    resolved_avatar text;
    provider_name text;
    provider_sub text;
begin
    resolved_name := coalesce(
        nullif(trim(new.raw_user_meta_data ->> 'full_name'), ''),
        nullif(trim(new.raw_user_meta_data ->> 'name'), ''),
        split_part(coalesce(new.email, 'Partner'), '@', 1)
    );
    resolved_avatar := coalesce(
        new.raw_user_meta_data ->> 'avatar_url',
        new.raw_user_meta_data ->> 'picture'
    );

    insert into public.users (id, email, full_name, avatar_url)
    values (new.id, new.email, resolved_name, resolved_avatar)
    on conflict (id) do update
        set email = coalesce(excluded.email, public.users.email),
            avatar_url = coalesce(public.users.avatar_url, excluded.avatar_url),
            updated_at = now()
        where public.users.deleted_at is null;

    provider_name := coalesce(new.raw_app_meta_data ->> 'provider', 'email');
    provider_sub := coalesce(
        new.raw_user_meta_data ->> 'provider_id',
        new.raw_user_meta_data ->> 'sub',
        new.id::text
    );

    insert into public.user_auth_providers (user_id, provider, provider_user_id)
    values (new.id, provider_name, provider_sub)
    on conflict (provider, provider_user_id) do nothing;

    return new;
end;
$$;

drop trigger if exists on_auth_user_created_or_updated on auth.users;
create trigger on_auth_user_created_or_updated
after insert or update on auth.users
for each row execute function public.handle_auth_user_upsert();

-- ============================================================================
-- 8. ROW-LEVEL SECURITY & REALTIME PUBLICATION
-- ============================================================================

alter table public.users enable row level security;
alter table public.user_auth_providers enable row level security;
alter table public.user_devices enable row level security;
alter table public.refresh_tokens enable row level security;
alter table public.projects enable row level security;
alter table public.permissions enable row level security;
alter table public.project_roles enable row level security;
alter table public.project_role_permissions enable row level security;
alter table public.project_members enable row level security;
alter table public.accounts enable row level security;
alter table public.capital_calls enable row level security;
alter table public.entry_submissions enable row level security;
alter table public.journal_entries enable row level security;
alter table public.journal_entry_lines enable row level security;
alter table public.project_messages enable row level security;
alter table public.audit_logs enable row level security;

-- Self profile read
create policy "users_select_self_or_comember" on public.users
for select to authenticated
using (
    id = auth.uid()
    or exists (
        select 1
        from public.project_members pm_self
        join public.project_members pm_other on pm_other.project_id = pm_self.project_id
        where pm_self.user_id = auth.uid()
          and pm_self.status = 'active'
          and pm_other.user_id = public.users.id
    )
);

-- Active members can subscribe to realtime chat messages for their projects
create policy "project_messages_select_active_member" on public.project_messages
for select to authenticated
using (
    exists (
        select 1 from public.project_members pm
        where pm.project_id = public.project_messages.project_id
          and pm.user_id = auth.uid()
          and pm.status = 'active'
    )
);

-- Permissions dictionary is readable by authenticated users
create policy "permissions_select_authenticated" on public.permissions
for select to authenticated
using (true);

-- Realtime publication for live chat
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

-- Storage bucket policies for coshare-media
insert into storage.buckets (id, name, public)
values ('coshare-media', 'coshare-media', false)
on conflict (id) do nothing;

create policy "coshare_media_upload_active_member" on storage.objects
for insert to authenticated
with check (
    bucket_id = 'coshare-media'
    and exists (
        select 1 from public.project_members pm
        where pm.project_id::text = (storage.foldername(name))[1]
          and pm.user_id = auth.uid()
          and pm.status = 'active'
    )
);

create policy "coshare_media_read_active_member" on storage.objects
for select to authenticated
using (
    bucket_id = 'coshare-media'
    and exists (
        select 1 from public.project_members pm
        where pm.project_id::text = (storage.foldername(name))[1]
          and pm.user_id = auth.uid()
          and pm.status = 'active'
    )
);
