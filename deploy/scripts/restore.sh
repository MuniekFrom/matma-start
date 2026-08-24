#!/usr/bin/env bash
set -Eeuo pipefail

if [[ $# -ne 2 || ( "$2" != "--verify-only" && "$2" != "--confirm-restore" ) ]]; then
    echo "Użycie: $0 /pełna/ścieżka/kopia.sql.gz <--verify-only|--confirm-restore>" >&2
    exit 1
fi

backup_file="$(realpath "$1")"
if [[ ! -f "$backup_file" || "$backup_file" != *.sql.gz ]]; then
    echo "Nie znaleziono poprawnej kopii .sql.gz." >&2
    exit 1
fi

verify_backup() {
    local file="$1"
    local checksum_file="$file.sha256"
    local directory filename

    [[ -f "$checksum_file" ]] || {
        echo "Brakuje sumy kontrolnej: $checksum_file" >&2
        return 1
    }
    directory="$(dirname "$file")"
    filename="$(basename "$file")"
    (cd "$directory" && sha256sum -c --status "$filename.sha256") || {
        echo "Suma kontrolna kopii jest nieprawidłowa." >&2
        return 1
    }
    gzip -t "$file" || {
        echo "Archiwum gzip jest uszkodzone." >&2
        return 1
    }
}

verify_backup "$backup_file"
if [[ "$2" == "--verify-only" ]]; then
    echo "Kopia i jej suma kontrolna są poprawne: $backup_file"
    exit 0
fi

project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$project_dir"
umask 077
"$project_dir/scripts/validate-config.sh"
exec 9>"$project_dir/.database-maintenance.lock"
chmod 600 "$project_dir/.database-maintenance.lock"
if ! flock -w 1800 9; then
    echo "Inna operacja na bazie nie zakończyła się w ciągu 30 minut." >&2
    exit 1
fi

compose=(docker compose --env-file server.env --env-file release.env -f compose.yaml)
[[ -n "$("${compose[@]}" ps -q database)" ]] || {
    echo "Baza nie jest uruchomiona." >&2
    exit 1
}

import_backup() {
    local file="$1"
    gzip -cd "$file" | "${compose[@]}" exec -T database sh -ec \
        'export MYSQL_PWD="$(cat /run/secrets/db_root_password)"; exec mysql --default-character-set=utf8mb4 -uroot "$MYSQL_DATABASE"'
}

wait_for_backend() {
    local container_id status
    for ((attempt = 1; attempt <= 36; attempt++)); do
        container_id="$("${compose[@]}" ps -q backend)"
        if [[ -n "$container_id" ]]; then
            status="$(docker inspect --format '{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' "$container_id")"
            [[ "$status" == "healthy" ]] && return 0
            [[ "$status" == "unhealthy" || "$status" == "exited" || "$status" == "dead" ]] && return 1
        fi
        sleep 5
    done
    return 1
}

restore_safety_backup() {
    echo "Przywracam automatyczną kopię bezpieczeństwa: $safety_backup" >&2
    "${compose[@]}" stop backend >/dev/null 2>&1 || true
    if ! import_backup "$safety_backup"; then
        echo "KRYTYCZNE: nie udało się przywrócić kopii bezpieczeństwa. Backend pozostaje zatrzymany." >&2
        return 1
    fi
    if ! "${compose[@]}" start backend || ! wait_for_backend; then
        "${compose[@]}" stop backend >/dev/null 2>&1 || true
        echo "KRYTYCZNE: kopia bezpieczeństwa została wczytana, ale backend nie przeszedł kontroli i pozostaje zatrzymany." >&2
        return 1
    fi
    echo "Przywrócono stan sprzed nieudanej operacji." >&2
}

if ! safety_backup="$(BACKUP_LOCK_HELD=1 "$project_dir/scripts/backup.sh")"; then
    echo "Nie udało się wykonać obowiązkowej kopii bezpieczeństwa przed odtworzeniem." >&2
    exit 1
fi
verify_backup "$safety_backup"

"${compose[@]}" stop backend
if ! import_backup "$backup_file"; then
    echo "Odtworzenie wybranej kopii nie powiodło się." >&2
    restore_safety_backup || true
    exit 1
fi

if ! "${compose[@]}" start backend || ! wait_for_backend; then
    echo "Po odtworzeniu backend nie przeszedł kontroli zdrowia." >&2
    restore_safety_backup || true
    exit 1
fi

echo "Baza została odtworzona z: $backup_file"
