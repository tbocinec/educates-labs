#!/bin/bash
# Educates runs this at session start. Workshop files live in $HOME (/home/eduk8s).
cd "$HOME"
chmod +x bin/* 2>/dev/null
grep -q 'flink-lab helpers' ~/.bashrc 2>/dev/null || echo 'export PATH="$HOME/bin:$PATH"   # flink-lab helpers: lab, gen, kafka, flink-sql, flink, psql, table-api, rest, jobid, flink-top' >> ~/.bashrc
# Build + start in the background so the session comes up immediately; page 1 waits with `lab wait`.
# The Docker daemon (sidecar) can still be starting when this script runs, so wait for it (up to ~4 min)
# instead of giving up. Found on AKS: without the wait the lab never started.
nohup bash -c '
  for i in $(seq 1 120); do docker info >/dev/null 2>&1 && break; sleep 2; done
  docker info >/dev/null 2>&1 || { echo "Docker is not available"; exit 1; }
  "$HOME/bin/lab" up && "$HOME/bin/lab" prebuild
' > /tmp/lab-up.log 2>&1 &
