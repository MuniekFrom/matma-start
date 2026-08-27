#!/usr/bin/env bash
set -Eeuo pipefail

project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$project_dir"

fail() {
    echo "Błędna konfiguracja produkcyjna: $1" >&2
    exit 1
}

[[ -f server.env ]] || fail "brakuje $project_dir/server.env"
[[ -f release.env ]] || fail "brakuje $project_dir/release.env"
[[ "$(stat -c '%a' server.env)" == "600" ]] || fail "server.env musi mieć uprawnienia 600"
[[ "$(stat -c '%a' release.env)" == "600" ]] || fail "release.env musi mieć uprawnienia 600"
runtime_gid="${BACKEND_SECRET_GID:-10001}"
[[ "$runtime_gid" =~ ^[0-9]+$ ]] && (( runtime_gid >= 1 )) \
    || fail "BACKEND_SECRET_GID musi być dodatnim numerem GID"
[[ -d secrets && "$(stat -c '%a' secrets)" == "2750" ]] || fail "katalog secrets musi mieć uprawnienia 2750"
[[ "$(stat -c '%g' secrets)" == "$runtime_gid" ]] || fail "katalog secrets musi należeć do grupy o GID $runtime_gid"

if grep -Eq '^(DB_PASSWORD|DB_ROOT_PASSWORD|MAIL_PASSWORD|MONITORING_TOKEN|AWS_ACCESS_KEY_ID|AWS_SECRET_ACCESS_KEY|RESTIC_PASSWORD|BACKUP_HEARTBEAT_URL)=' server.env; then
    fail "sekrety nie mogą znajdować się w server.env"
fi

required_variables=(
    BACKEND_IMAGE FRONTEND_IMAGE APP_FRONTEND_URL NEXT_PUBLIC_SITE_URL NEXT_PUBLIC_API_URL ACME_EMAIL
    DB_NAME DB_USERNAME MAIL_HOST MAIL_PORT MAIL_USERNAME MAIL_FROM MAIL_HEALTH_ENABLED
    MAIL_CONNECTION_TIMEOUT MAIL_READ_TIMEOUT MAIL_WRITE_TIMEOUT SESSION_TIMEOUT ADMIN_MAX_SESSIONS
    RATE_LIMIT_REGISTRATION_IP_MAX RATE_LIMIT_REGISTRATION_ACCOUNT_MAX RATE_LIMIT_REGISTRATION_WINDOW
    RATE_LIMIT_PASSWORD_RESET_IP_MAX RATE_LIMIT_PASSWORD_RESET_ACCOUNT_MAX RATE_LIMIT_PASSWORD_RESET_WINDOW
    RATE_LIMIT_VERIFICATION_RESEND_IP_MAX RATE_LIMIT_VERIFICATION_RESEND_ACCOUNT_MAX RATE_LIMIT_VERIFICATION_RESEND_WINDOW
    RATE_LIMIT_ADMIN_CODE_ISSUE_IP_MAX RATE_LIMIT_ADMIN_CODE_ISSUE_ACCOUNT_MAX RATE_LIMIT_ADMIN_CODE_ISSUE_WINDOW
    RATE_LIMIT_ADMIN_CODE_VERIFY_IP_MAX RATE_LIMIT_ADMIN_CODE_VERIFY_ACCOUNT_MAX RATE_LIMIT_ADMIN_CODE_VERIFY_WINDOW
    RATE_LIMIT_ANSWER_CHECK_IP_MAX RATE_LIMIT_ANSWER_CHECK_ACCOUNT_MAX RATE_LIMIT_ANSWER_CHECK_WINDOW
    SECURITY_CLEANUP_DELAY SECURITY_CLEANUP_INITIAL_DELAY LOGIN_ATTEMPT_RETENTION REQUEST_LIMIT_RETENTION
    UNVERIFIED_ACCOUNT_RETENTION PASSWORD_RESET_CORE_POOL_SIZE PASSWORD_RESET_MAX_POOL_SIZE
    PASSWORD_RESET_QUEUE_CAPACITY BACKEND_MEMORY_LIMIT BACKEND_CPU_LIMIT FRONTEND_MEMORY_LIMIT FRONTEND_CPU_LIMIT
    OFFSITE_BACKUP_ENABLED OFFSITE_BACKUP_REPOSITORY OFFSITE_BACKUP_REGION OFFSITE_BACKUP_KEEP_DAILY
    OFFSITE_BACKUP_KEEP_WEEKLY OFFSITE_BACKUP_KEEP_MONTHLY BACKUP_HEARTBEAT_ENABLED
)

