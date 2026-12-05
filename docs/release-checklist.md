# Checklist de release

## Avant de compiler

- [ ] `python3 scripts/check-resources.py` : aucune chaîne manquante, aucune traduction orpheline.
- [ ] `python3 scripts/check-resources.py` : aucun littéral français dans le code.
- [ ] `./gradlew ktlintCheck detekt` vert.
- [ ] `./gradlew test` vert (domaine, data, réseau, design system, features).
- [ ] `SUPABASE_URL` et `SUPABASE_ANON_KEY` renseignés pour le build de release.
- [ ] `PULSEFIT_KEYSTORE_*` disponibles, sinon le bundle sort non signé.

## Build

- [ ] `./gradlew :app:bundleRelease` produit un AAB avec R8 et ressources réduites.
- [ ] `./gradlew :app:assembleRelease` produit un APK pour la vérification locale.
- [ ] `aapt dump badging` confirme `minSdk 26`, `targetSdk 35`, permissions attendues.
- [ ] Baseline Profile généré et vérifié (`:baselineprofile`).

## Vérifications sur appareil

- [ ] Onboarding : 3 étapes, aucune permission demandée à froid.
- [ ] Health Connect : connexion, refus, révocation depuis les réglages système.
- [ ] Séance : départ, pause, reprise, verrou, arrêt avec confirmation.
- [ ] Coupure du processus pendant une séance : reprise en pause.
- [ ] Écran allumé pendant la séance, notification sans valeur de santé.
- [ ] Itinéraire : trace orange, départ blanc cerclé, arrivée orange, zoom ajusté.
- [ ] Synchronisation : hors-ligne puis retour réseau, aucune perte.
- [ ] Suppression de compte : appel serveur puis purge locale.

## Accessibilité

- [ ] TalkBack parcourt chaque écran dans l'ordre logique.
- [ ] Police système à 200 % : aucun texte tronqué sur les 12 écrans.
- [ ] Chaque cible tactile ≥ 48 × 48 dp.
- [ ] Contraste AA sur tous les textes (test `TokensTest`).
- [ ] Réduire les animations : anneaux et compteurs instantanés.

## Store

- [ ] Fiche Play Store (titre, description courte et longue, captures 412 × 915).
- [ ] Politique de confidentialité en ligne et liée depuis l'application.
- [ ] Page de suppression de compte accessible publiquement.
- [ ] Data safety : déclaration des données de santé et de localisation.
- [ ] Aucune donnée de santé dans les rapports de plantage.

## Après la publication

- [ ] Vérifier l'installation depuis la piste interne.
- [ ] Surveiller le temps de démarrage à froid (< 2 s sur milieu de gamme).
- [ ] Vérifier la file de synchronisation sur 24 h.
