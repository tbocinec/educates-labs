# shared by the bin/ helpers: resolve the workshop directory and the compose command
export COMPOSE_IGNORE_ORPHANS=true
ROOT="$(cd "$(dirname "$(readlink -f "${BASH_SOURCE[0]}")")/.." && pwd)"
# a workshop can change the cluster shape in lab.env (e.g. TM_COUNT=2 TM_SLOTS=2 TM_MEMORY=1200m)
[ -f "$ROOT/lab.env" ] && { set -a; . "$ROOT/lab.env"; set +a; }
# LAB_BUILD=1 builds the lab images locally (docker-compose.build.yml) instead of pulling the prebuilt ones from ghcr.io
dc() { docker compose -f "$ROOT/docker-compose.yml" ${LAB_BUILD:+-f "$ROOT/docker-compose.build.yml"} "$@"; }
# --build only for a local build; otherwise Compose pulls the images that are missing
BUILD_FLAG="${LAB_BUILD:+--build}"
