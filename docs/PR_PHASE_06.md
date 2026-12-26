## Phase 6 — Documents professionnels

- Ajout de la migration V13 et du stockage privé local ou S3.
- Import contrôlé, historique immuable, aperçu PDF, téléchargement authentifié, recherche et archivage.
- Association à une version précise depuis une candidature et conservation de l’historique des retraits.

## Vérifications

- Maven verify sur H2 avec stockage local puis PostgreSQL 17 avec Moto S3. Les 33 tests passent dans chaque configuration.
- TypeScript et build de production Next.js réussis. Les 8 scénarios Chromium passent, dont le téléchargement de la version 1 après création de la version 2.
- Contrôles de santé, migrations V1 à V13 et validation du profil Compose s3 réussis.

## Points de contrôle avant déploiement

Le registre a refusé le téléchargement de MinIO. Le protocole S3 a été testé avec Moto. Vérifier MinIO dans un environnement disposant de l’image. Brancher un antivirus avant toute ouverture publique. Sauvegarder la base et les objets ensemble.

Voir [le guide de stockage](docs/DOCUMENTS.md).
