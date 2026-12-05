# ADR-002 — Room comme unique source de vérité

**Statut** : accepté

## Contexte

Le brief impose que calories, pas et distance soient identiques sur tous les écrans, et
qu'aucune valeur ne soit saisie à la main.

## Décision

Health Connect n'est lu que par un worker. Le worker agrège par jour, déduplique les sources
(une montre et un téléphone comptant les mêmes pas ne doivent pas doubler) et écrit une
ligne `daily_metrics` par jour. Tous les écrans lisent Room.

## Conséquences

- Une seule agrégation, donc zéro divergence possible entre écrans.
- L'application fonctionne sans Health Connect : la base garde les dernières valeurs connues.
- Les tests de dépôt peuvent injecter un faux DAO et vérifier le formatage exact.
- Coût : une latence d'un cycle de synchronisation après une promenade.
