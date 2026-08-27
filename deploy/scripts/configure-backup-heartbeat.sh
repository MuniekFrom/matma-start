#!/usr/bin/env bash
set -Eeuo pipefail

project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
heartbeat_file="$project_dir/secrets/backup_heartbeat_url"

[[ -t 0 ]] || { echo "Uruchom skrypt w interaktywnym terminalu." >&2; exit 1; }
[[ ! -e "$heartbeat_file" ]] || {
    echo "Plik $heartbeat_file już istnieje. Nie został nadpisany." >&2
    exit 1
}

read -r -s -p "Prywatny URL monitora heartbeat dla codziennej kopii: " heartbeat_url
printf '\n'
[[ "$heartbeat_url" == https://* ]] || {
    echo "Heartbeat musi używać HTTPS." >&2
    exit 1
}

umask 077
printf '%s' "$heartbeat_url" > "$heartbeat_file"
chmod 600 "$heartbeat_file"
unset heartbeat_url
echo "Zapisano prywatny URL heartbeat z uprawnieniami 600. Wartość nie została wyświetlona."
