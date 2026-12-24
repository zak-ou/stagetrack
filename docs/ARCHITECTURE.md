# Architecture

Le navigateur demande la page à Next.js (App Router, TypeScript, Tailwind CSS). À chaque requête, le composant serveur appelle Spring Boot via src/services/http.ts. API_URL reste côté serveur. Le délai maximal est de trois secondes. En cas d’échec, l’accueil reste accessible et propose une actualisation.

## Monolithe modulaire

Un seul processus Java 21 contient les fonctionnalités. Créer chaque futur module sous io.stagetrack dans un paquet portant le nom de la fonctionnalité. Garder ses détails internes dans ce paquet et limiter common aux éléments partagés. Le conseil MVC common.error utilise ProblemDetail pour les erreurs HTTP standard. Actuator expose uniquement health, qui inclut la vérification JDBC.

## Données

PostgreSQL 17 persiste dans le volume pgdata. Flyway utilise public pour son historique. V1 crée le schéma stagetrack. Qualifier les futures tables avec ce schéma et ajouter des migrations numérotées dans backend/src/main/resources/db/migration sans modifier les versions appliquées.

## Interface

Dans frontend/src, app contient les routes, features regroupera le code par fonctionnalité, components les éléments réutilisables, services les appels réseau, hooks les hooks partagés et types les contrats communs.

## Authentification

La page d’accueil conserve son appel de santé serveur. Les écrans de compte utilisent le client navigateur centralisé dans frontend/src/services/session.ts. Le composant PrivateArea vérifie le profil avant de rendre les écrans privés. Aucun profil ne figure dans le HTML statique. Les données privées sont protégées indépendamment par Spring Security.

Le module auth gère les identifiants, le filtrage, les JWT et la rotation. Le module user gère les utilisateurs et les mises à jour du profil. Les dépôts utilisent JdbcClient avec des requêtes paramétrées. Les migrations V2 et V3 créent les tables users et refresh_tokens dans stagetrack. Le verrou utilisateur sérialise le renouvellement avec les changements de mot de passe.

Voir le [contrat des API](AUTHENTICATION.md).
