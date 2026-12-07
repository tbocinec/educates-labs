#!/usr/bin/env bash
# Copy the shared Flink lab environment from workshops/flink-base into every workshops/flink-NN-* workshop.
# Each workshop is published as its own self-contained image (CI + local Educates work unchanged), so the
# environment is copied, not referenced. Edit files ONLY in flink-base, then run this script and commit.
#
# Copied (overwritten):  docker-compose.yml  docker-compose.build.yml  data/README.md  bin/  flink/  generator/  sql/00-init.sql  workshop/setup.d/01-start-lab.sh
# Workshop-specific (never touched): lab.env  sql/<other files>  db/  data/<other files>  tableapi/  workshop/content  workshop/config.yaml  resources/
set -euo pipefail
cd "$(dirname "$0")/../workshops"
BASE=flink-base
for w in flink-[0-9][0-9]-*/; do
  w="${w%/}"
  rm -rf "$w/bin" "$w/flink" "$w/generator"
  cp -r "$BASE/bin" "$BASE/flink" "$BASE/generator" "$w/"
  cp "$BASE/docker-compose.yml" "$BASE/docker-compose.build.yml" "$w/"
  mkdir -p "$w/data" && cp "$BASE/data/README.md" "$w/data/"
  mkdir -p "$w/sql" "$w/workshop/setup.d"
  cp "$BASE/sql/00-init.sql" "$w/sql/"
  cp "$BASE/workshop/setup.d/01-start-lab.sh" "$w/workshop/setup.d/"
  echo "synced $w"
done
