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

## Domaine de suivi

Les modules company, contact, joboffer et application regroupent chacun le contrôleur, le service, le dépôt JdbcClient, le modèle de lecture et le DTO de saisie. Le mapper commun Inputs applique les PATCH partiels sur les seuls champs modifiables puis exécute Bean Validation. Les identifiants et horodatages système restent hors des DTO. Les lectures utilisent la projection de JdbcClient vers les records Java.

Les migrations V4 à V8 ajoutent cinq tables. Les clés composites garantissent la cohérence du propriétaire et de l’entreprise. Les index couvrent la propriété, les associations, les filtres de liste et la lecture chronologique. La recherche textuelle utilise une sous-chaîne littérale au sein des données du compte. Une recherche sur un grand volume pourra nécessiter un index trigramme PostgreSQL après mesure.

Chaque liste exécute une requête de comptage et une requête paginée. Les noms des entreprises, des offres et des recruteurs sont chargés par jointure. Le service StatusHistory verrouille la ligne avant de contrôler la transition et d’écrire son historique. L’ordre des événements utilise une séquence SQL, même si les horodatages sont identiques.

Les neuf routes privées de gestion utilisent les composants de frontend/src/features/tracking. Les listes utilisent des pages de taille bornée. Les sélecteurs de relations chargent les options par lots de 100. Le client de session réutilise la même logique de renouvellement pour les appels de profil et de suivi.

Voir [les règles et les routes](CORE_DOMAIN.md).

## Kanban et statistiques

Le Kanban utilise dnd-kit et la projection BoardCard de la liste des candidatures. Une jointure récupère le logo et le contrat. La vue omet les descriptions, les notes, les détails du recruteur et les archives. Le navigateur récupère les cartes par pages et filtre ensuite localement. Le serveur conserve la décision finale sur chaque transition.

Le module dashboard utilise JdbcClient pour les comptages, la sélection des événements récents, les regroupements par semaine et la déduplication des étapes historiques. La migration V9 ajoute quatre index. Recharts affiche uniquement les séries renvoyées par les API du compte courant.

Voir [les définitions des indicateurs](KANBAN_DASHBOARD.md).

## Organisation personnelle

Le module calendar possède les événements et projette les échéances des offres à partir de leurs dates réelles. Le module reminder planifie le traitement par lots et réserve les rappels en base. Le module notification gère les préférences du compte, le centre de lecture et les implémentations de NotificationSender. Le traitement s’exécute dans le monolithe. Spring Mail cible Mailpit dans la configuration de développement.

FullCalendar affiche les instants dans le fuseau du navigateur. Le client charge les pages de l’intervalle visible, avec les offres en requête séparée. La cloche et le centre de notifications interrogent l’API toutes les 45 secondes lorsque l’onglet est visible. Le dashboard utilise les listes filtrées, indépendamment de sa période statistique.

Voir [les garanties transactionnelles et les procédures d’essai](CALENDAR_NOTIFICATIONS.md).

## Documents
Le module [document](DOCUMENTS.md) conserve les métadonnées et les liens historiques dans PostgreSQL.
Le service réserve les numéros de version sous verrou de ligne. Les clés étrangères composites vérifient le propriétaire commun.
FileStorageService sépare le stockage privé des contrôleurs et du modèle JDBC. Les transferts passent par le backend authentifié.

## Extension Chrome

L’extension MV3 effectue une lecture locale de l’onglet actif lors de l’ouverture de la popup. Le script de contenu utilise les stratégies JSON-LD, LinkedIn, Indeed et générique. Seul le service worker dialogue avec Spring. Le rôle CAPTURE limite le JWT aux deux opérations de capture. Le module extension réutilise Sessions et les services métier du monolithe. Voir [le flux d’autorisation et les permissions](CHROME_EXTENSION.md).

## Assistant IA

Le module [ai](AI.md) ne dispose d’aucun outil d’écriture métier. Advisor sélectionne le contexte du compte, Inference réserve une unité de quota et AIProvider effectue l’appel HTTP hors transaction. ResultValidator contrôle la réponse et calcule les scores. Les réponses validées sont conservées dans les tables privées V16. La bibliothèque reçoit les lettres via le formulaire multipart existant après validation explicite.
