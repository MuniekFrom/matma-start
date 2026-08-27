#!/usr/bin/env bash
set -Eeuo pipefail

if [[ "${EUID:-$(id -u)}" -ne 0 ]]; then
    echo "Uruchom skrypt jako root: sudo SSH_PORT=22 ./bootstrap-ubuntu.sh" >&2
    exit 1
fi

if [[ ! -r /etc/os-release ]]; then
    echo "Nie udało się rozpoznać systemu." >&2
    exit 1
fi
. /etc/os-release
if [[ "${ID:-}" != "ubuntu" ]]; then
    echo "Ten skrypt obsługuje Ubuntu Server." >&2
    exit 1
fi

ssh_port="${SSH_PORT:-22}"
if [[ ! "$ssh_port" =~ ^[0-9]{1,5}$ ]] || ((ssh_port < 1 || ssh_port > 65535)); then
    echo "SSH_PORT musi być poprawnym numerem portu." >&2
    exit 1
fi

deploy_user="matmastart"
runtime_group="matmastart-runtime"
runtime_gid="10001"
target_dir="/srv/matma-start"
source_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

apt-get update
apt-get install -y ca-certificates curl fail2ban gnupg openssl restic ufw unattended-upgrades util-linux
install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg | gpg --dearmor --yes -o /etc/apt/keyrings/docker.gpg
chmod a+r /etc/apt/keyrings/docker.gpg
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] https://download.docker.com/linux/ubuntu ${VERSION_CODENAME} stable" \
    > /etc/apt/sources.list.d/docker.list
apt-get update
apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
systemctl enable --now docker
systemctl enable --now unattended-upgrades.service

install -d -m 0755 /etc/fail2ban/jail.d
printf '%s\n' \
    '[sshd]' \
    'enabled = true' \
    "port = $ssh_port" \
    'backend = systemd' \
    'maxretry = 5' \
    'findtime = 10m' \
    'bantime = 1h' \
    > /etc/fail2ban/jail.d/matma-start-sshd.local
systemctl enable --now fail2ban.service
systemctl restart fail2ban.service

if ! id "$deploy_user" >/dev/null 2>&1; then
    useradd --create-home --shell /bin/bash "$deploy_user"
fi

existing_runtime_group="$(getent group "$runtime_gid" | cut -d: -f1 || true)"
if [[ -z "$existing_runtime_group" ]]; then
    if getent group "$runtime_group" >/dev/null 2>&1; then
        echo "Grupa $runtime_group istnieje, ale nie ma wymaganego GID $runtime_gid." >&2
        exit 1
    fi
    groupadd --gid "$runtime_gid" "$runtime_group"
    existing_runtime_group="$runtime_group"
fi
usermod -aG "docker,$existing_runtime_group" "$deploy_user"

install -d -m 0750 -o "$deploy_user" -g "$deploy_user" "$target_dir"
install -d -m 2750 -o "$deploy_user" -g "$existing_runtime_group" "$target_dir/secrets"
install -d -m 0700 -o "$deploy_user" -g "$deploy_user" "$target_dir/backups"
install -d -m 0750 -o "$deploy_user" -g "$deploy_user" "$target_dir/scripts"
install -m 0644 -o "$deploy_user" -g "$deploy_user" "$source_dir/compose.yaml" "$target_dir/compose.yaml"
install -m 0644 -o "$deploy_user" -g "$deploy_user" "$source_dir/Caddyfile" "$target_dir/Caddyfile"
install -m 0750 -o "$deploy_user" -g "$deploy_user" "$source_dir/scripts/deploy.sh" "$target_dir/scripts/deploy.sh"
install -m 0750 -o "$deploy_user" -g "$deploy_user" "$source_dir/scripts/backup.sh" "$target_dir/scripts/backup.sh"
install -m 0750 -o "$deploy_user" -g "$deploy_user" "$source_dir/scripts/restore.sh" "$target_dir/scripts/restore.sh"
install -m 0750 -o "$deploy_user" -g "$deploy_user" "$source_dir/scripts/init-secrets.sh" "$target_dir/scripts/init-secrets.sh"
install -m 0750 -o "$deploy_user" -g "$deploy_user" "$source_dir/scripts/validate-config.sh" "$target_dir/scripts/validate-config.sh"
install -m 0750 -o "$deploy_user" -g "$deploy_user" "$source_dir/scripts/offsite-backup-env.sh" "$target_dir/scripts/offsite-backup-env.sh"
install -m 0750 -o "$deploy_user" -g "$deploy_user" "$source_dir/scripts/configure-offsite-backup.sh" "$target_dir/scripts/configure-offsite-backup.sh"
install -m 0750 -o "$deploy_user" -g "$deploy_user" "$source_dir/scripts/configure-backup-heartbeat.sh" "$target_dir/scripts/configure-backup-heartbeat.sh"
install -m 0750 -o "$deploy_user" -g "$deploy_user" "$source_dir/scripts/init-offsite-backup.sh" "$target_dir/scripts/init-offsite-backup.sh"
install -m 0750 -o "$deploy_user" -g "$deploy_user" "$source_dir/scripts/verify-offsite-backup.sh" "$target_dir/scripts/verify-offsite-backup.sh"
install -m 0750 -o "$deploy_user" -g "$deploy_user" "$source_dir/scripts/test-restore.sh" "$target_dir/scripts/test-restore.sh"
install -m 0644 "$source_dir/systemd/matma-start.service" /etc/systemd/system/matma-start.service
install -m 0644 "$source_dir/systemd/matma-start-backup.service" /etc/systemd/system/matma-start-backup.service
install -m 0644 "$source_dir/systemd/matma-start-backup.timer" /etc/systemd/system/matma-start-backup.timer

if [[ ! -e "$target_dir/server.env" ]]; then
    install -m 0600 -o "$deploy_user" -g "$deploy_user" "$source_dir/server.env.example" "$target_dir/server.env.example"
fi
if [[ ! -e "$target_dir/release.env" ]]; then
    printf 'IMAGE_TAG=latest\n' > "$target_dir/release.env"
    chown "$deploy_user:$deploy_user" "$target_dir/release.env"
    chmod 600 "$target_dir/release.env"
fi

ufw default deny incoming
ufw default allow outgoing
ufw allow "$ssh_port/tcp" comment 'SSH'
ufw allow 80/tcp comment 'HTTP'
ufw allow 443/tcp comment 'HTTPS'
ufw allow 443/udp comment 'HTTP3'
ufw --force enable

systemctl daemon-reload
systemctl enable matma-start.service
systemctl enable --now matma-start-backup.timer

echo "Serwer przygotowany. Uzupełnij server.env i pliki w secrets/, zaloguj serwer do GHCR, a następnie uruchom pierwsze wdrożenie."
