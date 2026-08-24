#!/usr/bin/env bash
set -Eeuo pipefail

project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$project_dir"

if [[ ! -f server.env || ! -f release.env ]]; then
    echo "Brakuje server.env lub release.env." >&2
    exit 1
fi

compose=(docker compose --env-file server.env --env-file release.env -f compose.yaml)
database_id="$("${compose[@]}" ps -q database)"
if [[ -z "$database_id" ]]; then
    echo "Baza nie jest uruchomiona — pomijam kopię."
    exit 0
fi

backup_dir="$project_dir/backups"
mkdir -p "$backup_dir"
chmod 700 "$backup_dir"
timestamp="$(date -u +%Y%m%dT%H%M%SZ)"
temporary_file="$backup_dir/matmastart-$timestamp.sql.gz.partial"
final_file="$backup_dir/matmastart-$timestamp.sql.gz"
umask 077

"${compose[@]}" exec -T database sh -ec \
    'exec mysqldump --single-transaction --routines --triggers --set-gtid-purged=OFF -uroot --password="$(cat /run/secrets/db_root_password)" "$MYSQL_DATABASE"' \
    | gzip -9 > "$temporary_file"

test -s "$temporary_file"
mv "$temporary_file" "$final_file"
find "$backup_dir" -maxdepth 1 -type f -name 'matmastart-*.sql.gz' -mtime +14 -delete
echo "Utworzono kopię: $final_file"
