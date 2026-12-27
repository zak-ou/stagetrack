# StageTrack

Phase 08 · [Assistant IA](docs/AI.md). [Extension Chrome](docs/CHROME_EXTENSION.md). [Documents et versions](docs/DOCUMENTS.md). [Calendrier, relances et notifications](docs/CALENDAR_NOTIFICATIONS.md). [Kanban et dashboard](docs/KANBAN_DASHBOARD.md). [Entreprises, offres et candidatures](docs/CORE_DOMAIN.md). Voir le [guide de sécurité et des API](docs/AUTHENTICATION.md).

Depuis la phase 04, conserver .env et le volume PostgreSQL. Sauvegarder la base avant la mise à jour. Spring applique V10 à V16 au démarrage. Après connexion, ouvrir le [dashboard](http://localhost:3000/dashboard) et le [Kanban](http://localhost:3000/board). Pour créer des données, commencer sur [Entreprises](http://localhost:3000/companies), puis ouvrir [Offres](http://localhost:3000/offers) ou [Candidatures](http://localhost:3000/applications).

Sur une installation de phase 01, conserver les identifiants de la base. Ajouter uniquement la clé manquante au fichier local avant de redémarrer.

```sh
grep -q '^JWT_SECRET=.' .env || printf '\nJWT_SECRET=%s\n' "$(openssl rand -base64 32)" >> .env
```

## Installation

Installer Git, Docker avec Compose v2, OpenSSL et curl. Depuis la racine du dépôt, sur une copie neuve, générer une seule fois la configuration avec un shell Unix.

```sh
umask 077
sed -e "s/^POSTGRES_PASSWORD=.*/POSTGRES_PASSWORD=$(openssl rand -hex 24)/" \
    -e "s|^JWT_SECRET=.*|JWT_SECRET=$(openssl rand -base64 32)|" .env.example > .env
docker compose up -d --build
docker compose logs -f backend
```

Libérer au préalable les ports 3000, 8080, 5432, 1025 et 8025. Après le démarrage de Spring, quitter les logs avec Ctrl+C. Ouvrir http://localhost:3000 et vérifier la mention « API connectée ». Actualiser si nécessaire.

```sh
curl http://localhost:8080/actuator/health
sh scripts/smoke.sh
docker compose down
```

Le script vérifie l’état UP, le rendu serveur et les migrations V1 à V16. L’arrêt conserve les volumes PostgreSQL et documents. PostgreSQL initialise ses identifiants à la création du volume. Conserver le même .env et ne jamais le versionner.

## Développement avec PostgreSQL et Mailpit sous Docker

Installer un JDK 21, Maven 3.9 et Node.js 22 ou 24 avec npm. Après génération du .env et arrêt de la pile complète, utiliser deux terminaux depuis la racine.

```sh
docker compose up -d --wait db mailpit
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

Maven teste les contrats HTTP sur H2 en mode PostgreSQL. npm test vérifie les types. Exécuter aussi sh scripts/smoke.sh depuis la racine avec les trois services actifs.

Le profil dev active les traces Flyway. En dehors de Maven, le profil test cible une base distincte stagetrack_test à créer au préalable. Le profil prod masque les messages d’erreur. Choisir via SPRING_PROFILES_ACTIVE. DB_HOST vaut localhost par défaut et API_URL vaut http://localhost:8080. Compose définit leurs valeurs internes.

Utiliser localhost pour les deux services. Ouvrir http://localhost:3000/register puis suivre le lien de connexion. Les tests navigateur créent des comptes de test. Utiliser une base de développement.

```sh
cd frontend
npx playwright install chromium
npm run e2e
```

Avec Chromium déjà installé, utiliser par exemple `CHROMIUM_PATH=/usr/bin/chromium npm run e2e`.

## Calendrier et rappels

Depuis une candidature, planifier un entretien ou une relance. Consulter le [calendrier](http://localhost:3000/calendar), les [rappels](http://localhost:3000/reminders) et les [notifications](http://localhost:3000/notifications). Le canal e-mail est désactivé par défaut. Pour l’essayer avec Mailpit, suivre le [guide](docs/CALENDAR_NOTIFICATIONS.md). La boîte de test est consultable sur http://localhost:8025.

## Contribution

Créer les branches feature depuis develop, intégrer par revue dans develop et réserver main aux versions stables. Utiliser Conventional Commits.

[Vision](docs/PROJECT_VISION.md) · [Architecture](docs/ARCHITECTURE.md) · [Feuille de route](docs/ROADMAP.md)
