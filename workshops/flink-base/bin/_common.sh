# shared by the bin/ helpers: resolve the workshop directory and the compose command
export COMPOSE_IGNORE_ORPHANS=true
ROOT="$(cd "$(dirname "$(readlink -f "${BASH_SOURCE[0]}")")/.." && pwd)"
# a workshop can change the cluster shape in lab.env (e.g. TM_COUNT=2 TM_SLOTS=2 TM_MEMORY=1200m)
[ -f "$ROOT/lab.env" ] && { set -a; . "$ROOT/lab.env"; set +a; }
dc() { docker compose -f "$ROOT/docker-compose.yml" "$@"; }
