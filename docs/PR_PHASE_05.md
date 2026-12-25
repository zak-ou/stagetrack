# feat(calendar): calendrier, entretiens et rappels personnels

Branche source `feature/phase-05-calendar-reminders` vers `develop`. Base locale de phase 04 au commit `c0c2d1c`. Avant publication, contrôler la branche distante et examiner toute divergence.

## Changements

- Calendrier FullCalendar avec vues mois, semaine et liste, planification depuis la candidature et accès aux dates limites des offres.
- Relances configurables et prochaines actions du dashboard. La proposition de changement de statut requiert une confirmation.
- Rappels internes ou par e-mail, consentement initial désactivé, cloche et centre de notifications avec lecture et suppression.
- Moteur Spring Scheduler, réservations persistantes, contrôle de concurrence et reprise des échecs. Adaptateurs internes et Spring Mail avec Mailpit.
- Migrations Flyway V10 à V12, contrôles du propriétaire et références composites. Aucun nouveau secret pour le développement.

## Validation locale

- 26 tests Java réussis sur H2 et sur une base PostgreSQL 17 dédiée, dont quatre traitements concurrents, réservation expirée, erreurs d’envoi et séparation des comptes.
- TypeScript, build de production Next.js et 7 scénarios Playwright réussis sur Chromium. Le parcours calendrier utilise Europe/Paris et une vue mobile de 375 px.
- Test après arrêt du processus Java avec deux rappels PENDING, puis redémarrage. Une notification interne et un seul message dans Mailpit. Aucun doublon par rappel dans PostgreSQL.
- Configuration Compose et migrations V1 à V12 vérifiées. PostgreSQL et Mailpit sous Docker, Java et Next.js hors conteneurs.

## Revue et exploitation

Lire le [guide des rappels](CALENDAR_NOTIFICATIONS.md). Contrôler la date proposée à J+7, le report, la clôture et le refus d’un changement de statut. Essayer une adresse de compte de test avec Mailpit et vérifier la désactivation du canal.

Sauvegarder PostgreSQL avant la migration. Pour interrompre la distribution pendant une intervention, démarrer avec REMINDERS_ENABLED=false. Le stockage de la file et des baux est persistant. Les notifications internes bénéficient d’une contrainte d’unicité et d’une transaction commune avec le rappel. Une acceptation SMTP suivie d’une panne avant validation en base reste un cas de réémission possible.

La gestion documentaire, l’extension Chrome et l’assistant IA restent hors périmètre.
