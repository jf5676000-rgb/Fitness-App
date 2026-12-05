# PulseFit

Application Android de suivi d'activité : pas, distance, calories, fréquence cardiaque,
sommeil avec phases, et enregistrement GPS de séances (course, vélo, randonnée, marche).

Interface sombre, typographie nette, un seul accent orange, aucune décoration inutile.
Français par défaut, anglais complet, hors-ligne d'abord.

| | |
|---|---|
| Plateforme | Android 8.0+ (minSdk 26), cible 35 |
| Stack | Kotlin 2.0, Jetpack Compose, Material 3, Hilt, Room, DataStore, WorkManager, MapLibre |
| Architecture | MVVM + Clean, 15 modules Gradle, catalogue de versions |
| Santé | Health Connect (lecture pas / calories / pouls / sommeil / séances, écriture des séances) |
| Backend | Supabase (auth + Postgres avec RLS), synchronisation « dernière écriture gagne » |
| Qualité | ktlint, detekt, JUnit, MockK, Turbine, tests Compose UI, Baseline Profile, R8 |

## Démarrer

```bash
./gradlew :app:assembleDebug          # APK de debug
./gradlew test                        # tests JVM
./gradlew ktlintCheck detekt          # analyse statique
python3 scripts/check-resources.py    # cohérence ressources / traductions / littéraux
node web/scripts/build.mjs            # site vitrine (web/)
node design/preview/shots.mjs         # rendu des 12 écrans en PNG
```

Variables d'environnement pour la synchronisation (facultatives : l'application
fonctionne entièrement hors-ligne sans elles) :

```
SUPABASE_URL=https://<projet>.supabase.co
SUPABASE_ANON_KEY=<clé anonyme>
```

Signature de release : `PULSEFIT_KEYSTORE_PATH`, `PULSEFIT_KEYSTORE_PASSWORD`,
`PULSEFIT_KEY_ALIAS`, `PULSEFIT_KEY_PASSWORD`. Sans ces variables, `bundleRelease`
produit un bundle non signé — pratique pour la CI.

## Modules

```
:app                     activité unique, navigation, service de suivi, DI applicative
:core:designsystem       tokens, thème Compose, composants, icônes, graphiques Canvas
:core:common             Result, qualificateurs de dispatchers
:core:database           Room : 9 entités, 10 DAO, schémas exportés
:core:datastore          préférences locales (onboarding, curseur de sync, snapshot)
:core:health             Health Connect : lecture agrégée, écriture des séances
:core:network            client Supabase minimal (Auth, PostgREST, Storage)
:domain                  modèles, analytique, formatage, cas d'usage, machine de suivi
:data                    dépôts, mappers, moteur de synchronisation, workers
:feature:home            Activité
:feature:stats           Résumé, Détails, Pouls, Sommeil, Objectifs, Succès
:feature:sessions        Séances, détail, itinéraire, course en cours
:feature:profile         Réglages, Notifications, Compte
:feature:onboarding      Onboarding 3 étapes
```

## Documentation

- `docs/architecture.md` — vue d'ensemble, flux de données, décisions.
- `docs/adr/` — décisions d'architecture numérotées.
- `docs/design-system.md` — tokens, composants, règles d'accessibilité.
- `docs/test-matrix.md` — matrice de tests manuels écran × appareil × état.
- `docs/release-checklist.md` — checklist de mise en production.
- `design/preview/` — les 12 écrans rendus, états secondaires, passe 360 × 800.
- `web/` — site vitrine, politique de confidentialité, suppression de compte.

## Licence

Code privé. Les polices (Space Grotesk, Inter) sont sous SIL Open Font License.
Les fonds de carte proviennent d'OpenFreeMap / OpenStreetMap (ODbL).
