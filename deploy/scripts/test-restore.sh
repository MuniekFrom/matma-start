#!/usr/bin/env bash
set -Eeuo pipefail

if [[ $# -ne 1 ]]; then
    echo "Użycie: $0 /pełna/ścieżka/kopia.sql.gz" >&2
    exit 1
fi

project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
backup_file="$(realpath "$1")"
"$project_dir/scripts/restore.sh" "$backup_file" --verify-only

command -v docker >/dev/null 2>&1 || { echo "Brakuje programu docker." >&2; exit 1; }
command -v openssl >/dev/null 2>&1 || { echo "Brakuje programu openssl." >&2; exit 1; }

test_id="$(date -u +%Y%m%d%H%M%S)-$$"
container_name="matmastart-restore-test-$test_id"
volume_name="matmastart_restore_test_$test_id"
temporary_dir="$(mktemp -d)"
password_file="$temporary_dir/mysql_root_password"
openssl rand -hex 32 > "$password_file"
chmod 600 "$password_file"

cleanup() {
    docker rm -f "$container_name" >/dev/null 2>&1 || true
    docker volume rm "$volume_name" >/dev/null 2>&1 || true
    rm -rf -- "$temporary_dir"
}
trap cleanup EXIT

docker image inspect mysql:8.4 >/dev/null 2>&1 || docker pull mysql:8.4
docker volume create "$volume_name" >/dev/null
docker run -d \
    --name "$container_name" \
    --network none \
    --mount "type=volume,src=$volume_name,dst=/var/lib/mysql" \
    --mount "type=bind,src=$password_file,dst=/run/secrets/test_root_password,readonly" \
    --env MYSQL_ROOT_PASSWORD_FILE=/run/secrets/test_root_password \
    --env MYSQL_DATABASE=matmastart_restore_test \
    mysql:8.4 \
    --character-set-server=utf8mb4 \
    --collation-server=utf8mb4_polish_ci >/dev/null

ready=false
for _ in {1..60}; do
    if docker exec "$container_name" sh -ec \
        'export MYSQL_PWD="$(cat /run/secrets/test_root_password)"; mysqladmin ping --silent -uroot'; then
        ready=true
        break
    fi
    sleep 2
done
[[ "$ready" == "true" ]] || { echo "Testowa baza MySQL nie uruchomiła się." >&2; exit 1; }

gzip -cd "$backup_file" | docker exec -i "$container_name" sh -ec \
    'export MYSQL_PWD="$(cat /run/secrets/test_root_password)"; exec mysql --default-character-set=utf8mb4 -uroot "$MYSQL_DATABASE"'

table_count="$(docker exec "$container_name" sh -ec \
    'export MYSQL_PWD="$(cat /run/secrets/test_root_password)"; mysql -N -s -uroot "$MYSQL_DATABASE" -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE();"')"
[[ "$table_count" =~ ^[1-9][0-9]*$ ]] || {
    echo "Odtworzona baza nie zawiera tabel." >&2
    exit 1
}
docker exec "$container_name" sh -ec \
    'export MYSQL_PWD="$(cat /run/secrets/test_root_password)"; mysql -N -s -uroot "$MYSQL_DATABASE" -e "CHECK TABLE app_users;" | grep -q "OK"'

echo "Kopia została poprawnie odtworzona w odizolowanej bazie testowej i nie zmieniła produkcji."
