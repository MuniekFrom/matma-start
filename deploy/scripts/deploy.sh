#!/usr/bin/env bash
set -Eeuo pipefail

if [[ $# -ne 1 || ! "$1" =~ ^([0-9a-f]{40}|latest)$ ]]; then
    echo "Użycie: $0 <pełny SHA commita albo latest>" >&2
    exit 1
fi

new_tag="$1"
project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$project_dir"

required_files=(server.env release.env secrets/db_password secrets/db_root_password secrets/mail_password secrets/monitoring_token)
for required_file in "${required_files[@]}"; do
    if [[ ! -s "$required_file" ]]; then
        echo "Brakuje wymaganego pliku: $project_dir/$required_file" >&2
        exit 1
    fi
done

runtime_gid="${BACKEND_SECRET_GID:-10001}"
backend_secret_files=(secrets/db_password secrets/mail_password secrets/monitoring_token)
if [[ ! "$runtime_gid" =~ ^[0-9]+$ ]] || (( runtime_gid < 1 )); then
    echo "BACKEND_SECRET_GID musi być dodatnim numerem GID." >&2
    exit 1
fi
if [[ " $(id -G) " != *" $runtime_gid "* ]]; then
    echo "Bieżący użytkownik nie należy do grupy sekretów o GID $runtime_gid. Uruchom ponownie bootstrap jako root i zaloguj się ponownie." >&2
    exit 1
fi
chmod 600 server.env release.env secrets/db_root_password
for optional_secret in \
    secrets/offsite_access_key \
    secrets/offsite_secret_key \
    secrets/offsite_repository_password \
    secrets/backup_heartbeat_url; do
    [[ ! -e "$optional_secret" ]] || chmod 600 "$optional_secret"
done
chgrp "$runtime_gid" secrets "${backend_secret_files[@]}"
chmod 2750 secrets
chmod 640 "${backend_secret_files[@]}"
"$project_dir/scripts/validate-config.sh"
umask 077
exec 9>"$project_dir/.database-maintenance.lock"
chmod 600 "$project_dir/.database-maintenance.lock"
if ! flock -w 1800 9; then
    echo "Inna operacja na bazie nie zakończyła się w ciągu 30 minut." >&2
    exit 1
fi
old_tag="$(sed -n 's/^IMAGE_TAG=//p' release.env | tail -n 1)"
old_tag="${old_tag:-latest}"
compose=(docker compose --env-file server.env --env-file release.env -f compose.yaml)

if [[ -n "$("${compose[@]}" ps -q database)" ]]; then
    BACKUP_LOCK_HELD=1 "$project_dir/scripts/backup.sh"
fi

set_release() {
    local tag="$1"
    printf 'IMAGE_TAG=%s\n' "$tag" > release.env.tmp
    chmod 600 release.env.tmp
    mv release.env.tmp release.env
}

wait_for_health() {
    local service="$1"
    local attempts=36
    local container_id status

    for ((attempt = 1; attempt <= attempts; attempt++)); do
        container_id="$("${compose[@]}" ps -q "$service")"
        if [[ -n "$container_id" ]]; then
            status="$(docker inspect --format '{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' "$container_id")"
            if [[ "$status" == "healthy" || "$status" == "running" ]]; then
                return 0
            fi
            if [[ "$status" == "unhealthy" || "$status" == "exited" || "$status" == "dead" ]]; then
                return 1
            fi
        fi
        sleep 5
    done
    return 1
}

verify_public_endpoint() {
    local host="$1"
    local url="$2"

    for ((attempt = 1; attempt <= 36; attempt++)); do
        if curl --fail --silent --show-error \
            --connect-timeout 5 --max-time 10 \
            --resolve "$host:443:127.0.0.1" "$url" >/dev/null; then
            return 0
        fi
        sleep 5
    done
    return 1
}

rollback() {
    echo "Nowa wersja nie przeszła kontroli. Przywracam $old_tag." >&2
    set_release "$old_tag"
    "${compose[@]}" pull backend frontend
    "${compose[@]}" up -d --remove-orphans database backend frontend
    "${compose[@]}" up -d --force-recreate caddy
}

set_release "$new_tag"
if ! "${compose[@]}" pull backend frontend caddy; then
    rollback
    exit 1
fi

if ! "${compose[@]}" run --rm --no-deps caddy caddy validate --config /etc/caddy/Caddyfile; then
    rollback
    exit 1
fi

if ! "${compose[@]}" up -d --remove-orphans database backend frontend; then
    rollback
    exit 1
fi

for service in database backend frontend; do
    if ! wait_for_health "$service"; then
        "${compose[@]}" logs --tail=100 "$service" >&2 || true
        rollback
        exit 1
    fi
done

if ! "${compose[@]}" up -d --force-recreate caddy || ! wait_for_health caddy; then
    "${compose[@]}" logs --tail=100 caddy >&2 || true
    rollback
    exit 1
fi

if ! verify_public_endpoint matmastart.pl https://matmastart.pl/ \
    || ! verify_public_endpoint api.matmastart.pl https://api.matmastart.pl/actuator/health; then
    echo "Publiczna kontrola HTTPS nie powiodła się." >&2
    rollback
    exit 1
fi

docker image prune -f >/dev/null
echo "Wdrożono wersję $new_tag."
