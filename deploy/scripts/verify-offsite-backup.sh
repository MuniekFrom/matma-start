#!/usr/bin/env bash
set -Eeuo pipefail

project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
source "$project_dir/scripts/offsite-backup-env.sh"
load_offsite_backup_environment "$project_dir"

temporary_dir="$(mktemp -d)"
cleanup() {
    rm -rf -- "$temporary_dir"
}
trap cleanup EXIT

restic check
restic restore latest --tag matmastart-db --target "$temporary_dir"
mapfile -t restored_backups < <(find "$temporary_dir" -type f -name 'matmastart-*.sql.gz')
[[ ${#restored_backups[@]} -eq 1 ]] || {
    echo "W najnowszej migawce nie znaleziono dokładnie jednej kopii SQL." >&2
    exit 1
}

"$project_dir/scripts/test-restore.sh" "${restored_backups[0]}"
echo "Najnowsza kopia została pobrana z magazynu zewnętrznego i przeszła pełny test odtworzenia."
