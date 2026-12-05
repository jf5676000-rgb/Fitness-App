# Limites connues

1. **Aucune compilation dans cet environnement.** Le bac à sable n'a ni JDK ni SDK Android ;
   `./gradlew` ne peut pas aboutir ici. Le code est livré avec une CI GitHub Actions qui
   compile, teste, analyse et produit l'APK, mais le premier passage de cette CI reste à
   faire côté utilisateur.
2. **Rendu visuel validé sur la référence HTML, pas sur émulateur.** `design/preview` rend
   les 12 écrans avec les mêmes tokens et les mêmes contraintes de mise en page ; c'est la
   preuve visuelle disponible, et un script automatique vérifie contraste, cibles tactiles et
   troncature. Des différences de rendu Compose restent possibles.
3. **MapLibre non exécuté.** L'intégration compile par construction mais la carte n'a pas été
   affichée. Le style sombre OpenFreeMap et les couches GeoJSON sont configurés.
4. **Health Connect simulé dans les tests.** Les tests de dépôt injectent des données ; aucun
   test d'instrumentation Health Connect n'a tourné.
5. **Synchronisation Supabase non testée contre un projet réel.** Le schéma, les politiques
   RLS et le test d'isolation sont écrits et versionnés ; l'exécution demande
   `supabase db start`, que la CI prévoit.
6. **Connexion Google non branchée.** Le client auth accepte un jeton d'identité, mais la
   configuration OAuth (empreinte SHA-1, client ID) dépend du compte de publication.
