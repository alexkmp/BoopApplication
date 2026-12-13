#!/bin/sh
set -eu

: "${POSTGRES_MONITOR_PASSWORD:?POSTGRES_MONITOR_PASSWORD is required}"

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<EOSQL
DO \$\$
BEGIN
  IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'boop_monitor') THEN
    CREATE ROLE boop_monitor LOGIN PASSWORD '${POSTGRES_MONITOR_PASSWORD}';
  END IF;
END
\$\$;
GRANT pg_monitor TO boop_monitor;
GRANT CONNECT ON DATABASE pet_owner_db TO boop_monitor;
GRANT CONNECT ON DATABASE pet_specialist_db TO boop_monitor;
GRANT CONNECT ON DATABASE pet_service_marketplace_db TO boop_monitor;
GRANT CONNECT ON DATABASE file_storage_db TO boop_monitor;
EOSQL
