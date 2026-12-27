# Phase 8 — Assistant IA StageTrack

Cette PR ajoute l’analyse d’offres et de versions de CV, le calcul de compatibilité côté serveur, la rédaction de lettres et de six types de messages, les simulations d’entretien et les conversations contextualisées. L’utilisateur peut modifier ses brouillons, exporter ses lettres en DOCX et les enregistrer dans sa bibliothèque. Aucun message n’est envoyé automatiquement.

## Vérification proposée

1. Suivre [la configuration Ollama](AI.md) et appliquer V16 en démarrant le backend.
2. Sélectionner une offre et une version de CV PDF ou DOCX. Vérifier le consentement et comparer les citations aux sources.
3. Modifier une lettre, l’exporter puis la retrouver dans Documents. Reprendre une simulation et consulter les relances du compte.
4. Vérifier le compteur d’utilisation et la suppression des historiques sur le compte de test.

## Limites à examiner

Ollama est le seul adaptateur livré. Les essais locaux utilisent qwen2.5:0.5b sur CPU avec des données synthétiques. Le modèle par défaut qwen2.5:3b reste à évaluer. Les petits modèles peuvent produire des réponses incomplètes ou des citations absentes du CV. Le serveur écarte les extraits de CV non vérifiables et signale les résultats partiels. Une relecture humaine reste nécessaire. Les PDF scannés nécessitent une extraction préalable. Le masquage des coordonnées est partiel. Protéger les historiques et vérifier la politique de conservation du fournisseur avant tout usage distant.

## Contrôles locaux

- Maven avec fournisseur simulé, 40 tests réussis sur H2 et les mêmes 40 sur PostgreSQL 17.
- Compilation Next.js, TypeScript et 9 scénarios Playwright réussis. Les scénarios IA simulent la génération et interrogent le calendrier local.
- Configuration Compose, accueil, API et migrations V1 à V16 vérifiés.
- Essais Ollama sur données synthétiques avec réponses HTTP 200 pour le message, les analyses d’offre et de CV, la comparaison et la première question. Une lettre tronquée et une évaluation non vérifiable ont été rejetées avec HTTP 502. La qualité reste variable selon le modèle.
