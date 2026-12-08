# Educates Labs

A collection of interactive, hands-on workshops built for
**[Educates](https://educates.dev/)** — the open-source training platform that
gives every learner a browser-based terminal, editor and (per workshop) Docker,
Kubernetes or app dashboards, with no local setup.

- Educates project & docs: <https://educates.dev/> · <https://docs.educates.dev/>
- Educates on GitHub: <https://github.com/educates/educates-training-platform>

Each workshop is a self-contained module (instructions + setup + resource
definition) that can be deployed on its own or grouped into a training portal.

> **Note:** the Docker, Kubernetes and Helm workshops are written in **Slovak**
> (technical terms and commands kept in English); the Kafka and Grafana
> workshops are in **English**.

## Available workshops

### 🐳 Docker (SK)
| Workshop | Description |
|----------|-------------|
| `docker-intro` | Docker fundamentals — pulling images, running containers, exec, lifecycle, logs, env variables. |
| `dockerfile-intro` | Writing Dockerfiles — layers & caching, key instructions, best practices, multi-stage builds. |
| `docker-compose-intro` | Multi-container apps with Compose — services, networking, env & `.env`, volumes, scaling & profiles. |
| `docker-networking-storage` | Port mapping, volumes & persistent data, `docker cp`, bind mounts, user-defined networks & isolation. |

### ☸️ Kubernetes
| Workshop | Description |
|----------|-------------|
| `kubernetes-intro` | First contact with Kubernetes — `kubectl`, Pods, Deployments with scaling and rolling updates, ConfigMaps, and a closing scenario operating a real app. (SK, 90 min) |
| `kubernetes-services-storage` | Labels & selectors in depth, namespaces, Services & networking, Secrets, persistent storage, probes, Jobs/CronJobs. (SK, 105 min) |
| `kubernetes-troubleshooting` | Diagnosing broken workloads — `ImagePullBackOff`, `CrashLoopBackOff`, `OOMKilled`, unschedulable Pods, Services with no endpoints. (SK, 60 min) |

### ⎈ Helm
| Workshop | Description |
|----------|-------------|
| `helm-intro` | Charts, releases and values; installing, upgrading, rolling back, and building your own chart. (SK, 60 min) |

### 📨 Apache Kafka
| Workshop | Description |
|----------|-------------|
| `kafka-base` | Kafka sandbox with auto-start, JDK 21 and editor — a base for experimenting. |
| `kafka-linux-install` | Install & configure Kafka in KRaft mode on Ubuntu, then scale to a multi-broker cluster. |
| `kafka-cli-tools` | Master the essential Kafka CLI tools on a 3-node cluster, basics → production scenarios. |
| `kafka-intro-java` | Kafka with Java producer/consumer applications. |
| `kafka-producers-essentials` | Producer fundamentals — `ProducerRecord`, keys, partitioning, sync/async, acks. |
| `kafka-consumers-essentials` | Producer & consumer essentials with hands-on Java exercises. |
| `kafka-consumers` | Consumer deep dive — consumer-group patterns using humidity-sensor data. |
| `kafka-connect` | Stream data from PostgreSQL into Kafka with the Kafka Connect JDBC source connector. |
| `kafka-schema-registry` | Data governance — Avro schemas, evolution, compatibility modes, contract-based messaging. |
| `kafka-monitoring` | Monitoring & observability with JMX/Kafka Exporter, Prometheus and Grafana. |
| `kafka-flink-mold-alert` | Stream processing with Flink + Kafka — a real-time humidity/mold alerting system. |

### 🐿️ Apache Flink
| Workshop | Description |
|----------|-------------|
| `flink-base` | Shared base environment for the Flink course: Kafka + Kafka UI, Flink 2.3 session cluster, SQL Client, optional PostgreSQL, configurable data generators, and a guided tour. (SK, 40 min) |
| `flink-01-kafka-warmup` | Kafka recap: partitions and keys, consumer groups and lag, offset reset and replay. (SK, 15 min) |
| `flink-02-architecture` | The Flink 2.3 Web UI like an operator: 2 TaskManagers, slots, chains and shuffles, a job without slots, a TaskManager crash, memory model, SQL Client result modes. (SK, 25 min) |
| `flink-03-flink-sql` | Flink SQL from `SELECT 'ahoj'` to Kafka → Kafka: changelog, append-only sink error and upsert-kafka, EXPLAIN, join + STATE_TTL, the same in the Table API. (SK, 35 min) |
| `flink-05-time-windows` | Event time, watermarks, late data, 5 s vs 30 s watermark delay, an idle partition, HOP / CUMULATE / SESSION. (SK, 20 min) |
| `flink-06-datastream` | Read a real DataStream job (source, watermarks, `keyBy`, state + timers, side output), compile and submit it (`datastream`: `javac` + `flink run`), see it in Flink UI and Kafka, change the code and ship it again, upload the JAR through the REST API. Optional. (SK, 20 min) |
| `flink-07-state-checkpoints` | State survives a crash and a planned restart: checkpoints, killing the TaskManager, savepoint and restore, a start without state. (SK, 20 min) |
| `flink-10-monitoring-troubleshooting` | Find the bottleneck: backpressure and busy time (UI, REST), consumer lag, skew, fixing the root cause, a restart loop with a poison pill. (SK, 25 min) |
| `flink-11-connectors-joins` | Kafka + PostgreSQL + CSV file: lookup, temporal, interval and regular joins, JDBC upsert sink. (SK, 30 min) |

> The `flink-NN-*` workshops contain a copy of the `flink-base` environment. Change it only in
> `flink-base`, then run `scripts/sync-flink-base.sh`.

### 📊 Grafana
| Workshop | Description |
|----------|-------------|
| `grafana-intro` | Install, start and access Grafana; build a first dashboard. |
| `grafana-intro-docker` | Run Grafana via official Docker images and Docker Compose. |
| `grafana-data-sources` | Connect Grafana to Prometheus, InfluxDB and ClickHouse. |
| `grafana-alerting` | End-to-end alerting with Grafana Unified Alerting and ClickHouse. |
| `grafana-loki` | Log aggregation with Loki + Promtail, visualised in Grafana. |

### 👋 Misc
| Workshop | Description |
|----------|-------------|
| `ahoj-healthineers` | A minimal welcome workshop demonstrating the Educates basics. |

## How workshops are published & deployed

### Publishing (CI)
Pushing a version tag (`X.Y`, e.g. `0.31`) triggers the
[`publish-workshops`](.github/workflows/publish-workshops.yaml) GitHub Action
([educates/educates-github-actions](https://github.com/educates/educates-github-actions)),
which for every workshop:

1. builds the workshop **content image** and pushes it to GHCR
   (`ghcr.io/<owner>/<workshop>-files:<tag>`), and
2. attaches a self-contained **`<workshop>.yaml`** to the GitHub
   [Release](../../releases) for that tag.

```bash
git tag 0.32 && git push origin 0.32     # CI publishes images + release YAMLs
```

### Deploying to an Educates cluster
You need an Educates platform running on a Kubernetes cluster
([installation guide](https://docs.educates.dev/en/stable/installation-guides/)).

**A single workshop** (from a published release) — the CLI creates a portal and
deploys it:
```bash
educates deploy-workshop -f https://github.com/<owner>/educates-labs/releases/download/0.31/docker-intro.yaml
```

**A portal with several workshops** — apply the Workshop definitions, then a
`TrainingPortal` that lists them **by name** (Educates 3.7+):
```bash
REL=https://github.com/<owner>/educates-labs/releases/download/0.31
kubectl apply -f $REL/docker-intro.yaml -f $REL/kubernetes-intro.yaml
```
```yaml
apiVersion: training.educates.dev/v1beta1
kind: TrainingPortal
metadata:
  name: my-portal
spec:
  portal:
    sessions: { maximum: 20 }
    registration: { type: anonymous }
  workshops:
    - name: docker-intro
    - name: kubernetes-intro
```

**Locally, while authoring** — build and serve straight from the source tree:
```bash
educates deploy-workshop -f workshops/docker-intro/resources/workshop.yaml
```

> **Publish the files image first.** `deploy-workshop` applies the Workshop
> definition but does *not* build the `<workshop>-files` image it references —
> that is CI's job. On a local cluster the session then starts with no
> `~/exercises` and a `vendir` error in the workshop container log. Run this from
> the workshop directory first:
> ```bash
> cd workshops/<name> && educates publish-workshop --workshop-file resources/workshop.yaml
> ```
> It pushes to the local registry (`localhost:5001`), after which sessions get
> their files. Re-run it after every content change, then recreate the session.

## Repository structure

```
workshops/<name>/
  resources/workshop.yaml   # Workshop resource: title, session apps, resources, content image
  workshop/config.yaml      # pathway: modules, order, durations
  workshop/content/*.md     # lesson content (clickable terminal/editor actions)
  workshop/setup.d/*.sh     # optional per-session setup scripts
  exercises/                # optional starter files used by the workshop
```

## Contributing

Contributions are very welcome — **if you'd like to add or improve a workshop,
open a PR and we'll be happy to review it!** 🎉

1. Start from the template: `educates new-workshop -n my-workshop` (or copy an
   existing workshop directory).
2. Keep the standard layout above; put clickable commands in `terminal:execute`
   blocks and make each step clean up after itself.
   The body of every action block is **YAML**. If a command contains `: `, a colon at the end,
   `#`, JSON or several lines, write it as a block:
   ```
   command: |-
     curl --data '{"compatibility": "FULL"}' …
   ```
   One invalid block makes Educates show it **and every later block on the page** as plain text.
   Check with `scripts/check-workshop-blocks.py` (also runs in CI).
3. Test locally: `educates deploy-workshop -f workshops/<name>/resources/workshop.yaml`.
4. Open a pull request describing the workshop and what it teaches.

Bug reports and fixes (typos, broken steps, clearer explanations) are just as
welcome as new workshops.

## Useful links

- Educates — <https://educates.dev/>
- Educates documentation — <https://docs.educates.dev/>
- Educates platform (GitHub) — <https://github.com/educates/educates-training-platform>
- Educates GitHub Actions — <https://github.com/educates/educates-github-actions>
- Installing the Educates CLI — <https://docs.educates.dev/en/stable/getting-started/installing-cli.html>
- Workshop configuration reference — <https://docs.educates.dev/en/stable/custom-resources/workshop-definition.html>
