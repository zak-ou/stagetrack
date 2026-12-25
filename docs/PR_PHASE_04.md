# feat(board): Kanban et tableau de bord analytique

Source `feature/phase-04-kanban-dashboard` vers `develop`. La branche locale de référence contient la phase 03 jusqu’à `b8296e0`. Vérifier cette base sur GitHub avant publication.

## Contenu

- Kanban dnd-kit à huit colonnes avec filtres, menu clavier, déplacements optimistes et retour à la colonne précédente en cas d’échec.
- Projection des cartes sur la liste existante et réutilisation de la transaction des statuts.
- Sept endpoints privés, agrégations SQL par compte et période, index Flyway V9.
- Neuf indicateurs, cinq graphiques Recharts, activité récente et raccourcis de navigation.
- Entonnoir fondé sur les étapes enregistrées et les corrections. Voir [les règles de calcul](KANBAN_DASHBOARD.md).

## Parcours de revue

1. Démarrer la pile locale du README. Tester un compte vide, puis enregistrer une candidature.
2. Déplacer le brouillon vers Envoyée. Recharger le tableau et vérifier la fiche et son historique.
3. Tester un déplacement interdit et le menu Actions au clavier. Vérifier les compteurs et les filtres sur un petit écran.
4. Sauter une étape autorisée, puis vérifier les barres de conversion. Essayer une correction et une période personnalisée.
5. Changer de compte et confirmer que les données restent privées.

## Validation et déploiement

Le protocole comprend Maven verify, les tests sur PostgreSQL 17 isolé, TypeScript, le build Next.js de production, les tests Chromium et le contrôle de disponibilité des migrations V1 à V9. Les deux applications ont été lancées hors conteneurs avec PostgreSQL sous Docker.

Installer les dépendances du verrou npm avec npm ci. Aucun nouveau secret. Sauvegarder la base avant mise à jour. V9 ajoute des index aux tables existantes. Sur une base volumineuse, planifier la création des index pendant une fenêtre de faible activité.

La vue Kanban charge par pages les cartes non archivées en mémoire côté navigateur. Les graphiques utilisent uniquement les agrégats du serveur. Les fonctions de phase 5 sont hors périmètre.

### Résultats locaux

- 21 tests Java réussis sur H2 et les mêmes 21 sur une base PostgreSQL 17 distincte.
- TypeScript et build de production Next.js réussis.
- 5 parcours Playwright réussis en série, dont le déplacement par souris, le retour arrière sur HTTP 500, le menu au clavier sur mobile et les périodes du dashboard.
- Vérification SQL du passage DRAFT → APPLIED → INTERVIEW et contrôle des neuf migrations réussis.
