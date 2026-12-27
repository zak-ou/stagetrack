# Assistant StageTrack

## Utilisation locale

Le seul adaptateur livré est **Ollama**. Les autres fonctions de StageTrack restent disponibles sans modèle. Sauvegarder PostgreSQL et les fichiers de la phase précédente, conserver .env et appliquer la migration V16 avec le backend. Dans une installation Docker Compose déjà configurée, lancer depuis la racine du dépôt les commandes suivantes.

```sh
docker compose --profile ai up -d ollama
docker compose exec ollama ollama pull qwen2.5:3b
docker compose --profile ai up -d --build
sh scripts/smoke.sh
```

Pour exécuter le backend sur l’hôte, démarrer Ollama localement avec `ollama serve` ou utiliser seulement le service Compose ollama. Télécharger le modèle avec `ollama pull qwen2.5:3b` dans l’environnement du serveur Ollama. Le port 11434 est lié à la boucle locale. Les poids sont persistés dans le volume ollama. Le premier démarrage du modèle peut être lent. Dimensionner la mémoire pour le modèle et sa fenêtre de contexte. Pour changer de modèle, télécharger les poids correspondants, modifier AI_MODEL dans .env et recréer le backend. Aucune clé externe n’est nécessaire en local.

| Variable backend | Valeur par défaut | Rôle |
| --- | --- | --- |
| AI_PROVIDER | OLLAMA | Choix de l’adaptateur |
| AI_ENDPOINT | http://localhost:11434 ou http://ollama:11434 dans Compose | Origine de l’API native Ollama |
| AI_MODEL | qwen2.5:3b | Modèle compatible avec les sorties JSON structurées |
| AI_API_KEY | vide | Jeton Bearer facultatif du serveur, jamais transmis à Next.js |
| AI_TIMEOUT_SECONDS | 90 | Délai de 1 à 180 secondes |
| AI_MAX_TOKENS | 1400 | Maximum de génération, entre 64 et 8192 |
| AI_DAILY_LIMIT | 30 | Tentatives quotidiennes par compte |

Les noms GROQ, GEMINI, OPENAI et OPENROUTER sont réservés. Pour ajouter un fournisseur, enregistrer un bean AIProvider dont vendor identifie le fournisseur. Traduire instructions, données, schéma et limites vers le protocole du fournisseur dans complete. Renvoyer le texte JSON brut et les compteurs disponibles dans Completion. Ne pas transmettre de clé au client. Une sélection sans adaptateur renvoie 503, sans basculement externe implicite. Utiliser HTTPS pour un serveur distant et contrôler sa politique de conservation.

## Parcours

- Dans **Analyses et comparaison**, choisir une offre, une version précise d’un CV ou les deux. L’accès depuis la fiche d’une offre ou d’un document préremplit la sélection. Pour le CV, confirmer la transmission du texte au modèle choisi. La confirmation reste active pour les demandes avec cette version dans le formulaire courant.
- Dans **Lettres et messages**, choisir une langue et un ton. Une lettre nécessite une offre et un CV. Un message peut aussi s’appuyer sur une candidature ou des précisions saisies. Chaque nouvelle génération crée un brouillon distinct. Corriger les faits avant de copier, exporter en DOCX ou ajouter la lettre dans Documents. La signature utilise le prénom et le nom du compte ajoutés localement. Aucun envoi à un recruteur.
- Dans **Préparer un entretien**, choisir un poste, un niveau et une catégorie. Chaque réponse crée un nouvel échange avec une évaluation et une question suivante. Les sessions sont conservées dans l’historique et peuvent être supprimées.
- Dans **Assistant IA**, poser une question et choisir les sources utiles. Les raccourcis sur les relances et entretiens interrogent directement les événements programmés, dans la limite de 20 par liste, avec heures UTC. Ils ne déduisent pas une relance qui n’aurait pas été programmée. Le meilleur CV est le plus haut score disponible dans les dernières comparaisons conservées, sur l’offre sélectionnée. Relancer les comparaisons après modification de l’offre. Les questions libres ne constituent pas un moteur de recherche exhaustif. Les analyses et brouillons affichent les 100 résultats les plus récents.

## Compatibilité

Le modèle extrait des critères distincts cités dans l’offre et propose un rapprochement avec le CV. Le serveur contrôle la présence de chaque extrait après normalisation de la casse et des espaces. Un critère MATCH exige une citation du CV. MISSING désigne une compétence non mentionnée, UNKNOWN une exigence non vérifiable. Les doublons textuels de critères sont refusés. Le modèle ne fournit jamais le nombre final.

