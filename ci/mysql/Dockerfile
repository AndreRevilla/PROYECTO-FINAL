FROM --platform=linux/amd64 mysql:8
COPY src/mooc/main/resources/database/mooc.sql /tmp/mooc.sql
COPY src/backoffice/main/resources/database/backoffice.sql /tmp/backoffice.sql
RUN printf "CREATE DATABASE IF NOT EXISTS mooc;\nUSE mooc;\n" | cat - /tmp/mooc.sql > /docker-entrypoint-initdb.d/01-mooc.sql && \
    printf "CREATE DATABASE IF NOT EXISTS backoffice;\nUSE backoffice;\n" | cat - /tmp/backoffice.sql > /docker-entrypoint-initdb.d/02-backoffice.sql && \
    rm -f /tmp/mooc.sql /tmp/backoffice.sql
