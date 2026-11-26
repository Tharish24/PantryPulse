-- PantryPulse: single-member households for the MVP.
-- Email/password authentication is provided by Supabase Auth, never this table.
create table public.users (
  id uuid primary key references auth.users(id) on delete cascade,
  household_id uuid not null unique,
  display_name text not null default '',
  created_at timestamptz not null default now(),
  check (household_id = id)
);
create function public.handle_new_user() returns trigger
language plpgsql security definer set search_path = '' as $$
begin
  insert into public.users(id, household_id, display_name)
  values(new.id,new.id,left(coalesce(new.raw_user_meta_data->>'display_name',''),80));
  return new;
end;
$$;
create trigger pantry_user_created after insert on auth.users
for each row execute function public.handle_new_user();
insert into public.users(id,household_id,display_name)
select id,id,left(coalesce(raw_user_meta_data->>'display_name',''),80) from auth.users
on conflict do nothing;

create table public.fridge_items (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.users(id) on delete cascade,
  household_id uuid not null,
  name text not null check(length(name) between 1 and 80),
  quantity text not null default '1 portion',
  confidence_score numeric not null check(confidence_score between 0 and 1),
  bounding_box jsonb,
  estimated_expiry_date timestamptz not null,
  freshness_status text not null default 'estimated',
  freshness_cues text,
  estimated_value numeric not null default 0 check(estimated_value >= 0),
  created_at timestamptz not null default now(),
  check(household_id = user_id)
);
create index fridge_expiry on public.fridge_items(user_id,estimated_expiry_date);
create table public.scan_logs (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.users(id) on delete cascade,
  household_id uuid not null,
  mode text not null check(mode in ('scan','meal')),
  model text, prompt_tokens integer, completion_tokens integer,
  status text not null default 'reserved',
  created_at timestamptz not null default now(),
  check(household_id = user_id)
);
create index scan_daily on public.scan_logs(user_id,created_at);
create table public.meal_triggers (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.users(id) on delete cascade,
  household_id uuid not null,
  trigger_date date not null default current_date,
  recipe jsonb not null,
  notification_payload jsonb,
  cooked_at timestamptz,
  created_at timestamptz not null default now(),
  unique(user_id, trigger_date),
  check(household_id = user_id)
);
alter table public.users enable row level security;
alter table public.fridge_items enable row level security;
alter table public.scan_logs enable row level security;
alter table public.meal_triggers enable row level security;
create policy "Own profile read" on public.users for select to authenticated using(id=auth.uid());
create policy "Own profile update" on public.users for update to authenticated
using(id=auth.uid()) with check(id=auth.uid() and household_id=auth.uid());
create policy "Own inventory" on public.fridge_items for all to authenticated
using(user_id=auth.uid()) with check(user_id=auth.uid() and household_id=auth.uid());
create policy "Own scan history" on public.scan_logs for select to authenticated using(user_id=auth.uid());
create policy "Own meal history" on public.meal_triggers for select to authenticated using(user_id=auth.uid());
revoke all on public.users, public.fridge_items, public.scan_logs, public.meal_triggers from anon;
grant select,update on public.users to authenticated;
grant select,insert,update,delete on public.fridge_items to authenticated;
grant select on public.scan_logs,public.meal_triggers to authenticated;

-- Reserve requests atomically. Failed upstream attempts count against this limit.
create function public.reserve_ai_request(p_user uuid,p_mode text) returns uuid
language plpgsql security definer set search_path = '' as $$
declare request_id uuid;
begin
  perform pg_advisory_xact_lock(hashtextextended(p_user::text,0));
  if (select count(*) from public.scan_logs
      where user_id=p_user and created_at>=date_trunc('day',now())) >= 20 then
    raise exception 'daily_limit';
  end if;
  insert into public.scan_logs(user_id,household_id,mode)
  values(p_user,p_user,p_mode) returning id into request_id;
  return request_id;
end;
$$;
revoke all on function public.reserve_ai_request(uuid,text) from public,anon,authenticated;
grant execute on function public.reserve_ai_request(uuid,text) to service_role;
