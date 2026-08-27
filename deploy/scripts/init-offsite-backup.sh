#!/usr/bin/env bash
set -Eeuo pipefail

project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
source "$project_dir/scripts/offsite-backup-env.sh"
load_offsite_backup_environment "$project_dir"

if restic cat config >/dev/null 2>&1; then
    echo "Repozytorium kopii jest już zainicjalizowane. Sprawdzam jego strukturę."
else
    echo "Inicjalizuję nowe, szyfrowane repozytorium kopii."
    restic init
fi

restic check
echo "Zewnętrzne repozytorium kopii jest gotowe."
