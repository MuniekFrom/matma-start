#!/usr/bin/env bash

get_server_env_value() {
    local project_dir="$1"
    local name="$2"
    local matches
    mapfile -t matches < <(sed -n "s/^${name}=//p" "$project_dir/server.env")
    [[ ${#matches[@]} -eq 1 && -n "${matches[0]}" ]] || {
        echo "Brakuje jednoznacznej wartości $name w server.env." >&2
        return 1
    }
    printf '%s' "${matches[0]}"
}

load_offsite_backup_environment() {
    local project_dir="$1"
    local enabled repository region secret_name secret_path

    enabled="$(get_server_env_value "$project_dir" OFFSITE_BACKUP_ENABLED)"
    [[ "$enabled" == "true" ]] || {
        echo "Kopia poza VPS-em nie jest włączona." >&2
        return 1
    }
    command -v restic >/dev/null 2>&1 || {
        echo "Brakuje programu restic. Uruchom ponownie bootstrap serwera." >&2
        return 1
    }

    repository="$(get_server_env_value "$project_dir" OFFSITE_BACKUP_REPOSITORY)"
    region="$(get_server_env_value "$project_dir" OFFSITE_BACKUP_REGION)"
    [[ "$repository" == s3:https://* ]] || {
        echo "OFFSITE_BACKUP_REPOSITORY musi wskazywać prywatny magazyn S3 przez HTTPS." >&2
        return 1
    }
    [[ "$region" != "disabled" ]] || {
        echo "Ustaw prawdziwy region OFFSITE_BACKUP_REGION." >&2
        return 1
    }

    for secret_name in offsite_access_key offsite_secret_key offsite_repository_password; do
        secret_path="$project_dir/secrets/$secret_name"
        [[ -s "$secret_path" && "$(stat -c '%a' "$secret_path")" == "600" ]] || {
            echo "Brakuje bezpiecznego pliku $secret_path z uprawnieniami 600." >&2
            return 1
        }
    done

    export RESTIC_REPOSITORY="$repository"
    export RESTIC_PASSWORD_FILE="$project_dir/secrets/offsite_repository_password"
    export AWS_ACCESS_KEY_ID="$(<"$project_dir/secrets/offsite_access_key")"
    export AWS_SECRET_ACCESS_KEY="$(<"$project_dir/secrets/offsite_secret_key")"
    export AWS_DEFAULT_REGION="$region"
    export RESTIC_CACHE_DIR="$project_dir/.restic-cache"
    mkdir -p "$RESTIC_CACHE_DIR"
    chmod 700 "$RESTIC_CACHE_DIR"
}
