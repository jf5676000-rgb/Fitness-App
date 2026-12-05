# PulseFit — rapport de livraison (A à G)

5 décembre 2026 · dépôt `jf5676000-rgb/Fitness-App` · branche `arena/029af028-fitness-app` · commit `3783025`

## A. Périmètre livré

Application Android de suivi d'activité : 14 écrans Compose (dont onboarding en 3 étapes), 15 modules Gradle,
hors-ligne d'abord, Health Connect en lecture agrégée et écriture des séances, synchronisation Supabase
« dernière écriture gagne » avec tombstones, design system sombre à accent orange unique, français par défaut
et anglais complet.

Le dépôt contient : le code Kotlin des 15 modules, les tests unitaires de `domain`, la référence visuelle HTML
des écrans (`design/preview`), le site vitrine (`web/`), la migration Supabase (`supabase/migrations/0001_init.sql`)
et la documentation (`README.md`, `docs/architecture.md`, `docs/design-system.md`, `docs/adr/0001-0004`,
`docs/test-matrix.md`, `docs/release-checklist.md`, `docs/known-limits.md`).

## B. Ce qui a été vérifié, et comment

| Contrôle | Commande | Résultat |
|---|---|---|
| Ressources, parité FR/EN, littéraux, imports | `python3 scripts/check-resources.py` | 0 problème |
| Référence visuelle (12 écrans, états, compact 360 × 800) | `node design/preview/validate.mjs` | 0 problème |
| Site vitrine (3 pages, polices auto-hébergées) | `cd web && npm run build` | construit, `check.mjs` 0 problème |

Ces trois contrôles sont statiques. Ils prouvent la cohérence des ressources, du contraste, des cibles tactiles
et des liens entre fichiers. Ils ne prouvent pas que le code Kotlin compile.

## C. Ce qui n'a pas été vérifié — à lire avant toute démonstration

- **Aucune compilation, aucun test Gradle, aucune exécution sur appareil.** L'environnement n'a ni JDK, ni SDK
  Android, ni Gradle. Le premier `./gradlew assembleDebug` reste à faire et révélera probablement des erreurs de
  signature résiduelles.
- MapLibre n'a jamais affiché une carte ; Health Connect est simulé dans les tests ; Supabase n'a jamais été
  exécuté contre un projet réel.
- La connexion Google n'est pas branchée : le client accepte un jeton d'identité, la configuration OAuth dépend
  du compte de publication.

## D. Documents produits (liens et identifiants)

- **Notion — hub projet** : `42dd50cc-0b4c-81dd-bf66-e23595478dbd`
  <https://app.notion.com/p/PulseFit-hub-projet-42dd50cc0b4c81ddbf66e23595478dbd>
  Périmètre, décisions, qualité, travail restant, livrables, anomalies de plateformes.
- **Google Docs — rapport de livraison** : `1T4rcEBDq2f4MGqBNgEarRcNCwVFd1sEMYvgODP8q3a8`
  8 sections : résumé, livré, vérifications, limites, travail restant, ADR, preuves, livrables et anomalies.
- **Google Sheets — matrice de tests et état** : `1Q_y99VFyzOUU-IuKfse8_1JwsQOgzMF5-IWEN3nifLs`
  4 onglets : Écrans (14 lignes), Modules (14 lignes), Ressources (contrôles), Risques.
  La colonne « Compile » vaut « non vérifié » pour les 14 modules ; la colonne « Plié 344 » vaut « à faire ».
- **Google Slides — revue de livraison** : `1ZX-QM-ofVfzOpMDJMMiRpw0Ldbdmw1HEtJI9mnAz1TA`
  7 diapositives numérotées : titre, livré, vérifié, limites, risques, décisions d'architecture, prochaines étapes.
- **Google Drive — dossier « PulseFit — livrables »** : `1a5Yh3jaVtdYMBYwL-SMTzddGl88dhMkG`
  `documentation.zip`, `écrans (PNG).zip`, `site vitrine (captures).zip`.

## E. Fichiers et calendrier

- **Dropbox** `/PulseFit livrables` : `MANIFESTE.md`, `docs.zip`, `ecrans.zip`, `site.zip`.
  Lien de partage public :
  <https://www.dropbox.com/scl/fo/6h15pp18ef45f02i4wsw3/AEuGsg8NDRaayO2qwNQMQUY?rlkey=1hiidxe7uh9kl1xaqcbofa49y&dl=0>
- **Google Calendar** « PulseFit — jalons », fuseau Europe/Paris (événements sur la journée entière) :
  - 5 décembre 2026 — livraison auditée (commit `3783025`), transparent ;
  - 8 décembre 2026 — P0 : première compilation et tests (CH0-11) ;
  - 11 décembre 2026 — P1 : dettes techniques (CH0-10).
  **Ces trois dates sont dérivées des priorités Linear. Ce ne sont pas des échéances engageantes ; aucun ticket
  Linear ne porte de date d'échéance.**

## F. Suivi d'exécution — Linear

Projet « PulseFit — application fitness Android » (`51479ed9-c649-42a1-8352-3dbc68876c88`).

| Ticket | État | Points |
|---|---|---|
| CH0-5 | Terminé | 5 |
| CH0-6 | Terminé | 8 |
| CH0-7 | Terminé | 8 |
| CH0-8 | Terminé | 13 |
| CH0-9 | Terminé | 8 |
| CH0-10 — dettes techniques | À faire, Urgent | 3 |
| CH0-11 — première compilation et tests | À faire, Élevé | 5 |

Dettes ouvertes (CH0-10) : `SyncEngine` appelle des méthodes DAO `markSynced` inexistantes pour les objectifs et
les succès ; `RunTrackingViewModel` combine six flux avec des casts non vérifiés ; `HeartRateViewModel` fige
l'âge à 32 ans ; `SleepViewModel` ignore la période choisie. S'y ajoutent le Baseline Profile et la mesure du
démarrage à froid.

## G. Blocages de plateformes et prochaines étapes

Trois livrables demandés n'ont pas pu être produits, pour des raisons extérieures au dépôt :

- **Figma** — la connexion ne porte pas de portée fichier (« Invalid scope », équipe `476138910`). Aucun fichier
  créé. La référence visuelle reste `design/tokens.json` et `design/preview/`.
- **Supabase** — le projet `flquhajytvxcfwbsbgzg` est `INACTIVE` et la consultation des migrations expire en
  connexion. `0001_init.sql` n'a donc pas été rejouée contre un projet réel.
- **Vercel** — la création du projet a été refusée : le compte Vercel n'a pas les droits d'écriture sur le dépôt
  GitHub. `web/` est construit et vérifié localement, mais n'est pas déployé.

Ordre de reprise recommandé :

1. Sur une machine avec JDK 17 et le SDK Android 35 : `./gradlew assembleDebug`, corriger les erreurs de
   signature, puis `./gradlew test`. C'est le seul moyen de transformer « non vérifié » en « vérifié ».
2. Fermer CH0-10 (quatre dettes ci-dessus) dès que la compilation passe.
3. Rejouer la migration Supabase sur un projet actif, puis vérifier les politiques RLS avec deux comptes.
4. Déployer `web/` avec un compte Vercel ayant accès au dépôt, et vérifier les deux pages légales.
5. Vérifier l'itinéraire MapLibre sur un appareil physique.
