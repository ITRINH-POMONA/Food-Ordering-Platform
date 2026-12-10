#!/bin/bash
# Creates one database per service in the single PostgreSQL container (A-7, NFR-2).
set -e
for db in menu_db order_db payment_db kitchen_db; do
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
    -c "CREATE DATABASE $db OWNER $POSTGRES_USER;"
done
