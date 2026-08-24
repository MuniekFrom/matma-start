#!/usr/bin/env bash
set -Eeuo pipefail

if [[ $# -ne 2 || "$2" != "--confirm-restore" ]]; then
    echo "Użycie: $0 /pełna/ścieżka/kopia.sql.gz --confirm-restore" >&2
    exit 1
fi

backup_file="$(realpath "$1")"
if [[ ! -f "$backup_file" || "$backup_file" != *.sql.gz ]]; then
    echo "Nie znaleziono poprawnej kopii .sql.gz." >&2
    exit 1
fi

project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$project_dir"
compose=(docker compose --env-file server.env --env-file release.env -f compose.yaml)

"$project_dir/scripts/backup.sh"
"${compose[@]}" stop backend
if ! gzip -cd "$backup_file" | "${compose[@]}" exec -T database sh -ec \
    'exec mysql -uroot --password="$(cat /run/secrets/db_root_password)" "$MYSQL_DATABASE"'; then
    "${compose[@]}" start backend
    echo "Odtworzenie bazy nie powiodło się." >&2
    exit 1
fi
"${compose[@]}" start backend
echo "Baza została odtworzona z: $backup_file"
