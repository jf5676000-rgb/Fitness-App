# ADR-003 — Synchronisation « dernière écriture gagne » avec tombstones

**Statut** : accepté

## Contexte

Deux appareils peuvent modifier la même séance. Le brief demande explicitement une
résolution « dernière écriture gagne » et une file d'attente reprenable.

## Décision

- Chaque ligne porte `updated_at` (UTC), `server_updated_at`, `deleted`, `pending_sync`.
- La poussée est une outbox : les lignes en attente partent par lots de 200.
- Le tirage demande les lignes dont `updated_at > lastSyncAt` et garde le curseur en DataStore.
- Une suppression est un tombstone : elle gagne toujours contre une édition concurrente.

## Conséquences

- Une coupure réseau ou un arrêt du processus ne perd rien : le curseur ne bouge qu'après
  l'écriture réussie.
- Pas de fusion de champs : une ligne est prise en entier. C'est acceptable ici parce que
  chaque ligne est écrite par un seul écran à la fois.
- Les conflits comptés sont exposés dans `SyncStatus` pour le diagnostic.
