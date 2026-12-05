#!/usr/bin/env bash
# 2026: the whole course in one command (Linux / macOS / Git Bash on Windows).
#
#   ./run.sh                 the whole course, step by step (database in Docker, reset before the run)
#   ./run.sh bpp             one step by name or number: ./run.sh 7, several: ./run.sh ioc bpp
#   ./run.sh app             the original ApplicationRunner of 2022
#   ./run.sh test            unit + integration tests (mvnw verify)
#   ./run.sh reset           recreate the tables and the demo data
#   ./run.sh stop            stop the database and delete its volume
#
# Needs: Java 11+ and Docker. Maven is downloaded by ./mvnw. DB_PORT=5439 ./run.sh - another port.
set -euo pipefail
cd "$(dirname "$0")"

DB_PORT="${DB_PORT:-5438}"
export DB_PORT
DB_URL="jdbc:postgresql://localhost:${DB_PORT}/spring_database"
JAR=target/spring-course.jar
# Cyrillic in the output (the company descriptions) on consoles with another default charset
JAVA_OPTS=(-Dstdout.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8)
STEPS="ioc context bfpp config profiles properties bpp events jpa"

# Git Bash would rewrite /docker-entrypoint-initdb.d/... into a Windows path - only for docker commands
compose() { MSYS_NO_PATHCONV=1 docker compose "$@"; }

db_up() {
  echo ">>> database: docker compose up (port ${DB_PORT})"
  compose up -d --wait >/dev/null
}

db_reset() {
  echo ">>> database: recreate tables and demo data (db/01_schema.sql, db/02_data.sql)"
  compose exec -T db psql -q -v ON_ERROR_STOP=1 -U postgres -d spring_database \
    -f /docker-entrypoint-initdb.d/01_schema.sql -f /docker-entrypoint-initdb.d/02_data.sql
}

build() {
  echo ">>> build: ./mvnw package"
  ./mvnw -q -B -DskipTests package
}

usage() {
  sed -n '2,11p' "$0" | sed 's/^# \{0,1\}//'
  echo "Steps: ${STEPS} (or 1-9)"
}

mode="${1:-course}"
case "$mode" in
  course)
    db_up; db_reset; build
    java "${JAVA_OPTS[@]}" -jar "$JAR" --spring.datasource.url="$DB_URL"
    ;;
  app)
    db_up; db_reset; build
    java "${JAVA_OPTS[@]}" -Dloader.main=spring.ApplicationRunner -jar "$JAR" --spring.datasource.url="$DB_URL"
    ;;
  test)
    db_up; db_reset
    ./mvnw -B verify -Dspring.datasource.url="$DB_URL"
    ;;
  reset)
    db_up; db_reset
    ;;
  stop)
    compose down -v
    ;;
  help|-h|--help)
    usage
    ;;
  *)
    # one or several steps: names or numbers, checked by CourseRunner itself
    db_up; db_reset; build
    java "${JAVA_OPTS[@]}" -jar "$JAR" "$@" --spring.datasource.url="$DB_URL"
    ;;
esac
