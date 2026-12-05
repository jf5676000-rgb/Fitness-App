-- ============================================================================
-- PulseFit — schéma initial (0001_init.sql)
-- Appliqué par: supabase db reset / supabase migration up
-- Convention: tout est préfixé par owner_id = auth.uid(), RLS activée partout,
-- aucune policy permissive pour le rôle anon en dehors de l'authentification.
-- ============================================================================

create extension if not exists "pgcrypto";
create extension if not exists "citext";

-- ---------------------------------------------------------------- profiles
create table public.profiles (
    id           uuid primary key references auth.users(id) on delete cascade,
    display_name text not null check (char_length(display_name) between 1 and 60),
    email        citext,
    avatar_path  text,
    premium      boolean not null default false,
    birth_year   integer check (birth_year between 1900 and extract(year from now())::int),
    created_at   timestamptz not null default now(),
    updated_at   timestamptz not null default now(),
    deleted      boolean not null default false
);

-- ---------------------------------------------------------------- workouts
create table public.workouts (
    id                    uuid primary key,
    owner_id              uuid not null default auth.uid() references auth.users(id) on delete cascade,
    type                  text not null check (type in ('run','ride','hike','walk','other')),
    name                  text,
    start_time            timestamptz not null,
    end_time              timestamptz,
    duration_seconds      integer not null default 0 check (duration_seconds >= 0),
    moving_seconds        integer not null default 0 check (moving_seconds >= 0),
    distance_meters       double precision not null default 0 check (distance_meters >= 0),
    calories              integer not null default 0 check (calories >= 0),
    avg_heart_rate        integer,
    max_heart_rate        integer,
    avg_pace_sec_per_km   integer,
    elevation_gain_meters double precision,
    created_at            timestamptz not null default now(),
    updated_at            timestamptz not null default now(),
    deleted               boolean not null default false
);

create index workouts_owner_start_idx on public.workouts (owner_id, start_time desc);
create index workouts_owner_updated_idx on public.workouts (owner_id, updated_at);

-- ---------------------------------------------------------- workout_points
create table public.workout_points (
    workout_id     uuid not null references public.workouts(id) on delete cascade,
    owner_id       uuid not null default auth.uid() references auth.users(id) on delete cascade,
    sequence       integer not null check (sequence >= 0),
    recorded_at    timestamptz not null,
    latitude       double precision not null check (latitude between -90 and 90),
    longitude      double precision not null check (longitude between -180 and 180),
    altitude_meters double precision,
    speed_mps      real,
    heart_rate     integer check (heart_rate is null or (heart_rate > 0 and heart_rate < 250)),
    primary key (workout_id, sequence)
);

create index workout_points_owner_idx on public.workout_points (owner_id);

-- ---------------------------------------------------------- daily_metrics
create table public.daily_metrics (
    owner_id             uuid not null default auth.uid() references auth.users(id) on delete cascade,
    date                 date not null,
    steps                integer not null default 0 check (steps >= 0),
    distance_meters      double precision not null default 0 check (distance_meters >= 0),
    active_calories      integer not null default 0 check (active_calories >= 0),
    active_minutes       integer not null default 0 check (active_minutes between 0 and 1440),
    resting_heart_rate   integer,
    avg_heart_rate       integer,
    updated_at           timestamptz not null default now(),
    deleted              boolean not null default false,
    primary key (owner_id, date)
);

-- ---------------------------------------------------------- sleep_sessions
create table public.sleep_sessions (
    id            uuid primary key,
    owner_id      uuid not null default auth.uid() references auth.users(id) on delete cascade,
    start_time    timestamptz not null,
    end_time      timestamptz not null,
    awake_minutes integer not null default 0 check (awake_minutes >= 0),
    rem_minutes   integer not null default 0 check (rem_minutes >= 0),
    light_minutes integer not null default 0 check (light_minutes >= 0),
    deep_minutes  integer not null default 0 check (deep_minutes >= 0),
    awakenings    integer not null default 0 check (awakenings >= 0),
    updated_at    timestamptz not null default now(),
    deleted       boolean not null default false,
    constraint sleep_end_after_start check (end_time > start_time)
);

