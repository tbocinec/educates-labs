# shared by the bin/ helpers: resolve the workshop directory and the compose command
export COMPOSE_IGNORE_ORPHANS=true
ROOT="$(cd "$(dirname "$(readlink -f "${BASH_SOURCE[0]}")")/.." && pwd)"
dc() { docker compose -f "$ROOT/docker-compose.yml" "$@"; }
