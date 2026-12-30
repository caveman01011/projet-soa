#!/bin/sh
# Une base et un utilisateur par service : aucun service ne peut lire les tables d'un autre.
set -e
for service in client contrat sinistre expertise indemnisation notification; do
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<SQL
CREATE USER ${service}_user PASSWORD '${SERVICES_DB_PASSWORD}';
CREATE DATABASE ${service}_db OWNER ${service}_user;
REVOKE CONNECT ON DATABASE ${service}_db FROM PUBLIC;
SQL
done
