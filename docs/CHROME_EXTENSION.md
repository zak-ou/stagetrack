# StageTrack pour Chrome

## Installation locale

1. Reprendre le démarrage du [README](../README.md) avec PostgreSQL, Mailpit, Spring sur http://localhost:8080 et le site sur http://localhost:3000. Conserver les volumes de phase 6. Flyway applique V14 et V15 après V13.
2. Avec Node 24, depuis la racine, lancer les commandes ci-dessous.
3. Dans Chrome, ouvrir `chrome://extensions`, activer **Mode développeur**, cliquer sur **Charger l’extension non empaquetée**, sélectionner **extension/dist** puis épingler StageTrack. Pour une archive, extraire le ZIP puis sélectionner le dossier contenant manifest.json.
4. Cliquer sur l’icône, puis **Se connecter**. Dans l’onglet StageTrack, se connecter si nécessaire, vérifier le compte et autoriser. Revenir sur une page d’offre et ouvrir de nouveau la popup. Après reconstruction, utiliser le bouton de rechargement de Chrome.
5. Contrôler les champs, le lien et les dates. Utiliser **Vérifier les doublons** ou enregistrer. L’action avec candidature prépare un brouillon ou ouvre la candidature active déjà associée. Aucun message ni dossier n’est envoyé au recruteur.

```sh
cd extension
npm ci
npm test
npm run build
```

## Confidentialité

| Autorisation | Utilisation |
| --- | --- |
| activeTab | Accès temporaire à l’onglet choisi lors du clic sur l’icône |
| scripting | Exécution ponctuelle dans le monde isolé de la page principale |
| storage | Stockage temporaire des jetons et de la demande d’autorisation dans chrome.storage.session, réservé aux contextes de confiance |
| http://localhost/* | Appels de développement vers l’API. Les motifs Chrome ne distinguent pas les ports. Le worker fixe le port 8080 et vérifie l’origine web exacte et l’onglet de consentement. |

Aucun accès aux cookies tiers ou à l’historique, aucune lecture périodique ni extraction en masse. Les données restent dans la popup jusqu’à une vérification ou un enregistrement. Ces actions transmettent au backend le poste, l’entreprise, l’adresse de l’offre, la source, la localisation, le contrat, le mode de travail, la description, les compétences, les dates et les options choisies. Des paramètres de suivi courants et les fragments sont retirés. Vérifier les autres paramètres avant transmission, surtout sur les liens privés. N’ouvrir l’extension que sur une offre dont la consultation et la sauvegarde sont autorisées.

## Autorisation et sessions

Toutes les routes ci-dessous commencent par /api/v1/extension. Le worker ouvre un onglet associé à une demande de cinq minutes. Seule la page /settings/extensions?connect=1 de cet onglet peut demander le challenge PKCE S256 et le state. Après confirmation, POST /authorize sous session web renvoie un code valable 90 secondes, lié au state, au challenge et à la session web. Le worker échange ce code une seule fois via POST /auth/token. Le vérificateur reste dans le worker et son stockage temporaire. Aucun mot de passe ni jeton ne transite vers le script de contenu.

Le JWT CAPTURE dure cinq minutes. POST /auth/refresh remplace le jeton de renouvellement valable sept jours et invalide l’ancien accès. La session Chrome ne survit pas à la fermeture du navigateur. Déconnecter avant fermeture pour révoquer immédiatement via POST /auth/logout. Sinon, utiliser **Extensions** dans le compte web. GET /sessions et DELETE /sessions/{id} permettent au propriétaire de consulter et révoquer les sessions. Le serveur contrôle les révocations à chaque requête. Une session révoquée peut encore apparaître connectée dans la popup jusqu’à la prochaine opération réseau.

Pour un déploiement HTTPS, adapter WEB et API dans src/services/api.ts, host_permissions et externally_connectable dans public/manifest.json, APP_ORIGIN et EXTENSION_ORIGIN côté Spring. Remplacer aussi l’identifiant dans la page web si la clé publique du manifeste change. Aucun secret privé ne doit être embarqué. Cette version est destinée au développement local.

## Capture et doublons

POST /capture/check-duplicate et POST /capture reçoivent un JSON avec requestId (UUID), company, title, sourceUrl, source et les champs facultatifs de l’offre. createApplication active la préparation d’un brouillon. Le contrôle demandé dans la popup ne persiste aucune donnée.

- EXACT indique la même URL normalisée ou le même identifiant externe de la plateforme. Les clés LinkedIn (chemin /jobs/view ou currentJobId) et Indeed (jk ou vjk) prennent en compte la plateforme.
- POSSIBLE indique une correspondance de la source, du nom de l’entreprise et du poste. L’utilisateur peut choisir une offre distincte avec distinct=true. Un titre seul ne suffit jamais.
- Une mise à jour nécessite confirmation et updateId. Le serveur revérifie la correspondance et l’entreprise. Les champs absents ne remplacent pas les informations existantes.
- SAVED renvoie offerId, companyId et éventuellement applicationId. Un verrou par compte sérialise les captures. Une même requête répétée renvoie les identifiants déjà enregistrés. Une modification du contenu requiert un nouvel UUID. La transaction comprend l’entreprise, l’offre, le brouillon et le reçu d’idempotence.

## Limites

L’extraction privilégie le premier JobPosting JSON-LD reconnu, puis complète les champs manquants via les sélecteurs LinkedIn, Indeed et génériques. Sur les listes de résultats, elle peut retenir la mauvaise annonce. Préférer la page dédiée. Les sélecteurs changent selon les langues et les versions du site. Les types non reconnus restent vides dans le formulaire et les valeurs métier par défaut s’appliquent à l’enregistrement. Les contenus longs sont bornés aux tailles acceptées par StageTrack.

La popup lit le DOM principal à l’ouverture. Aucun suivi des modifications tardives ou des iframes. Rouvrir la popup après chargement ou utiliser la saisie manuelle. Les pages internes, les restrictions Chrome, les CAPTCHA et les accès protégés ne sont pas contournés. Aucune garantie d’exhaustivité sur les sites externes. Le rapprochement parcourt uniquement les métadonnées des offres du compte, ce qui pourra nécessiter une indexation supplémentaire pour les gros volumes.

## Vérification dans Chrome for Testing

Démarrer les deux serveurs sur localhost avec une base de développement. Le script utilise le Playwright du frontend et crée un compte temporaire. Il charge dist dans un profil de test, ouvre le document de popup et utilise une fixture servie localement.

```sh
cd frontend
npm ci
npx playwright install chromium --no-shell
cd ../extension
npm ci
npm run build
node tests/browser.mjs
```

Pour une vérification complémentaire dans la barre d’outils, ouvrir une offre autorisée, cliquer sur l’icône, relire les champs et contrôler la fiche depuis le lien de confirmation. Vérifier ensuite qu’une seconde capture propose la mise à jour et que la révocation web bloque l’enregistrement suivant.
