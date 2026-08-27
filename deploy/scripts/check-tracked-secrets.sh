#!/usr/bin/env bash
set -Eeuo pipefail

repository_dir="$(git rev-parse --show-toplevel)"
cd "$repository_dir"

failed=false

tracked_env_files="$(git ls-files | grep -E '(^|/)\.env($|\.)' | grep -vE '\.example$' || true)"
if [[ -n "$tracked_env_files" ]]; then
    echo "Git śledzi niedozwolone pliki środowiskowe:" >&2
    printf '%s\n' "$tracked_env_files" >&2
    failed=true
fi

secret_assignment_files="$(git grep -l -I -E '^(DB_PASSWORD|DB_ROOT_PASSWORD|MAIL_PASSWORD|MONITORING_TOKEN|AWS_ACCESS_KEY_ID|AWS_SECRET_ACCESS_KEY|RESTIC_PASSWORD|BACKUP_HEARTBEAT_URL)=' -- . || true)"
if [[ -n "$secret_assignment_files" ]]; then
    echo "Znaleziono przypisania sekretów w śledzonych plikach:" >&2
    printf '%s\n' "$secret_assignment_files" >&2
    failed=true
fi

private_key_files="$(git grep -l -I -E -- '-----BEGIN ([A-Z0-9 ]+ )?PRIVATE KEY-----' -- . \
    ':(exclude)deploy/scripts/check-tracked-secrets.sh' || true)"
if [[ -n "$private_key_files" ]]; then
    echo "Znaleziono klucz prywatny w śledzonych plikach:" >&2
    printf '%s\n' "$private_key_files" >&2
    failed=true
fi

if [[ "$failed" == true ]]; then
    exit 1
fi

echo "Kontrola repozytorium nie wykryła śledzonych sekretów ani prywatnych plików .env."
