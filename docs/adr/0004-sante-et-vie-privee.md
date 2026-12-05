# ADR-004 — Données de santé hors des journaux

**Statut** : accepté

## Contexte

Les données de santé sont des données sensibles. Une fuite par un journal de crash est un
risque réel, et le brief l'interdit explicitement.

## Décision

- Aucun appel `Log.*` ne reçoit de valeur de santé. Les erreurs réseau ne contiennent ni URL
  complète ni corps de réponse (`SupabaseException.message` est générique).
- La notification du service de suivi affiche « Séance en cours » et le temps écoulé, jamais
  le pouls ni la distance.
- Les captures d'écran système sont désactivées sur l'écran de suivi (`FLAG_SECURE`).
- Les jetons sont dans `EncryptedSharedPreferences` avec une clé du Keystore.

## Conséquences

- Le diagnostic d'un problème réseau passe par le code d'état, pas par le corps de la réponse.
- Un test de ressources (`scripts/check-resources.py`) échoue si un littéral de santé
  apparaît dans un message destiné à un journal.

## Vérification

`docs/test-matrix.md` contient les explorations « planter l'application pendant une séance »
et « refuser tous les accès » ; la relecture du code de `WorkoutTrackingService` et de
`SupabaseClient` confirme l'absence de journalisation de données.
