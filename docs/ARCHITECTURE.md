# Architecture

Le navigateur demande la page à Next.js (App Router, TypeScript, Tailwind CSS). À chaque requête, le composant serveur appelle Spring Boot via src/services/http.ts. API_URL reste côté serveur. Le délai maximal est de trois secondes. En cas d’échec, l’accueil reste accessible et propose une actualisation.

## Monolithe modulaire

Un seul processus Java 21 contient les fonctionnalités. Créer chaque futur module sous io.stagetrack dans un paquet portant le nom de la fonctionnalité. Garder ses détails internes dans ce paquet et limiter common aux éléments partagés. Le conseil MVC common.error utilise ProblemDetail pour les erreurs HTTP standard. Actuator expose uniquement health, qui inclut la vérification JDBC.

## Données

PostgreSQL 17 persiste dans le volume pgdata. Flyway utilise public pour son historique. V1 crée le schéma stagetrack. Qualifier les futures tables avec ce schéma et ajouter des migrations numérotées dans backend/src/main/resources/db/migration sans modifier les versions appliquées.

## Interface

Dans frontend/src, app contient les routes, features regroupera le code par fonctionnalité, components les éléments réutilisables, services les appels réseau, hooks les hooks partagés et types les contrats communs.
