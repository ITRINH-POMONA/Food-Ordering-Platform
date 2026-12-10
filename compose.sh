#!/usr/bin/env bash
# Runs the compose command that this machine has: Docker or Podman.
# Usage is the same as "docker compose", for example:
#   ./compose.sh up --build
#   ./compose.sh -f docker-compose.yml -f docker-compose.test.yml up -d --build
#   ./compose.sh down -v
set -euo pipefail
cd "$(dirname "$0")"

if [ ! -f .env ]; then
  cp .env.example .env
  echo "Created .env from .env.example (edit the passwords if you like)."
fi

# Add any setting that .env.example gained since .env was created.
while IFS= read -r line; do
  case "$line" in ''|'#'*) continue ;; esac
  key="${line%%=*}"
  if ! grep -q "^${key}=" .env; then
    echo "$line" >> .env
    echo "Added ${key} to .env from .env.example."
  fi
done < .env.example

# Podman's API socket, used when Docker Compose drives Podman.
use_podman_socket() {
  systemctl --user enable --now podman.socket >/dev/null 2>&1 || true
  export DOCKER_HOST="unix://${XDG_RUNTIME_DIR:-/run/user/$(id -u)}/podman/podman.sock"
}

has() { command -v "$1" >/dev/null 2>&1; }

if has docker && docker compose version >/dev/null 2>&1; then
  exec docker compose "$@"
elif has podman && podman compose version >/dev/null 2>&1; then
  use_podman_socket
  exec podman compose "$@"
elif has podman-compose; then
  exec podman-compose "$@"
elif has podman && has docker-compose; then
  use_podman_socket
  exec docker-compose "$@"
elif has docker-compose; then
  exec docker-compose "$@"
fi

echo "No compose tool found." >&2
if has podman; then
  cat >&2 <<'HELP'
Podman is installed, but it has no compose provider. Install one, then run this again.
Either:
  brew install docker-compose            # Homebrew (included on Bazzite and other Universal Blue images)
or, without Homebrew, download the single Docker Compose binary into your home folder:
  mkdir -p ~/.local/bin
  curl -fL -o ~/.local/bin/docker-compose \
    https://github.com/docker/compose/releases/latest/download/docker-compose-linux-$(uname -m)
  chmod +x ~/.local/bin/docker-compose
(~/.local/bin must be on your PATH; open a new terminal if it was just created.)
HELP
else
  echo "Install Docker (with Compose) or Podman with a compose provider. See README: 'On Podman'." >&2
fi
exit 1
