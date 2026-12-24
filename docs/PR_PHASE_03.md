# feat(domain): suivi des entreprises, des offres et des candidatures

Branche source `feature/phase-03-core-domain` vers `develop`. La base locale est le commit `978f79f` de la phase 02. Avant publication, vérifier que la branche distante contient cette base et examiner toute divergence.

## Changements

- Quatre modules Spring JDBC et cinq migrations Flyway. Contrôles du propriétaire et des liens entre entreprise, offre, recruteur et candidature.
- Recherche, filtres, pagination, tri et archivage. Les contacts liés sont protégés contre la suppression.
- Transitions de statut et corrections motivées avec historique transactionnel.
- Neuf pages privées Next.js, formulaires, fiches, tableaux responsive et chronologie.

## Revue fonctionnelle

1. Créer une entreprise et ajouter un recruteur.
2. Ajouter une offre, créer une candidature depuis sa fiche puis sélectionner le recruteur.
3. Envoyer la candidature, corriger son statut et vérifier la chronologie.
4. Archiver puis restaurer les fiches. Vérifier qu’une candidature spontanée peut être enregistrée depuis un écran mobile.
5. Vérifier avec un autre compte que les fiches et leur historique restent privés.

## Validation technique

Exécuter `mvn verify` dans backend et les mêmes tests sur une base PostgreSQL vide isolée. Dans frontend, exécuter `npm test` et `npm run build`, puis `npm run e2e` avec Chromium et les trois services actifs. Depuis la racine, vérifier `sh scripts/smoke.sh`. Le guide [CORE_DOMAIN](CORE_DOMAIN.md) décrit les contrats et les choix métier.

## Déploiement

Aucun nouveau secret. Sauvegarder PostgreSQL puis démarrer le backend pour appliquer V4 à V8. Les migrations ajoutent des tables. En cas de retour applicatif à la phase 02, préserver ces tables et vérifier la compatibilité de la validation Flyway. Le contrôle local utilise PostgreSQL sous Docker et les applications hors conteneurs.

Les fonctionnalités des phases suivantes restent exclues.
