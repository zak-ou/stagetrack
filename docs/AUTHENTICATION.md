# Authentification et profil

## Parcours

Créer un compte sur /register puis se connecter sur /login. Le tableau de bord mène aux réglages du profil et de la sécurité. La déconnexion ferme la session courante. Le changement de mot de passe ferme toutes les sessions et renvoie vers la connexion.

## Contrat HTTP

Les chemins ci-dessous sont relatifs à /api/v1. Envoyer les corps en JSON. Toutes les requêtes POST du module auth exigent l’en-tête `X-StageTrack: 1`. Les trois routes users exigent `Authorization: Bearer <JWT>`.

| Méthode et chemin | Entrée | Résultat |
|---|---|---|
| POST /auth/register | firstName, lastName, email, password | 201, profil USER |
| POST /auth/login | email, password | 200, accessToken et cookie refresh |
| POST /auth/refresh | cookie refresh | 200, nouvelle paire |
| POST /auth/logout | cookie refresh | 204, suppression du cookie |
| GET /users/me | aucune | 200, profil courant |
| PATCH /users/me | firstName, lastName, email au choix | 200, profil mis à jour |
| PATCH /users/me/password | currentPassword, newPassword | 204, révocation globale |

Le profil contient id, firstName, lastName, email et role. Le serveur déduit l’identité du sujet JWT. Le client ne peut attribuer ni rôle ni identifiant. Les noms acceptent 80 caractères et les e-mails 254. La base impose une adresse unique en minuscules. Les mots de passe exigent au moins 12 caractères et au plus 72 octets UTF-8. Le hachage utilise BCrypt avec un coût de 12.

Les erreurs de saisie produisent 400, les identifiants ou sessions invalides 401, les accès interdits 403, les doublons 409 et la limitation de débit 429.

## Sessions et sécurité

- JWT HS256 de 10 minutes en mémoire JavaScript. La clé JWT_SECRET doit contenir au moins 32 octets aléatoires encodés en Base64. Ne jamais la fournir à Next.js.
- Le cookie refresh contient 32 octets aléatoires encodés en Base64URL. Il expire après sept jours, avec une nouvelle échéance à chaque rotation. Portée /api/v1/auth, sans domaine explicite, HttpOnly, SameSite Strict et Secure sauf en dev local.
- Seule l’empreinte SHA-256 est stockée dans PostgreSQL. Le renouvellement révoque le jeton présenté et crée son successeur dans une transaction. Une seconde utilisation échoue. Chaque requête privée vérifie aussi la session, le rôle et le compte actif en base. Cette lecture rend la révocation immédiate.
- Le client restaure la session au chargement et renouvelle sur 401 avec une seule nouvelle tentative. Il coordonne les opérations entre onglets via Web Locks lorsque disponible. Aucun jeton persistant n’est écrit par JavaScript.
- La protection CSRF repose sur le cookie Strict, un en-tête non standard obligatoire pour les POST auth et une politique CORS limitée à APP_ORIGIN. Les autres écritures exigent un Bearer explicite. Le filtre CSRF de session Spring est désactivé. Ne jamais autoriser arbitrairement les origines avec cookies.
- La limite par instance est de dix tentatives par e-mail et soixante par adresse IP sur cinq minutes. Un succès réinitialise le compteur de l’adresse e-mail. Le cache borné est en mémoire. Avec plusieurs instances, prévoir une limitation partagée et configurer le proxy de confiance.
- En production, activer prod, utiliser HTTPS et conserver les deux origines sur le même site. Définir APP_ORIGIN côté Spring et NEXT_PUBLIC_API_URL à la compilation Next.js. API_URL désigne le backend accessible depuis le serveur Next.js pour la santé. Prévoir une purge des anciennes sessions selon la durée de conservation retenue.

## Vérification

Exécuter `mvn verify` depuis backend. H2 en mode PostgreSQL est réservé aux tests. Pour répéter les tests sur une base PostgreSQL isolée et vide, définir SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME et SPRING_DATASOURCE_PASSWORD dans le terminal de test. Les migrations et les écritures sont réelles. Ne jamais cibler une base de production.

Les commandes du README couvrent le contrôle de disponibilité et Playwright. Les comptes d’essai utilisent des adresses aléatoires sous example.org.
