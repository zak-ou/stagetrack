# feat(auth): authentification JWT et profil personnel

Branche source `feature/phase-02-authentication` vers `develop`. La base locale attendue est la fin de la phase 01 (`a78fda4`). Vérifier cette base sur GitHub avant publication.

## Changements

- Ajout des utilisateurs et des sessions via Flyway V2 et V3.
- Inscription USER, connexion avec BCrypt, contrôle des rôles, renouvellement à usage unique et déconnexion.
- Consultation et modification du compte courant. Un changement de mot de passe révoque toutes les sessions.
- Pages de connexion et d’inscription, tableau de bord minimal, réglages et tests navigateur.

## Vérifications effectuées

- Maven verify et neuf tests sur H2, rejoués sur une base PostgreSQL 17 distincte.
- TypeScript et build Next.js de production.
- Deux scénarios Playwright avec Chromium. Vérification de la redirection des trois pages privées puis du parcours complet, avec rechargement et rotation du cookie.
- Configuration Compose, disponibilité HTTP et historique des migrations vérifiés avec PostgreSQL sous Docker et les applications hors conteneurs.

## Déploiement et revue

Créer JWT_SECRET avant démarrage. Vérifier les origines publiques, HTTPS et le profil prod. Les migrations sont additives. Sauvegarder la base avant déploiement et conserver les tables en cas de retour à la version applicative précédente. Le limiteur fonctionne par instance. Le build des trois images ensemble reste à confirmer.

La gestion des candidatures est hors périmètre.
