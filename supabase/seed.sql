-- Données de développement uniquement (jamais exécutées en production).
-- Un utilisateur de démo avec 14 jours de métriques cohérentes, 3 séances,
-- 1 nuit de sommeil et des objectifs, pour que l'app ait l'air vivante dès
-- l'installation. Aucune valeur n'est en dur dans le code de l'application.
insert into auth.users (id, email, encrypted_password, email_confirmed_at, raw_user_meta_data)
values (
    '99999999-9999-4999-8999-999999999999',
    'demo@pulsefit.app',
    crypt('pulsefit-demo', gen_salt('bf')),
    now(),
    '{"display_name":"Camille Roux"}'::jsonb
) on conflict (id) do nothing;

update public.profiles set premium = true where id = '99999999-9999-4999-8999-999999999999';

insert into public.daily_metrics (owner_id, date, steps, distance_meters, active_calories, active_minutes, resting_heart_rate, avg_heart_rate)
select '99999999-9999-4999-8999-999999999999',
       current_date - g,
       6000 + (g * 977) % 7000,
       4200 + (g * 613) % 5200,
       320 + (g * 37) % 380,
       24 + (g * 7) % 46,
       52 + (g % 6),
       88 + (g % 12)
from generate_series(0, 13) g
on conflict (owner_id, date) do nothing;
