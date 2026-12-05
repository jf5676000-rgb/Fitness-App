# Architecture

## En une page

PulseFit est une application **hors-ligne d'abord**. Room est la seule source de vérité
pour tout ce qui s'affiche : aucun écran ne calcule une valeur que la base ne contient pas,
et aucun écran n'appelle Health Connect directement. Les écrans observent des `Flow`
exposés par les dépôts, les dépôts lisent Room, et un travail de fond alimente Room depuis
Health Connect.

```
Health Connect ──► SyncHealthWorker ──► Room ◄── Dépôts ◄── ViewModels ◄── Compose
      ▲                                    │
      │ écriture des séances               ▼
   WorkoutRepository                  SyncEngine ──► Supabase (RLS)
```

## Couches

| Couche | Module | Rôle | Interdits |
|---|---|---|---|
| Présentation | `feature:*`, `app` | Compose, view models, navigation | accès réseau, SQL |
| Domaine | `domain` | modèles, analytique, formatage, machine de suivi | Android, Room, Ktor |
| Données | `data` | dépôts, mappers, synchronisation, workers | Compose |
| Plateforme | `core:*` | Room, DataStore, Health Connect, réseau, design system | logique métier |

Règle testée : `scripts/check-resources.py` vérifie que chaque `import io.pulsefit.*`
existe, et les tests de domaine n'ont aucune dépendance Android.

## Flux principaux

**Lire une journée.** `MetricsRepository.observeDay()` combine `daily_metrics` et les
séances du jour. Le view model formate, l'écran affiche. Le même dépôt alimente Activité,
Résumé, Détails et Objectifs : les chiffres ne peuvent pas diverger.

**Enregistrer une séance.** L'écran démarre `WorkoutTrackingService` (service de premier
plan, type `location`). Le service collecte un point toutes les 1 à 2 s, filtre les sauts
de plus de 30 m/s et les points à précision supérieure à 25 m, puis pousse chaque point au
`Recorder` courant via `RecorderHolder`. Le view model persiste un instantané complet dans
DataStore après chaque point accepté (reprise après arrêt du processus), et écrit la séance
dans Room à la fin. `HealthConnectManager` la recopie ensuite dans Health Connect.

**Synchroniser.** Chaque ligne porte `updatedAt`, `serverUpdatedAt`, `deleted`,
`pendingSync`. Le `SyncEngine` pousse les lignes en attente par lots de 200, tire les lignes
distantes modifiées depuis `lastSyncAt`, et applique la règle « dernière écriture gagne »
sur `updated_at` en UTC. Une suppression est un tombstone, donc elle gagne toujours contre
une édition concurrente — c'est la seule résolution sûre entre deux appareils.

## Décisions notables

- **Pas de SDK Supabase complet.** Quatre points d'entrée suffisent (auth, PostgREST,
  Storage, RPC), et un client Ktor de 150 lignes reste testable avec `MockEngine`.
- **Room plutôt que DataStore pour les données de santé.** Requêtes par plage de dates,
  agrégations et index sont nécessaires ; DataStore ne garde que l'état d'appareil.
- **Aucune donnée de santé dans les journaux.** Les messages d'erreur du client réseau ne
  contiennent ni URL complète ni corps de réponse, et le service de suivi n'écrit jamais de
  valeur mesurée dans le texte de sa notification.
- **MapLibre + OpenFreeMap.** Pas de clé API, style sombre fourni, licence ODbL respectée
  avec attribution visible sous la carte.
- **Charts en Canvas.** Trois graphiques (barres, courbe, hypnogramme) écrits à la main :
  pas de dépendance, contrôle total du rendu, et accessibilité `semantics` explicite.

## Ce qui n'est pas fait

Voir `docs/known-limits.md`. En résumé : la carte n'a pas été exécutée sur un appareil dans
cet environnement (aucun SDK Android disponible), le rendu visuel a été validé sur la
référence HTML et non sur des captures d'écran d'émulateur.
