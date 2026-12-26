# Documents professionnels

## Utilisation

Dans **Documents**, importer un fichier PDF, DOCX, PNG ou JPEG. Le type métier (CV, lettre, certificat, diplôme, portfolio ou autre) est indépendant du format du fichier. Ouvrir la fiche pour modifier les métadonnées, ajouter une version ou sélectionner un fichier antérieur dans l’historique. Sélectionner une version PDF pour afficher son aperçu. Les autres formats se téléchargent.

Depuis une candidature, sélectionner le document et sa version, ou importer un nouveau fichier. Cette dernière action crée un document puis associe sa première version. Si la seconde opération échoue, le fichier reste dans la bibliothèque. Vérifier les associations avant d’envoyer sa candidature. StageTrack conserve le fichier sélectionné, sans envoyer de message au recruteur.

Retirer un lien conserve sa date de retrait et le contenu initial. L’archivage masque le document de la liste active et empêche de nouvelles associations. Les téléchargements existants restent possibles. Pour réactiver le document, sélectionner **Archivés**, puis **Actions** et **Restaurer**.

## Démarrage local

Conserver le fichier .env existant et sauvegarder la base. Appliquer la procédure du [README](../README.md). Flyway applique V13. Le stockage local est sélectionné par défaut.

- En Compose, le volume nommé documents conserve les fichiers sous /data/documents. Ne pas supprimer les volumes lors des mises à jour.
- Hors Docker, le chemin par défaut est ~/.stagetrack/documents. DOCUMENTS_PATH permet de définir un répertoire privé hors racine web, réservé au compte du backend. Utiliser un répertoire de mode 0700 sur Unix.
- DOCUMENTS_MAX_BYTES vaut 10485760 par défaut (10 Mio). Garder DOCUMENTS_REQUEST_LIMIT (11MB) au-dessus de cette valeur pour le multipart et ajuster aussi le proxy. Le formulaire lit la limite via GET /api/v1/documents/limits.
- Les images sont limitées à 16 millions de pixels. Le lecteur DOCX limite les archives à 1 024 entrées, 8 Mio par entrée et 40 Mio décompressés. Les PDF chiffrés et les documents Word avec composants .bin sont refusés.

## MinIO et S3

Le profil optionnel s3 fournit MinIO pour le développement local. Renseigner MINIO_ROOT_USER et MINIO_ROOT_PASSWORD avec des identifiants locaux uniques dans .env avant le lancement. Garder les ports liés à la boucle locale.

```sh
docker compose --profile s3 config -q
docker compose --profile s3 up -d minio
```

Ouvrir http://localhost:9001, créer le bucket privé stagetrack et provisionner un accès applicatif distinct via les outils d’administration MinIO (mc). Restreindre les droits à GetObject, PutObject et DeleteObject sur ses objets, ainsi que ListBucket sur ce bucket pour distinguer les fichiers absents. Ne jamais activer l’accès anonyme. Utiliser un serveur compatible avec les écritures conditionnelles If-None-Match.

Dans .env, renseigner DOCUMENTS_ACCESS et DOCUMENTS_SECRET avec ces clés, DOCUMENTS_STORAGE=s3, DOCUMENTS_BUCKET=stagetrack et DOCUMENTS_REGION=us-east-1. Compose utilise http://minio:9000 par défaut. Pour Spring démarré hors Compose, exporter DOCUMENTS_ENDPOINT=http://127.0.0.1:9000. Pour un fournisseur distant, utiliser HTTPS et la région du bucket.

```sh
docker compose --profile s3 up -d --build
```

Changer de stockage ne copie pas les objets. Avant la bascule, arrêter les écritures, copier les fichiers sous les mêmes clés UUID et vérifier les empreintes avec la base. Sauvegarder ensemble la base et le stockage.

## Contrat HTTP

Toutes les routes sont sous /api/v1 avec jeton Bearer. L’identité provient du principal. Un identifiant hors du compte donne 404. Les clés de stockage sont absentes du JSON.

| Route | Utilisation |
| --- | --- |
| GET /documents | q, type, archived=false/true/all, page dès 0, size de 1 à 100, sort parmi createdAt, updatedAt, name, sizeBytes et direction asc/desc |
| POST /documents | multipart avec file, name, type, description et notes facultatives pour ces deux derniers champs |
| GET, PATCH, DELETE /documents/{id} | Détail, modification JSON des métadonnées, archivage |
| POST /documents/{id}/restore | Restauration |
| GET, POST /documents/{id}/versions | Liste décroissante ou multipart avec file et notes facultatives |
| GET /document-versions/{id}/download ou /preview | Octets vérifiés, aperçu réservé au PDF |
| GET /documents/{id}/applications | Associations par document |
| GET, POST /applications/{id}/documents | Associations ou création avec le champ JSON documentVersionId |
| DELETE /applications/{id}/documents/{attachmentId} | Retrait logique |

Ajouter ?history=true aux deux listes d’associations pour inclure les retraits. Le compteur de la bibliothèque compte les candidatures distinctes dont le lien est actif.

## Exploitation et sécurité

Chaque version possède un UUID interne indépendant du nom d’origine. La création exclusive protège les versions existantes. Le verrou sur le document sérialise la numérotation. Les relations interdisent la suppression physique d’une version référencée. Aucune route publique de suppression physique n’est proposée.

Une erreur de stockage annule la transaction. Un rollback SQL après écriture déclenche la suppression de l’objet créé. Une panne brutale ou une réponse réseau ambiguë peut laisser un objet orphelin. Hors écritures, rapprocher l’inventaire du stockage de **SELECT storage_key, size_bytes, checksum FROM stagetrack.document_versions**. Mettre les objets sans référence en quarantaine avant suppression après vérification. Restaurer depuis sauvegarde les objets manquants ou corrompus. Chaque lecture contrôle taille et SHA-256 et renvoie 503 en cas d’échec.

**Avant toute ouverture publique**, installer un moteur antivirus maintenu. Fournir un bean FileScanner qui interrompt l’import en cas de détection, délai dépassé ou indisponibilité. Aucun antivirus n’est livré. Isoler les analyseurs de fichiers, maintenir leurs dépendances, limiter le débit et les quotas par compte, chiffrer stockage et sauvegardes, auditer les droits du bucket et définir une politique de conservation et de purge. Les contrôles de format ne garantissent pas l’absence de contenu malveillant.

## Vérification

Depuis backend, lancer mvn verify. Pour activer le test S3, exporter TEST_S3_ENDPOINT, TEST_S3_BUCKET, TEST_S3_ACCESS et TEST_S3_SECRET pour un bucket de test privé en us-east-1. Le test écrit une clé aléatoire, vérifie le refus d’écrasement et la relecture puis la supprime. Sans TEST_S3_ENDPOINT, seul ce test est ignoré. Pour exercer également les contrôleurs sur S3, exporter les variables DOCUMENTS_* de test correspondantes.

Depuis frontend, lancer npm test puis npm run build. Une fois les deux serveurs prêts, exécuter npm run e2e -- --workers=1. Le scénario documents utilise un compte temporaire et vérifie que la version 1 reste téléchargeable après import de la version 2.