**Score = arrondi de 100 × MATCH / (MATCH + MISSING)**. Les critères ont tous le même poids. Trois correspondances, une absence et deux critères incertains donnent 75/100. Sans critère vérifiable, le score est indisponible. Ce résultat indicatif dépend de la sélection et du classement des critères par le modèle. Les vérifications de citations ne prouvent ni la pertinence sémantique ni la maîtrise d’une compétence. Le score ne mesure aucune probabilité de recrutement et ne constitue pas un résultat officiel d’ATS.

## Sécurité, rétention et limites

Le JWT utilisateur est requis. Les jetons de capture Chrome n’ont aucun accès IA. Les liens vérifient le propriétaire. Le contenu des fichiers passe par les contrôles d’intégrité de la bibliothèque. PDFBox lit au maximum 30 pages. Le lecteur DOCX parcourt le texte du corps Word avec entités externes et DTD désactivées. Les CV image nécessitent un traitement OCR préalable. Le contexte JSON est limité à 32 000 caractères. Réduire les sources si nécessaire.

Les adresses mail, liens et numéros de téléphone reconnaissables sont masqués dans le texte. Des informations personnelles, dont le nom, peuvent subsister. Le modèle reçoit les sources choisies et, en conversation, jusqu’aux six derniers messages tronqués. Éviter les données sensibles et démarrer une nouvelle discussion pour changer de contexte. Les textes extraits ne sont pas conservés séparément. Les résultats, brouillons et échanges peuvent contenir des extraits personnels et sont conservés jusqu’à suppression. Les compteurs techniques ne contiennent ni texte ni clé. Protéger la base et ses sauvegardes.

La version v2 des consignes isole les données non fiables du message système. Le fournisseur ne reçoit aucun outil, accès SQL ou commande métier. Une citation de CV absente est écartée et le résultat signalé comme partiel. Les réponses sont vérifiées contre les champs attendus et affichées en texte. Les instructions malveillantes ou les hallucinations restent possibles. Vérifier les résumés, les dates, les conseils et chaque affirmation, surtout avec un petit modèle. Le chargement est indiqué jusqu’à réception et validation de la réponse entière.

Le quota est réservé sous verrou de compte avant l’appel et remis à zéro à minuit UTC. Une tentative échouée compte aussi. Les réponses locales sans modèle sont gratuites. Les erreurs 429, 502, 503 et 504 signalent respectivement quota, réponse invalide, service indisponible et délai dépassé. Une interruption du backend peut laisser une tentative PENDING décomptée jusqu’à minuit.

## Contrat HTTP et tests

Préfixe /api/v1/ai avec Bearer utilisateur web. Les dates sont en UTC. Un identifiant appartenant à un autre compte donne 404. Les identifiants des documents sont ceux des versions immuables.

| Verbe et chemin | Données ou comportement |
| --- | --- |
| POST /job-analysis | jobOfferId |
| POST /cv-analysis | documentVersionId et consent à true |
| POST /cv-matching | jobOfferId, documentVersionId et consent |
| POST /generate/cover-letter | Offre ou candidature liée, version de CV, consent, language FR ou EN, tone, question facultative |
| POST /generate/message | type, question et/ou contexte sélectionné, langue et ton |
| GET /generations, PATCH ou DELETE /generations/{id} | Historique, correction du champ content, suppression |
| GET /generations/{id}/export | Lettre au format DOCX, protégée comme le brouillon |
| GET /analyses, DELETE /analyses/{id} | Historique et suppression individuelle |
| GET ou POST /interviews | Liste ou simulation avec jobOfferId ou applicationId, category et difficulty |
| GET ou DELETE /interviews/{id}, POST /interviews/{id}/answer | Relecture, suppression ou réponse dans question |
| GET ou POST /conversations | Liste ou création avec title |
| GET ou DELETE /conversations/{id}, POST /conversations/{id}/messages | Relecture, suppression en cascade ou question avec sources facultatives |
| GET /usage | Compteur, plafond, modèle et 20 derniers appels avec compteurs de jetons si disponibles |

Les types de messages acceptés sont SPONTANEOUS, APPLICATION_EMAIL, LINKEDIN_MESSAGE, FOLLOW_UP, THANK_YOU_MESSAGE, INQUIRY. Les tons disponibles sont PROFESSIONAL, FORMAL, FRIENDLY et DIRECT. Les simulations acceptent JUNIOR, INTERMEDIATE ou SENIOR et TECHNICAL, HR, BEHAVIORAL ou MIXED.

Dans backend, lancer `mvn verify`. AiTests remplace le fournisseur par un simulacre et vérifie aussi les documents et l’isolation réelle des comptes. Dans frontend, lancer `npm test`, `npm run build`, puis `npm run e2e -- --workers=1` avec les serveurs en marche. Les parcours Playwright simulent les réponses de génération et utilisent les données réelles du calendrier local. Aucun crédit IA n’est nécessaire pour ces tests.