create index sleep_owner_start_idx on public.sleep_sessions (owner_id, start_time desc);

-- -------------------------------------------------------------------- goals
create table public.goals (
    owner_id             uuid primary key default auth.uid() references auth.users(id) on delete cascade,
    weekly_active_minutes integer not null default 150 check (weekly_active_minutes between 0 and 10080),
    daily_steps          integer not null default 10000 check (daily_steps between 0 and 200000),
    daily_calories       integer not null default 600 check (daily_calories between 0 and 20000),
    updated_at           timestamptz not null default now()
);

-- ------------------------------------------------------------- achievements
create table public.achievements (
    owner_id      uuid not null default auth.uid() references auth.users(id) on delete cascade,
    key           text not null check (key in ('FirstWorkout','TenThousandSteps','FirstFiveK','TenKRun','Cyclist50k','Explorer5Routes','Streak7')),
    unlocked_at   timestamptz,
    last_progress double precision not null default 0,
    updated_at    timestamptz not null default now(),
    primary key (owner_id, key)
);

-- ------------------------------------------------------------ user_settings
create table public.user_settings (
    owner_id                  uuid primary key default auth.uid() references auth.users(id) on delete cascade,
    units                     text not null default 'metric' check (units in ('metric','imperial')),
    language                  text not null default 'fr' check (language in ('fr','en')),
    max_heart_rate            integer check (max_heart_rate between 100 and 230),
    silence_start_hour        smallint not null default 22 check (silence_start_hour between 0 and 23),
    silence_end_hour          smallint not null default 7 check (silence_end_hour between 0 and 23),
    notify_activity_reminders boolean not null default true,
    notify_goals              boolean not null default true,
    notify_heart_rate_alerts  boolean not null default true,
    notify_sleep_reports      boolean not null default true,
    heart_rate_alert_threshold integer not null default 165,
    updated_at                timestamptz not null default now()
);

-- ------------------------------------------------------- trigger updated_at
create or replace function public.touch_updated_at()
returns trigger language plpgsql as $$
begin
    new.updated_at := now();
    return new;
end;
$$;

create trigger workouts_touch before update on public.workouts
    for each row execute function public.touch_updated_at();
create trigger sleep_touch before update on public.sleep_sessions
    for each row execute function public.touch_updated_at();
create trigger goals_touch before update on public.goals
    for each row execute function public.touch_updated_at();
create trigger achievements_touch before update on public.achievements
    for each row execute function public.touch_updated_at();
create trigger settings_touch before update on public.user_settings
    for each row execute function public.touch_updated_at();

-- --------------------------------------------------------------- profile sync
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    insert into public.profiles (id, display_name, email)
    values (
        new.id,
        coalesce(new.raw_user_meta_data ->> 'display_name', split_part(new.email, '@', 1)),
        new.email
    )
    on conflict (id) do nothing;

    insert into public.goals (owner_id) values (new.id) on conflict do nothing;
    insert into public.user_settings (owner_id) values (new.id) on conflict do nothing;
    return new;
end;
$$;

create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_user();

-- ============================== RLS =========================================
alter table public.profiles enable row level security;
alter table public.workouts enable row level security;
alter table public.workout_points enable row level security;
alter table public.daily_metrics enable row level security;
alter table public.sleep_sessions enable row level security;
alter table public.goals enable row level security;
alter table public.achievements enable row level security;
alter table public.user_settings enable row level security;

-- profiles: un utilisateur ne voit et ne modifie que sa ligne
create policy profiles_select_own on public.profiles
    for select using (auth.uid() = id);
create policy profiles_update_own on public.profiles
    for update using (auth.uid() = id) with check (auth.uid() = id);
create policy profiles_insert_own on public.profiles
    for insert with check (auth.uid() = id);

-- workouts
create policy workouts_select_own on public.workouts
    for select using (auth.uid() = owner_id);