get_env_value() {
    local name="$1"
    local matches
    mapfile -t matches < <(sed -n "s/^${name}=//p" server.env)
    (( ${#matches[@]} == 1 )) || fail "zmienna $name musi występować dokładnie raz"
    [[ -n "${matches[0]}" ]] || fail "zmienna $name nie może być pusta"
    printf '%s' "${matches[0]}"
}

for variable_name in "${required_variables[@]}"; do
    value="$(get_env_value "$variable_name")"
    if [[ "$value" == *'UZUPEŁNIJ'* || "$value" == *'CHANGE_ME'* || "$value" == *'<'* || "$value" == *'>'* ]]; then
        fail "zmienna $variable_name nadal zawiera wartość przykładową"
    fi
done

[[ "$(get_env_value APP_FRONTEND_URL)" == "https://matmastart.pl" ]] \
    || fail "APP_FRONTEND_URL musi mieć wartość https://matmastart.pl"
[[ "$(get_env_value NEXT_PUBLIC_SITE_URL)" == "https://matmastart.pl" ]] \
    || fail "NEXT_PUBLIC_SITE_URL musi mieć wartość https://matmastart.pl"
[[ "$(get_env_value NEXT_PUBLIC_API_URL)" == "https://api.matmastart.pl" ]] \
    || fail "NEXT_PUBLIC_API_URL musi mieć wartość https://api.matmastart.pl"

offsite_enabled="$(get_env_value OFFSITE_BACKUP_ENABLED)"
heartbeat_enabled="$(get_env_value BACKUP_HEARTBEAT_ENABLED)"
[[ "$offsite_enabled" == "true" || "$offsite_enabled" == "false" ]] \
    || fail "OFFSITE_BACKUP_ENABLED musi mieć wartość true albo false"
[[ "$heartbeat_enabled" == "true" || "$heartbeat_enabled" == "false" ]] \
    || fail "BACKUP_HEARTBEAT_ENABLED musi mieć wartość true albo false"

if [[ "$offsite_enabled" == "true" ]]; then
    [[ "$(get_env_value OFFSITE_BACKUP_REPOSITORY)" == s3:https://* ]] \
        || fail "OFFSITE_BACKUP_REPOSITORY musi wskazywać magazyn S3 przez HTTPS"
    [[ "$(get_env_value OFFSITE_BACKUP_REGION)" != "disabled" ]] \
        || fail "ustaw prawdziwy OFFSITE_BACKUP_REGION"
    command -v restic >/dev/null 2>&1 || fail "brakuje programu restic"

    for retention_name in OFFSITE_BACKUP_KEEP_DAILY OFFSITE_BACKUP_KEEP_WEEKLY OFFSITE_BACKUP_KEEP_MONTHLY; do
        retention_value="$(get_env_value "$retention_name")"
        [[ "$retention_value" =~ ^[1-9][0-9]*$ ]] \
            || fail "$retention_name musi być dodatnią liczbą całkowitą"
    done

    offsite_secret_names=(offsite_access_key offsite_secret_key offsite_repository_password)
    offsite_minimum_lengths=(8 16 20)
    for index in "${!offsite_secret_names[@]}"; do
        offsite_secret_path="$project_dir/secrets/${offsite_secret_names[$index]}"
        [[ -s "$offsite_secret_path" ]] || fail "brakuje sekretu $offsite_secret_path"
        [[ "$(stat -c '%a' "$offsite_secret_path")" == "600" ]] \
            || fail "$offsite_secret_path musi mieć uprawnienia 600"
        (( $(wc -c < "$offsite_secret_path") >= offsite_minimum_lengths[index] )) \
            || fail "sekret ${offsite_secret_names[$index]} jest za krótki"
        (( $(wc -l < "$offsite_secret_path") <= 1 )) \
            || fail "sekret ${offsite_secret_names[$index]} musi mieścić się w jednej linii"
    done
fi

if [[ "$heartbeat_enabled" == "true" ]]; then
    [[ "$offsite_enabled" == "true" ]] \
        || fail "heartbeat kopii wymaga włączonej kopii poza VPS-em"
    heartbeat_path="$project_dir/secrets/backup_heartbeat_url"
    [[ -s "$heartbeat_path" && "$(stat -c '%a' "$heartbeat_path")" == "600" ]] \
        || fail "$heartbeat_path musi istnieć i mieć uprawnienia 600"
    [[ "$(<"$heartbeat_path")" == https://* ]] \
        || fail "backup_heartbeat_url musi używać HTTPS"
fi

release_tag="$(sed -n 's/^IMAGE_TAG=//p' release.env | tail -n 1)"
[[ "$release_tag" =~ ^([0-9a-f]{40}|latest)$ ]] || fail "IMAGE_TAG musi być pełnym SHA commita albo latest"

secret_names=(db_password db_root_password mail_password monitoring_token)
minimum_lengths=(32 32 16 32)
expected_modes=(640 600 640 640)
for index in "${!secret_names[@]}"; do
    secret_path="$project_dir/secrets/${secret_names[$index]}"
    [[ -f "$secret_path" && -s "$secret_path" ]] || fail "brakuje sekretu $secret_path"
    [[ "$(stat -c '%a' "$secret_path")" == "${expected_modes[$index]}" ]] \
        || fail "$secret_path musi mieć uprawnienia ${expected_modes[$index]}"
    if [[ "${expected_modes[$index]}" == "640" ]]; then
        [[ "$(stat -c '%g' "$secret_path")" == "$runtime_gid" ]] \
            || fail "$secret_path musi należeć do grupy o GID $runtime_gid"
    fi
    (( $(wc -c < "$secret_path") >= minimum_lengths[index] )) \
        || fail "sekret ${secret_names[$index]} jest za krótki"
    (( $(wc -l < "$secret_path") <= 1 )) || fail "sekret ${secret_names[$index]} musi mieścić się w jednej linii"
done

cmp -s secrets/db_password secrets/db_root_password \
    && fail "hasło aplikacji i hasło root MySQL muszą być różne"

compose=(docker compose --env-file server.env --env-file release.env -f compose.yaml)
"${compose[@]}" config --quiet
echo "Konfiguracja produkcyjna jest kompletna; żaden sekret nie został wyświetlony."
