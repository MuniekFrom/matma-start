#!/usr/bin/env bash
set -Eeuo pipefail

project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
secrets_dir="$project_dir/secrets"
access_key_file="$secrets_dir/offsite_access_key"
secret_key_file="$secrets_dir/offsite_secret_key"
password_file="$secrets_dir/offsite_repository_password"

[[ -f "$project_dir/server.env" ]] || {
    echo "Brakuje $project_dir/server.env." >&2
    exit 1
}
[[ -t 0 ]] || {
    echo "Uruchom skrypt w interaktywnym terminalu." >&2
    exit 1
}

for target in "$access_key_file" "$secret_key_file" "$password_file"; do
    [[ ! -e "$target" ]] || {
        echo "Plik $target już istnieje. Skrypt niczego nie nadpisał." >&2
        exit 1
    }
done

mkdir -p "$secrets_dir"
chmod 2750 "$secrets_dir"
umask 077

read -r -s -p "Access key prywatnego magazynu S3: " access_key
printf '\n'
read -r -s -p "Secret key prywatnego magazynu S3: " secret_key
printf '\n'
read -r -s -p "Nowe hasło szyfrowania kopii (minimum 20 znaków, zapisz je w menedżerze haseł): " repository_password
printf '\n'
read -r -s -p "Powtórz hasło szyfrowania kopii: " repository_password_confirmation
printf '\n'

(( ${#access_key} >= 8 )) || { echo "Access key jest za krótki." >&2; exit 1; }
(( ${#secret_key} >= 16 )) || { echo "Secret key jest za krótki." >&2; exit 1; }
(( ${#repository_password} >= 20 )) || { echo "Hasło szyfrowania jest za krótkie." >&2; exit 1; }
[[ "$repository_password" == "$repository_password_confirmation" ]] || {
    echo "Hasła szyfrowania nie są takie same." >&2
    exit 1
}

staging_dir="$(mktemp -d "$secrets_dir/.offsite.XXXXXX")"
cleanup() {
    rm -rf -- "$staging_dir"
}
trap cleanup EXIT

printf '%s' "$access_key" > "$staging_dir/offsite_access_key"
printf '%s' "$secret_key" > "$staging_dir/offsite_secret_key"
printf '%s' "$repository_password" > "$staging_dir/offsite_repository_password"
chmod 600 "$staging_dir"/*
mv "$staging_dir/offsite_access_key" "$access_key_file"
mv "$staging_dir/offsite_secret_key" "$secret_key_file"
mv "$staging_dir/offsite_repository_password" "$password_file"

unset access_key secret_key repository_password repository_password_confirmation
trap - EXIT
rmdir "$staging_dir"
echo "Zapisano sekrety kopii z uprawnieniami 600. Żadna wartość nie została wyświetlona."
