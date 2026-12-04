#!/bin/bash
# Educates runs this at session start. Workshop files live in $HOME (/home/eduk8s).
cd "$HOME"
chmod +x bin/* 2>/dev/null
grep -q 'flink-base' ~/.bashrc 2>/dev/null || echo 'export PATH="$HOME/bin:$PATH"   # flink-base helpers: lab, gen, kafka, flink-sql, flink' >> ~/.bashrc
if ! docker info >/dev/null 2>&1; then echo "Docker is not available"; exit 0; fi
# build + start in the background so the session comes up immediately; page 1 waits with `lab wait`
nohup "$HOME/bin/lab" up > /tmp/flink-base-up.log 2>&1 &
