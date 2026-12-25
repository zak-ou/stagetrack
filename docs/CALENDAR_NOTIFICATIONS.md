# Calendrier, relances et notifications

## Parcours

Depuis une candidature, choisir **Planifier un entretien** ou **Programmer une relance**. Une relance est proposée à 9 h locales sept jours calendaires après la date d’envoi. Sans date d’envoi, le formulaire propose sept jours après aujourd’hui. Modifier ce choix si nécessaire. Les relances passées restent visibles dans /reminders jusqu’à leur clôture ou leur annulation. Aucun message ne part vers le recruteur.

Renseigner le début, la durée, le mode, le type d’entretien et les coordonnées utiles. À la création d’un entretien lié, une confirmation propose le statut INTERVIEW si la transition est autorisée par la phase 03. Refuser conserve la candidature en l’état. En cas d’échec du changement de statut, le rendez-vous reste enregistré.

Ouvrir /calendar pour changer de vue, filtrer ou modifier une fiche. Les dates limites des offres non archivées sont affichées directement comme journées entières. Ouvrir l’offre pour programmer un rappel personnel lié. La date limite de l’offre et l’événement personnel ont des cycles de vie distincts. Modifier la date de l’offre ne déplace pas automatiquement un rendez-vous personnel existant.

Les horaires sont saisis et affichés selon le fuseau du navigateur. L’API accepte des instants ISO avec décalage explicite. PostgreSQL stocke des timestamps avec fuseau. Les fins sont exclusives, y compris pour les journées entières. Les dates limites sont des dates civiles sans heure. Le dashboard présente le jour courant et les six jours suivants pour les offres à échéance.

## Essai local des deux canaux

1. Démarrer PostgreSQL et Mailpit avec `docker compose up -d --wait db mailpit`, puis lancer les applications selon le README. Vérifier que localhost:1025 cible bien Mailpit avant d’activer le canal.
2. Avec un compte de test, ouvrir /settings/notifications et autoriser les e-mails. La préférence est désactivée à l’inscription et réinitialisée après un changement d’adresse.
3. Créer un événement personnel proche. Ajouter deux rappels avec la même heure, un dans l’application et un par e-mail. Pour un essai immédiat, utiliser une date personnalisée déjà passée.
4. Après le prochain cycle, vérifier /notifications et http://localhost:8025. Mailpit capture les messages dans sa boîte locale. Le serveur envoie uniquement à l’adresse du compte actif. Le contenu exclut les notes, le lien de réunion et les coordonnées du recruteur.
5. Pour tester la reprise, arrêter le backend avant l’échéance, attendre que celle-ci passe et redémarrer le backend sans effacer le volume PostgreSQL. Vérifier un message et une notification uniques après plusieurs cycles.

La boîte Mailpit est réservée au développement local. Ses ports sont liés à la boucle locale dans Compose. Ne pas y saisir de données confidentielles. Pour un fournisseur réel, configurer TLS et les identifiants SMTP via la configuration externe Spring Mail. Ne jamais inscrire de secret dans le dépôt.

## API privée

Préfixe /api/v1. Le JWT fournit le propriétaire. Les ressources d’un autre compte renvoient 404. La création répond 201, les lectures et modifications de fiches 200, les suppressions et acquittements 204.

| Méthodes | Route | Fonction |
|---|---|---|
| GET, POST | /events | Rechercher ou créer |
| GET, PATCH, DELETE | /events/{id} | Consulter, reporter ou supprimer logiquement |
| PATCH | /events/{id}/status | SCHEDULED, COMPLETED ou CANCELLED |
| GET | /events/deadlines | Offres non archivées avec échéance |
| GET, POST | /events/{id}/reminders | Lister ou ajouter les rappels |
| GET | /reminders | Rappels du compte |
| PATCH, DELETE | /reminders/{id} | Modifier ou annuler |
| GET | /notifications | Notifications du compte |
| GET | /notifications/unread-count | Nombre non lu dans count |
| PATCH | /notifications/{id}/read | Marquer comme lue |
| PATCH | /notifications/read-all | Tout marquer comme lu |
| DELETE | /notifications/{id} | Supprimer la notification |
| GET, PATCH | /notifications/preferences | Lire ou modifier emailEnabled |

Les listes utilisent page à partir de 0 et size entre 1 et 100 (20 par défaut). Elles renvoient items, total, page et size. Les bornes from et to sont inclusives au début et exclusives à la fin. Les événements sont sélectionnés par chevauchement avec la plage. Pour /events/deadlines, passer des dates AAAA-MM-JJ. Les autres routes utilisent des instants ISO.

Filtrer les événements par type, status, applicationId ou timing (upcoming, overdue). Le filtre timing sélectionne uniquement les événements programmés, selon le début et l’horloge du serveur. Les rappels acceptent type de l’événement, channel et status. Les notifications acceptent type et status (READ ou UNREAD).

Exemple de création atomique avec deux rappels internes.

```json
{
  "title": "Entretien technique",
  "type": "INTERVIEW",
  "interviewType": "TECHNICAL",
  "mode": "VIDEO",
  "startAt": "2032-04-20T12:00:00+02:00",
  "endAt": "2032-04-20T13:00:00+02:00",
  "allDay": false,
  "reminders": [
    {"channel": "IN_APP", "remindAt": "2032-04-19T10:00:00Z"},
    {"channel": "IN_APP", "remindAt": "2032-04-20T09:45:00Z"}
  ]
}
```

Sur PATCH, les rappels fournis sont ajoutés. Les rappels non envoyés et non annulés sont décalés du même intervalle que le début. Annuler, terminer ou supprimer l’événement annule les rappels encore ouverts. Désactiver les e-mails annule les rappels e-mail en attente. Une réactivation ne les recrée pas.

## Traitement et garanties

Spring Scheduler démarre par défaut toutes les 15 secondes après la fin du passage précédent. REMINDERS_DELAY_MS ajuste le délai et REMINDERS_ENABLED=false désactive le planificateur. L’horloge injectable utilise UTC. Le profil de tests coupe le planificateur et pilote le moteur avec une horloge fixe.

Chaque passage sélectionne jusqu’à 32 rappels échus. Une mise à jour conditionnelle réserve chaque ligne dans une première transaction. Le bail PROCESSING dure deux minutes. Un processus concurrent doit encore satisfaire les conditions de réservation. La transaction de traitement verrouille l’événement, le destinataire et le rappel, revérifie le bail et l’état actif du compte, puis contrôle le consentement avant envoi.

L’insertion interne et le marquage SENT sont atomiques. Une contrainte unique sur reminder_id empêche deux notifications pour le même rappel. Après un échec, retryCount compte les échecs et le rappel passe à FAILED. Deux reprises sont prévues, après une minute puis deux minutes. Après trois échecs, une modification explicite permet une nouvelle tentative. Un bail expiré est récupéré automatiquement après redémarrage.

SMTP ne participe pas à la transaction PostgreSQL. Une panne après acceptation SMTP et avant validation de SENT peut conduire à un nouvel envoi. La garantie d’unicité stricte s’applique aux notifications internes. Les exceptions SMTP brutes ne sont pas écrites dans les journaux par le moteur.
