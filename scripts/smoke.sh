#!/bin/sh
set -eu
curl -fsS http://localhost:8080/actuator/health | grep -q '"status":"UP"'
curl -fsS http://localhost:3000/ | grep -q 'API connectée'
docker compose exec -T db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -At' <<'SQL' | grep -qx t
SELECT (SELECT count(*) FROM public.flyway_schema_history WHERE version IN ('1','2','3') AND success) = 3
   AND to_regnamespace('stagetrack') IS NOT NULL;
SQL
echo "API, accueil et migrations V1 à V3 vérifiés"