create policy workouts_insert_own on public.workouts
    for insert with check (auth.uid() = owner_id);
create policy workouts_update_own on public.workouts
    for update using (auth.uid() = owner_id) with check (auth.uid() = owner_id);
create policy workouts_delete_own on public.workouts
    for delete using (auth.uid() = owner_id);

-- workout_points (hérite via workout_id + owner_id)
create policy workout_points_select_own on public.workout_points
    for select using (auth.uid() = owner_id);
create policy workout_points_insert_own on public.workout_points
    for insert with check (
        auth.uid() = owner_id
        and exists (select 1 from public.workouts w where w.id = workout_id and w.owner_id = auth.uid())
    );
create policy workout_points_update_own on public.workout_points
    for update using (auth.uid() = owner_id) with check (auth.uid() = owner_id);
create policy workout_points_delete_own on public.workout_points
    for delete using (auth.uid() = owner_id);

-- daily_metrics
create policy daily_metrics_select_own on public.daily_metrics
    for select using (auth.uid() = owner_id);
create policy daily_metrics_insert_own on public.daily_metrics
    for insert with check (auth.uid() = owner_id);
create policy daily_metrics_update_own on public.daily_metrics
    for update using (auth.uid() = owner_id) with check (auth.uid() = owner_id);
create policy daily_metrics_delete_own on public.daily_metrics
    for delete using (auth.uid() = owner_id);

-- sleep_sessions
create policy sleep_select_own on public.sleep_sessions
    for select using (auth.uid() = owner_id);
create policy sleep_insert_own on public.sleep_sessions
    for insert with check (auth.uid() = owner_id);
create policy sleep_update_own on public.sleep_sessions
    for update using (auth.uid() = owner_id) with check (auth.uid() = owner_id);
create policy sleep_delete_own on public.sleep_sessions
    for delete using (auth.uid() = owner_id);

-- goals
create policy goals_select_own on public.goals
    for select using (auth.uid() = owner_id);
create policy goals_insert_own on public.goals
    for insert with check (auth.uid() = owner_id);
create policy goals_update_own on public.goals
    for update using (auth.uid() = owner_id) with check (auth.uid() = owner_id);

-- achievements
create policy achievements_select_own on public.achievements
    for select using (auth.uid() = owner_id);
create policy achievements_insert_own on public.achievements
    for insert with check (auth.uid() = owner_id);
create policy achievements_update_own on public.achievements
    for update using (auth.uid() = owner_id) with check (auth.uid() = owner_id);

-- user_settings
create policy settings_select_own on public.user_settings
    for select using (auth.uid() = owner_id);
create policy settings_insert_own on public.user_settings
    for insert with check (auth.uid() = owner_id);
create policy settings_update_own on public.user_settings
    for update using (auth.uid() = owner_id) with check (auth.uid() = owner_id);

-- =================== suppression de compte (Play Store) =====================
create or replace function public.delete_account()
returns void
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    uid uuid := auth.uid();
begin
    if uid is null then
        raise exception 'not authenticated';
    end if;
    -- Les FK on delete cascade suppriment workouts, points, métriques, sommeil,
    -- objectifs, succès, réglages et le profil.
    delete from auth.users where id = uid;
end;
$$;

revoke all on function public.delete_account() from public;
grant execute on function public.delete_account() to authenticated;

-- =============================== Storage ====================================
insert into storage.buckets (id, name, public)
values ('avatars', 'avatars', false)
on conflict (id) do nothing;

create policy avatars_select_own on storage.objects
    for select using (bucket_id = 'avatars' and auth.uid()::text = (storage.foldername(name))[1]);
create policy avatars_insert_own on storage.objects
    for insert with check (bucket_id = 'avatars' and auth.uid()::text = (storage.foldername(name))[1]);
create policy avatars_update_own on storage.objects
    for update using (bucket_id = 'avatars' and auth.uid()::text = (storage.foldername(name))[1]);
create policy avatars_delete_own on storage.objects
    for delete using (bucket_id = 'avatars' and auth.uid()::text = (storage.foldername(name))[1]);
