#!/usr/bin/env sh
set -e
{
  printf "CREATE DATABASE IF NOT EXISTS mooc;\nUSE mooc;\n"
  cat src/mooc/main/resources/database/mooc.sql
  printf "\nCREATE DATABASE IF NOT EXISTS backoffice;\nUSE backoffice;\n"
  cat src/backoffice/main/resources/database/backoffice.sql
} | docker exec -i ci-test-shared_mysql-1 mysql -u root
