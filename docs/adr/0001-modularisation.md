# ADR-001 — Découper en 15 modules Gradle

**Statut** : accepté

## Contexte

Un seul module aurait compilé plus vite à écrire, mais le brief demande une architecture
Clean multi-module, et le projet doit rester lisible pour une reprise.

## Décision

Trois familles de modules : `core:*` (plateforme), `domain` + `data` (métier), `feature:*`
(écrans). Les dépendances ne remontent jamais : une feature dépend de `domain` et
`core:designsystem`, jamais d'une autre feature. `app` est le seul module qui assemble tout
et le seul qui contient du code Android « activité ».

## Conséquences

- Les frontières sont vérifiables par le compilateur, pas par convention.
- Le temps de compilation incrémentale est meilleur (une feature recompile seule).
- Le catalogue `gradle/libs.versions.toml` centralise 60 dépendances, aucune version en dur.
- Coût : chaque nouveau module ajoute un fichier de build ; ce coût est accepté.
