#!/bin/sh
set -eu
curl -fsS http://localhost:8080/actuator/health | grep -q '"status":"UP"'
curl -fsS http://localhost:3000/ | grep -q 'API connectée'
docker compose exec -T db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -At' <<'SQL' | grep -qx t
SELECT EXISTS (SELECT FROM public.flyway_schema_history WHERE version='1' AND success)
   AND to_regnamespace('stagetrack') IS NOT NULL;
SQL
echo "API, accueil et migration V1 vérifiés"
