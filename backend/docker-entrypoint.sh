#!/bin/sh
set -eu

read_secret() {
    variable_name="$1"
    secret_path="$2"

    if [ ! -s "$secret_path" ]; then
        echo "Brakuje wymaganego sekretu: $secret_path" >&2
        exit 1
    fi

    secret_value="$(cat "$secret_path")"
    export "$variable_name=$secret_value"
}

read_secret DB_PASSWORD /run/secrets/db_password
read_secret MAIL_PASSWORD /run/secrets/mail_password
read_secret MONITORING_TOKEN /run/secrets/monitoring_token

exec java -jar /app/app.jar
