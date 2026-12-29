-- AarogyaSathi Backend Expansion: Caregiver Alerts & Non-PHI Triage Safety Telemetry
-- Hardened with owner-only per-command RLS policies, indexes, and explicit role grants.

create table if not exists public.caregiver_alerts (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
    caregiver_phone text not null,
    patient_name text not null default 'Patient',
    missed_count integer not null default 0,
    compliance_percent integer not null default 0,
    message text not null,
    delivery_channel text not null default 'SMS_INTENT',
    status text not null default 'RECORDED',
    created_at timestamptz not null default now()
);
create index if not exists idx_caregiver_alerts_user_id on public.caregiver_alerts (user_id);
create index if not exists idx_caregiver_alerts_created_at on public.caregiver_alerts (created_at desc);

create table if not exists public.triage_events (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
    triage_level text not null check (triage_level in ('CRITICAL_CALL_108', 'URGENT_ER_NOW', 'SEE_DOCTOR_24H', 'SELF_CARE_FIRST_AID')),
    language_code text not null default 'en',
    red_flag_count integer not null default 0,
    created_at timestamptz not null default now()
);
create index if not exists idx_triage_events_user_id on public.triage_events (user_id);
create index if not exists idx_triage_events_level on public.triage_events (triage_level);

grant select, insert, update, delete on table public.caregiver_alerts to authenticated;
grant select, insert, delete on table public.triage_events to authenticated;

alter table public.caregiver_alerts enable row level security;
alter table public.triage_events enable row level security;

create policy "caregiver_alerts_select_own" on public.caregiver_alerts
    for select to authenticated
    using ((select auth.uid()) = user_id);
create policy "caregiver_alerts_insert_own" on public.caregiver_alerts
    for insert to authenticated
    with check ((select auth.uid()) = user_id);
create policy "caregiver_alerts_update_own" on public.caregiver_alerts
    for update to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);
create policy "caregiver_alerts_delete_own" on public.caregiver_alerts
    for delete to authenticated
    using ((select auth.uid()) = user_id);

create policy "triage_events_select_own" on public.triage_events
    for select to authenticated
    using ((select auth.uid()) = user_id);
create policy "triage_events_insert_own" on public.triage_events
    for insert to authenticated
    with check ((select auth.uid()) = user_id);
create policy "triage_events_delete_own" on public.triage_events
    for delete to authenticated
    using ((select auth.uid()) = user_id);
