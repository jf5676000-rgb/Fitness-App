-- ============================================================================
-- Test RLS : prouve qu'un utilisateur A ne peut pas lire ni modifier les
-- données d'un utilisateur B. Exécuté par `supabase test db` et par la CI.
-- ============================================================================
begin;

-- Deux utilisateurs de test (le trigger handle_new_user crée profil/goals/settings)
insert into auth.users (id, email, encrypted_password, email_confirmed_at, raw_user_meta_data)
values
    ('11111111-1111-4111-8111-111111111111', 'alice@pulsefit.test', crypt('password-alice', gen_salt('bf')), now(), '{"display_name":"Alice Martin"}'::jsonb),
    ('22222222-2222-4222-8222-222222222222', 'bob@pulsefit.test', crypt('password-bob', gen_salt('bf')), now(), '{"display_name":"Bob Durand"}'::jsonb);

-- Données appartenant à Alice, écrites avec son identité
set local role authenticated;
set local request.jwt.claims = '{"sub":"11111111-1111-4111-8111-111111111111","role":"authenticated"}';

insert into public.workouts (id, owner_id, type, start_time, end_time, duration_seconds, distance_meters, calories)
values ('aaaaaaaa-1111-4111-8111-aaaaaaaaaaaa', '11111111-1111-4111-8111-111111111111', 'run', now() - interval '1 hour', now(), 3600, 8200, 612);

insert into public.daily_metrics (owner_id, date, steps, distance_meters, active_calories, active_minutes)
values ('11111111-1111-4111-8111-111111111111', current_date, 11324, 8200, 612, 48);

insert into public.workout_points (workout_id, owner_id, sequence, recorded_at, latitude, longitude)
values ('aaaaaaaa-1111-4111-8111-aaaaaaaaaaaa', '11111111-1111-4111-8111-111111111111', 0, now(), 48.8566, 2.3522);

-- Alice voit bien ses données
do $$
declare
    visible int;
begin
    select count(*) into visible from public.workouts;
    if visible <> 1 then
        raise exception 'Alice devrait voir 1 séance, vu %', visible;
    end if;
end $$;

-- Bascule sur l'identité de Bob : il ne doit rien voir
set local request.jwt.claims = '{"sub":"22222222-2222-4222-8222-222222222222","role":"authenticated"}';

do $$
declare
    workouts int;
    metrics int;
    points int;
    profiles int;
begin
    select count(*) into workouts from public.workouts;
    select count(*) into metrics from public.daily_metrics;
    select count(*) into points from public.workout_points;
    select count(*) into profiles from public.profiles;

    if workouts <> 0 then raise exception 'FUITE RLS: Bob voit % séances', workouts; end if;
    if metrics <> 0 then raise exception 'FUITE RLS: Bob voit % lignes de métriques', metrics; end if;
    if points <> 0 then raise exception 'FUITE RLS: Bob voit % points GPS', points; end if;
    if profiles <> 1 then raise exception 'FUITE RLS: Bob voit % profils (attendu: le sien)', profiles; end if;
end $$;

-- Bob ne peut pas écrire une séance au nom d'Alice
do $$
begin
    begin
        insert into public.workouts (id, owner_id, type, start_time, duration_seconds)
        values ('bbbbbbbb-2222-4222-8222-bbbbbbbbbbbb', '11111111-1111-4111-8111-111111111111', 'run', now(), 60);
        raise exception 'FUITE RLS: Bob a pu écrire au nom d''Alice';
    exception
        when insufficient_privilege then null; -- attendu: violation de policy
        when others then
            if sqlstate = '42501' then null; else raise; end if;
    end;
end $$;

-- Bob ne peut pas modifier le profil d'Alice
do $$
declare
    touched int;
begin
    update public.profiles set display_name = 'Pirate' where id = '11111111-1111-4111-8111-111111111111';
    get diagnostics touched = row_count;
    if touched <> 0 then raise exception 'FUITE RLS: profil d''Alice modifié par Bob'; end if;
end $$;

-- Retour à Alice : ses données sont intactes
set local request.jwt.claims = '{"sub":"11111111-1111-4111-8111-111111111111","role":"authenticated"}';
do $$
declare
    name text;
begin
    select display_name into name from public.profiles where id = '11111111-1111-4111-8111-111111111111';
    if name <> 'Alice Martin' then
        raise exception 'Profil modifié: %', name;
    end if;
end $$;

rollback;
