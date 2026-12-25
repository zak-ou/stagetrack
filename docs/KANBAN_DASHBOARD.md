# Kanban et statistiques

## Suivre une candidature

Ouvrir /board. Les huit colonnes reprennent les statuts de la [phase 3](CORE_DOMAIN.md). Les cartes affichent le poste, l’entreprise, son logo ou son initiale, le contrat, la date d’envoi, la priorité et le statut. « Spontanée » identifie une candidature sans offre liée.

Glisser la carte par sa poignée vers une colonne ou ouvrir **Actions** au clavier pour choisir une transition. Les flèches et le défilement horizontal permettent de parcourir les colonnes sur petit écran. Ouvrir la fiche pour consulter l’historique ou rectifier une erreur avec un motif. Les statuts finaux ne permettent plus de transition normale.

Le client lit GET /api/v1/applications?view=board par pages de 100. Cette projection exclut les archives et les notes. Les filtres combinent sous-chaîne du titre sans distinction de casse, entreprise, contrat, priorité et intervalle inclusif de dates d’envoi. Une borne exclut les dossiers sans date. Chaque colonne compte les cartes visibles.

Le déplacement applique immédiatement le statut demandé et interdit une seconde mutation pendant la requête. PATCH /api/v1/applications/{id}/status reste responsable des règles, du verrou et de l’écriture transactionnelle de l’historique. En cas d’échec, la liste précédente est rétablie. Si la connexion se coupe après la validation serveur, utiliser **Recharger** pour retrouver la version persistée.

## Périodes et population

Les sept routes GET sous /api/v1/dashboard acceptent le même paramètre period. Utiliser all (défaut), 7, 30, 90 ou custom. Les périodes glissantes incluent le jour courant et les N−1 jours précédents en UTC. Les bornes personnalisées from et to sont des dates ISO inclusives. Le serveur utilise un intervalle semi-ouvert jusqu’au début du lendemain de to. Une période incorrecte produit HTTP 400.

Exemple : `GET /api/v1/dashboard/summary?period=custom&from=2026-01-01&to=2026-01-31`.

Chaque utilisateur voit uniquement ses données. Les indicateurs et graphiques suivent les candidatures non archivées créées durant la période. Ils décrivent leur progression à ce jour, y compris après la fin de la période. L’activité récente filtre directement la date des événements et inclut les fiches archivées. La date d’envoi du filtre Kanban est indépendante de la date de création utilisée ici.

## Indicateurs de summary

Chaque nombre de statut désigne le nombre de candidatures dont le statut actuel possède cette valeur.

| Indicateur | Calcul |
|---|---|
| total | Tous les dossiers de la population |
| active | DRAFT + APPLIED + IN_REVIEW + INTERVIEW + OFFER_RECEIVED |
| sent | APPLIED, dossiers envoyés sans examen enregistré |
| pending | APPLIED + IN_REVIEW |
| interviews | INTERVIEW |
| offers | OFFER_RECEIVED |
| accepted | ACCEPTED |
| rejected | REJECTED |
| responseRate | 100 × R / (R + APPLIED), avec R = IN_REVIEW + INTERVIEW + OFFER_RECEIVED + ACCEPTED + REJECTED |
| acceptanceRate | 100 × ACCEPTED / (ACCEPTED + REJECTED) |

Les taux sont arrondis au dixième et valent zéro lorsque leur dénominateur est nul. Un examen enregistré constitue une première réponse dans cette définition. Les retraits et brouillons ne figurent dans aucun taux. Plusieurs indicateurs se recouvrent et ne doivent pas être additionnés.

## Graphiques et activité

| Route | Données |
|---|---|
| status-distribution | Effectif par statut actuel, y compris les retraits |
| application-trends | Créations par semaine civile, lundi UTC. Le client complète les semaines vides entre la première et la dernière semaine observées |
| employment-types | Effectif par type de contrat de l’offre liée, ou SPONTANEOUS |
| top-companies | Cinq entreprises ayant le plus de candidatures hors brouillons et retraits sans date d’envoi. Regroupement par identifiant, tri décroissant puis nom et identifiant |
| conversion-funnel | Nombre de dossiers distincts ayant atteint chacune des étapes APPLIED, IN_REVIEW, INTERVIEW, OFFER_RECEIVED, ACCEPTED |
| recent-activity | Douze derniers ajouts de candidatures, entreprises et offres ou changements de statut, du plus récent au plus ancien |

L’entonnoir lit les événements dans l’ordre de leur séquence. Lorsqu’un événement est immédiatement suivi d’une correction, la correction remplace cet événement pour le calcul. L’historique complet reste consultable. Une étape traversée plusieurs fois compte une seule fois. Une candidature transférée directement de l’envoi à l’entretien ne compte pas pour l’examen. Les barres peuvent donc augmenter entre deux niveaux. Le premier événement d’une candidature figure dans l’entonnoir mais ne duplique pas son ajout dans l’activité récente.
