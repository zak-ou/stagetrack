# Suivi des candidatures

## Prise en main

Après connexion, ouvrir **Entreprises** et ajouter une entreprise. Sa fiche regroupe les contacts, les offres et les candidatures. Enregistrer une offre puis choisir **Créer une candidature** pour reprendre son entreprise et son intitulé. Pour une démarche spontanée, créer directement une candidature et laisser l’offre vide.

La fiche de candidature affiche les transitions possibles et la chronologie. Pour revenir sur une erreur, cocher **Corriger une erreur**, choisir le bon statut et saisir le motif. Les événements précédents restent visibles.

Les listes masquent les archives par défaut. Sélectionner **Archives**, ouvrir une fiche et cliquer sur **Restaurer**. L’archivage est indépendant pour chaque fiche. Les contacts restent sur la fiche entreprise. Une candidature liée empêche la suppression de son contact. Détacher le contact dans la candidature avant de le supprimer, y compris dans les archives.

## Contrat HTTP

Préfixe commun `/api/v1`. Toutes les routes exigent le JWT du compte courant. Les corps sont en JSON. Un identifiant absent ou appartenant à un autre compte produit 404. La création renvoie 201, une lecture ou une modification 200 et un archivage, une suppression ou une restauration 204.

| Méthodes | Chemin | Usage |
|---|---|---|
| GET, POST | /companies | Liste et création |
| GET, PATCH, DELETE | /companies/{id} | Consultation, modification et archivage |
| POST | /companies/{id}/restore | Restauration |
| GET, POST | /companies/{id}/contacts | Contacts de l’entreprise |
| PATCH, DELETE | /contacts/{id} | Modification et suppression définitive si libre |
| GET, POST | /job-offers | Liste et création |
| GET, PATCH, DELETE | /job-offers/{id} | Consultation, modification et archivage |
| POST | /job-offers/{id}/restore | Restauration |
| GET, POST | /applications | Liste et création |
| GET, PATCH, DELETE | /applications/{id} | Consultation, modification et archivage |
| POST | /applications/{id}/restore | Restauration |
| PATCH | /applications/{id}/status | Transition ou correction |
| GET | /applications/{id}/history | Historique complet, du premier événement au dernier |

Une entreprise exige name, un contact firstName et lastName. Une offre et une candidature exigent companyId et title. Le propriétaire est toujours déduit du JWT. Un PATCH conserve les champs omis. Fournir null pour détacher jobOfferId ou contactId. Les identifiants liés doivent appartenir au même compte et à la même entreprise. Une association incompatible produit 400, une suppression bloquée 409. Les dates métier utilisent AAAA-MM-JJ. Les URL doivent être absolues en HTTP ou HTTPS. Les compétences sont un champ de texte libre.

### Recherche

Les listes renvoient `{items,total,page,size}`. La page initiale est 0. La taille par défaut est 20, entre 1 et 100. Utiliser q pour la recherche littérale sans distinction de casse, sort pour la colonne, direction pour asc ou desc. Tri initial par createdAt décroissant avec l’identifiant comme départage. Les listes avec archives acceptent archived=false, true ou all.

| Liste | Filtres supplémentaires | Tris en plus de createdAt et updatedAt |
|---|---|---|
| Entreprises | — | name, location, industry |
| Contacts | Entreprise imposée par la route | firstName, lastName |
| Offres | companyId, employmentType, workMode | title, companyName, location, deadline, publishedAt |
| Candidatures | companyId, jobOfferId, status, priority, employmentType | title, companyName, status, priority, appliedAt |

Exemple de recherche de stages envoyés par ordre de priorité décroissante.

```http
GET /api/v1/applications?status=APPLIED&employmentType=INTERNSHIP&sort=priority&direction=desc&page=0&size=20
```

### Transitions normales

| Statut | Destinations |
|---|---|
| DRAFT | APPLIED, WITHDRAWN |
| APPLIED | IN_REVIEW, INTERVIEW, OFFER_RECEIVED, REJECTED, WITHDRAWN |
| IN_REVIEW | INTERVIEW, OFFER_RECEIVED, REJECTED, WITHDRAWN |
| INTERVIEW | OFFER_RECEIVED, REJECTED, WITHDRAWN |
| OFFER_RECEIVED | ACCEPTED, REJECTED, WITHDRAWN |
| ACCEPTED, REJECTED, WITHDRAWN | Correction uniquement |

Le statut initial est libre pour reprendre des démarches existantes, avec DRAFT par défaut. Le passage à APPLIED renseigne la date du jour si elle manque. Un changement de statut passe obligatoirement par la route dédiée. La réponse inclut allowedStatuses. Exemple de correction.

```json
{"status":"IN_REVIEW","correction":true,"notes":"Le recruteur examine toujours le dossier."}
```

Les modifications de statut verrouillent la candidature et ajoutent un événement dans la même transaction. Le premier événement n’a pas de statut précédent. Les corrections conservent le motif et l’ancien statut. Une correction ne supprime pas la date d’envoi existante, modifiable sur la fiche.
