# StageTrack

Phase 01 du suivi de candidatures. Configuration locale sans authentification, à ne pas exposer sur Internet.

## Installation

Installer Git, Docker avec Compose v2, OpenSSL et curl. Depuis la racine du dépôt, sur une copie neuve, générer une seule fois la configuration avec un shell Unix.

```sh
git switch feature/phase-01-project-bootstrap
umask 077
sed "s/^POSTGRES_PASSWORD=.*/POSTGRES_PASSWORD=$(openssl rand -hex 24)/" .env.example > .env
docker compose up -d --build
docker compose logs -f backend
```

Libérer au préalable les ports 3000, 8080 et 5432. Après le démarrage de Spring, quitter les logs avec Ctrl+C. Ouvrir http://localhost:3000 et vérifier la mention « API connectée ». Actualiser si nécessaire.

```sh
curl http://localhost:8080/actuator/health
sh scripts/smoke.sh
docker compose down
```

Le script vérifie l’état UP, le rendu serveur et la migration V1. L’arrêt conserve le volume. PostgreSQL initialise ses identifiants à la création du volume. Conserver le même .env et ne jamais le versionner.

## Développement avec PostgreSQL seul sous Docker

Installer un JDK 21, Maven 3.9 et Node.js 22 ou 24 avec npm. Après génération du .env et arrêt de la pile complète, utiliser deux terminaux depuis la racine.

```sh
docker compose up -d --wait db
set -a
. ./.env
set +a
cd backend
mvn verify
mvn spring-boot:run
```

```sh
cd frontend
npm ci
npm test
npm run build
npm run dev
```

Maven teste le contrat HTTP sans base. npm test vérifie les types. Exécuter aussi sh scripts/smoke.sh depuis la racine avec les trois services actifs.

Le profil dev active les traces Flyway. Le profil test cible une base distincte stagetrack_test à créer pour les tests avec base. Le profil prod masque les messages d’erreur. Choisir via SPRING_PROFILES_ACTIVE. DB_HOST vaut localhost par défaut et API_URL vaut http://localhost:8080. Compose définit leurs valeurs internes.

## Contribution

Créer les branches feature depuis develop, intégrer par revue dans develop et réserver main aux versions stables. Utiliser Conventional Commits.

[Vision](docs/PROJECT_VISION.md) · [Architecture](docs/ARCHITECTURE.md) · [Feuille de route](docs/ROADMAP.md)
