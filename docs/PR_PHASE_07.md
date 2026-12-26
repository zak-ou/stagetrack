## Phase 7 — Extension Chrome

Cette branche reprend la phase 6 de la PR #2, encore ouverte au démarrage du travail. Intégrer d’abord #2 en conservant ses commits pour que la comparaison avec develop ne montre que la phase 7. Les migrations V14 et V15 nécessitent V13.

- Capture locale à la demande via Manifest V3 et formulaire React modifiable.
- Autorisation depuis le compte web avec code court à usage unique, PKCE S256, state et jetons limités à la capture.
- Contrôle des doublons, mise à jour confirmée, réutilisation des entreprises et brouillon de candidature.
- Gestion des sessions et révocation sur /settings/extensions.

## Validation

- 35 tests backend sur H2 et les mêmes 35 sur PostgreSQL 17, sans échec.
- 6 tests Vitest sur fixtures et erreurs, 8 parcours web Playwright, builds Maven, Next.js et Vite.
- Chrome for Testing avec profil isolé et API locale. Connexion depuis une session fermée, consentement, accès invalide suivi du renouvellement, capture et modification, brouillon, doublon, saisie manuelle, déconnexion, reconnexion et révocation.
- Contrôle visuel du rendu de la popup et migrations V1 à V15 vérifiées.

## Limites

Le test charge le paquet local et ouvre le document de popup dans Chrome for Testing. Le chargement manuel depuis la barre d’outils du navigateur géré et les sites tiers réels n’ont pas été testés. Les sélecteurs peuvent changer et les offres incomplètes nécessitent une correction manuelle. Aucune publication sur le Chrome Web Store.

[Installation, permissions et confidentialité](docs/CHROME_EXTENSION.md)
