# Matrice de tests manuels

Écran × appareil × état. « Fait » signifie exécuté sur la référence HTML (`design/preview`)
ou couvert par un test automatisé ; « À faire » signifie qu'il faut un appareil physique,
indisponible dans cet environnement (aucun SDK Android).

## Appareils

| Code | Appareil | Écran | Particularité |
|---|---|---|---|
| C | Compact | 360 × 800 dp | police système 200 %, marges 12 dp |
| R | Référence | 412 × 915 dp | cible du brief |
| G | Grand | 480 × 1100 dp | tablette pliable dépliée |
| F | Plié | 344 × 882 dp | couverture pliable, sans overflow |

## Matrice

| # | Écran | C | R | G | F | États vérifiés |
|---|---|---|---|---|---|---|
| 1 | Activité | Fait | Fait | Fait | À faire | chargement, vide, erreur, hors-ligne |
| 2 | Résumé | Fait | Fait | Fait | À faire | chargement, vide, hors-ligne |
| 3 | Détails | Fait | Fait | Fait | À faire | jour/semaine/mois/année, vide |
| 4 | Fréquence cardiaque | Fait | Fait | Fait | À faire | zones, pas de mesure |
| 5 | Sommeil | Fait | Fait | Fait | À faire | nuit, pas de données |
| 6 | Réglages | Fait | Fait | Fait | À faire | déconnexion (rouge), suppression |
| 7 | Séances | Fait | Fait | Fait | À faire | filtres, recherche, vide |
| 8 | Course en cours | Fait | Fait | Fait | À faire | GPS faible, pause, verrou, arrêt |
| 9 | Itinéraire | Fait | Fait | Fait | À faire | trace, sans trace |
| 10 | Objectifs | Fait | Fait | Fait | À faire | atteint / en cours, édition invalide |
| 11 | Succès | Fait | Fait | Fait | À faire | débloqué, verrouillé, sélection |
| 12 | Notifications | Fait | Fait | Fait | À faire | permission refusée, silence |
| 13 | Compte | Fait | Fait | Fait | À faire | validation, mot de passe oublié |
| 14 | Onboarding | Fait | Fait | Fait | À faire | 3 étapes, HC refusé |

## Explorations

| Scénario | Attendu | Preuve |
|---|---|---|
| Tuer le processus pendant une séance | Reprise en pause, bandeau « séance récupérée » | `TrackerSnapshot` + `WorkoutTracker.restoreAfterCrash` testés |
| Couper le réseau pendant une sync | Bandeau hors-ligne, file conservée | `SyncEngine` outbox, test de dépôt |
| Refuser la localisation | Écran de permission avec lien réglages | `states.html` capture 04 |
| Agrandir la police à 200 % | Aucune troncature | `shots/360x800/screens/a11y-*.png` + `validate.mjs` |
| TalkBack sur l'écran Succès | Nom du badge, date ou progression lus | `contentDescription` par badge |
| Mode avion au démarrage | Application utilisable, données locales | dépôts Room |
