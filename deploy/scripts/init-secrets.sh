#!/usr/bin/env bash
set -Eeuo pipefail

project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
secrets_dir="$project_dir/secrets"
secret_names=(db_password db_root_password mail_password monitoring_token)
backend_secret_paths=(
    "$secrets_dir/db_password"
    "$secrets_dir/mail_password"
    "$secrets_dir/monitoring_token"
)
runtime_gid="${BACKEND_SECRET_GID:-10001}"

if ! command -v openssl >/dev/null 2>&1; then
    echo "Brakuje programu openssl." >&2
    exit 1
fi

mkdir -p "$secrets_dir"
if [[ ! "$runtime_gid" =~ ^[0-9]+$ ]] || (( runtime_gid < 1 )); then
    echo "BACKEND_SECRET_GID musi być dodatnim numerem GID." >&2
    exit 1
fi
if [[ " $(id -G) " != *" $runtime_gid "* ]]; then
    echo "Bieżący użytkownik nie należy do grupy sekretów o GID $runtime_gid. Uruchom ponownie bootstrap jako root i zaloguj się ponownie." >&2
    exit 1
fi
chgrp "$runtime_gid" "$secrets_dir"
chmod 2750 "$secrets_dir"
umask 077

for secret_name in "${secret_names[@]}"; do
    if [[ -e "$secrets_dir/$secret_name" ]]; then
        echo "Plik $secrets_dir/$secret_name już istnieje. Nie nadpisano żadnego sekretu." >&2
        exit 1
    fi
done

if [[ ! -t 0 ]]; then
    echo "Uruchom skrypt w interaktywnym terminalu, aby bezpiecznie wpisać hasło SMTP." >&2
    exit 1
fi

read -r -s -p "Hasło aplikacji Gmail (znaki mogą być podane ze spacjami): " mail_password
printf '\n'
mail_password="${mail_password//[[:space:]]/}"
if (( ${#mail_password} < 16 )); then
    echo "Hasło aplikacji Gmail jest za krótkie." >&2
    exit 1
fi

db_password="$(openssl rand -hex 32)"
db_root_password="$(openssl rand -hex 32)"
monitoring_token="$(openssl rand -hex 32)"
staging_dir="$(mktemp -d "$secrets_dir/.init.XXXXXX")"
cleanup_staging() {
    local staged_name
    for staged_name in "${secret_names[@]}"; do
        rm -f -- "$staging_dir/$staged_name"
    done
    rmdir "$staging_dir" 2>/dev/null || true
}
trap cleanup_staging EXIT

write_secret() {
    local name="$1"
    local value="$2"
    local path="$staging_dir/$name"

    install -m 0600 /dev/null "$path"
    printf '%s' "$value" > "$path"
}

write_secret db_password "$db_password"
write_secret db_root_password "$db_root_password"
write_secret mail_password "$mail_password"
write_secret monitoring_token "$monitoring_token"

for secret_name in "${secret_names[@]}"; do
    mv "$staging_dir/$secret_name" "$secrets_dir/$secret_name"
done

chgrp "$runtime_gid" "${backend_secret_paths[@]}"
chmod 0640 "${backend_secret_paths[@]}"
chmod 0600 "$secrets_dir/db_root_password"

unset db_password db_root_password mail_password monitoring_token
trap - EXIT
rmdir "$staging_dir"
echo "Utworzono cztery pliki sekretów. Backend ma dostęp tylko do trzech wymaganych plików przez grupę $runtime_gid; wartości nie zostały wyświetlone."
