#!/usr/bin/env bash
set -Eeuo pipefail

project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$project_dir"
umask 077

if [[ ! -f server.env || ! -f release.env ]]; then
    echo "Brakuje server.env lub release.env." >&2
    exit 1
fi

if [[ "${BACKUP_LOCK_HELD:-0}" != "1" ]]; then
    exec 9>"$project_dir/.database-maintenance.lock"
    chmod 600 "$project_dir/.database-maintenance.lock"
    if ! flock -w 1800 9; then
        echo "Inna operacja na bazie nie zakończyła się w ciągu 30 minut." >&2
        exit 1
    fi
fi

compose=(docker compose --env-file server.env --env-file release.env -f compose.yaml)
database_id="$("${compose[@]}" ps -q database)"
if [[ -z "$database_id" ]]; then
    echo "Baza nie jest uruchomiona — kopia nie została wykonana." >&2
    exit 1
fi

backup_dir="$project_dir/backups"
mkdir -p "$backup_dir"
chmod 700 "$backup_dir"
available_kb="$(df -Pk "$backup_dir" | awk 'END {print $4}')"
if [[ ! "$available_kb" =~ ^[0-9]+$ ]] || (( available_kb < 524288 )); then
    echo "Za mało wolnego miejsca na bezpieczne wykonanie kopii (wymagane minimum 512 MB)." >&2
    exit 1
fi

timestamp="$(date -u +%Y%m%dT%H%M%S.%NZ)"
temporary_file="$backup_dir/matmastart-$timestamp.sql.gz.partial"
final_file="$backup_dir/matmastart-$timestamp.sql.gz"
checksum_temporary="$final_file.sha256.partial"
checksum_file="$final_file.sha256"

cleanup_partial() {
    rm -f -- "$temporary_file" "$checksum_temporary"
}
trap cleanup_partial EXIT

"${compose[@]}" exec -T database sh -ec \
    'export MYSQL_PWD="$(cat /run/secrets/db_root_password)"; exec mysqldump --single-transaction --routines --triggers --events --hex-blob --default-character-set=utf8mb4 --set-gtid-purged=OFF --no-tablespaces -uroot "$MYSQL_DATABASE"' \
    | gzip -9 > "$temporary_file"

test -s "$temporary_file"
gzip -t "$temporary_file"
digest="$(sha256sum "$temporary_file" | awk '{print $1}')"
printf '%s  %s\n' "$digest" "$(basename "$final_file")" > "$checksum_temporary"
mv "$temporary_file" "$final_file"
mv "$checksum_temporary" "$checksum_file"
trap - EXIT

offsite_enabled="$(sed -n 's/^OFFSITE_BACKUP_ENABLED=//p' server.env)"
if [[ "$offsite_enabled" == "true" ]]; then
    source "$project_dir/scripts/offsite-backup-env.sh"
    load_offsite_backup_environment "$project_dir"
    keep_daily="$(get_server_env_value "$project_dir" OFFSITE_BACKUP_KEEP_DAILY)"
    keep_weekly="$(get_server_env_value "$project_dir" OFFSITE_BACKUP_KEEP_WEEKLY)"
    keep_monthly="$(get_server_env_value "$project_dir" OFFSITE_BACKUP_KEEP_MONTHLY)"

    restic backup --tag matmastart-db "$final_file" "$checksum_file" >&2
    restic forget --tag matmastart-db \
        --keep-daily "$keep_daily" \
        --keep-weekly "$keep_weekly" \
        --keep-monthly "$keep_monthly" \
        --prune >&2

    heartbeat_enabled="$(get_server_env_value "$project_dir" BACKUP_HEARTBEAT_ENABLED)"
    if [[ "$heartbeat_enabled" == "true" ]]; then
        heartbeat_file="$project_dir/secrets/backup_heartbeat_url"
        curl --fail --silent --show-error \
            --connect-timeout 10 --max-time 30 --retry 3 --retry-delay 5 \
            "$(<"$heartbeat_file")" >/dev/null
    fi
fi

find "$backup_dir" -maxdepth 1 -type f -name 'matmastart-*.sql.gz' -mtime +14 -delete
find "$backup_dir" -maxdepth 1 -type f -name 'matmastart-*.sql.gz.sha256' -mtime +14 -delete
echo "$final_file"
