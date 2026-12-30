#!/bin/sh
set -eu

# Provision one logical MySQL database and one strictly scoped user per business microservice.
# All credentials are supplied via container environment variables — never hardcoded.

create_service_db() {
  db_name="$1"
  db_user="$2"
  db_pass="$3"

  if [ -z "$db_name" ] || [ -z "$db_user" ] || [ -z "$db_pass" ]; then
    echo "ERROR: Missing database name, user, or password for service provisioning" >&2
    exit 1
  fi

  echo "Provisioning schema '${db_name}' and restricted user '${db_user}'..."
  mysql -u root -p"${MYSQL_ROOT_PASSWORD}" <<-EOSQL
    CREATE DATABASE IF NOT EXISTS \`${db_name}\`
      CHARACTER SET utf8mb4
      COLLATE utf8mb4_unicode_ci;
    CREATE USER IF NOT EXISTS '${db_user}'@'%' IDENTIFIED BY '${db_pass}';
    ALTER USER '${db_user}'@'%' IDENTIFIED BY '${db_pass}';
    REVOKE ALL PRIVILEGES, GRANT OPTION FROM '${db_user}'@'%';
    GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES
      ON \`${db_name}\`.* TO '${db_user}'@'%';
EOSQL
}

create_service_db "${AUTH_DB_NAME}" "${AUTH_DB_USER}" "${AUTH_DB_PASSWORD}"
create_service_db "${USER_DB_NAME}" "${USER_DB_USER}" "${USER_DB_PASSWORD}"
create_service_db "${COURSE_DB_NAME}" "${COURSE_DB_USER}" "${COURSE_DB_PASSWORD}"
create_service_db "${ENROLLMENT_DB_NAME}" "${ENROLLMENT_DB_USER}" "${ENROLLMENT_DB_PASSWORD}"
create_service_db "${CONTENT_DB_NAME}" "${CONTENT_DB_USER}" "${CONTENT_DB_PASSWORD}"
create_service_db "${ASSESSMENT_DB_NAME}" "${ASSESSMENT_DB_USER}" "${ASSESSMENT_DB_PASSWORD}"
create_service_db "${CERTIFICATE_DB_NAME}" "${CERTIFICATE_DB_USER}" "${CERTIFICATE_DB_PASSWORD}"

mysql -u root -p"${MYSQL_ROOT_PASSWORD}" -e "FLUSH PRIVILEGES;"
echo "LearnSphere isolated MySQL databases initialized successfully."
