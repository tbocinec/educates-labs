# flink-base

Spoločné prostredie pre všetky Flink laby (workshop je v slovenčine). Ďalšie laby (SQL, čas a okná, stav,
troubleshooting…) majú stavať na tomto `docker-compose.yml`, `sql/00-init.sql` a generátoroch.

| Služba | Verzia | Pozn. |
|--------|--------|-------|
| Kafka (KRaft, 1 node) | `apache/kafka:4.2.2` | topicy `orders`, `sensors`, `clicks`, `users`, `payments` (3 partície), `customers` (3 partície, compacted); listener `kafka:9092` (v sieti) a `localhost:9094` (mimo Dockeru) |
| Kafka UI | `ghcr.io/kafbat/kafka-ui:v1.5.1` | |
| Flink | `flink:2.3.0-java17` + konektory v image (`flink/Dockerfile`, target `lab`) | Kafka `5.1.0-2.3`; JDBC `4.1.0-2.2` + PostgreSQL driver + OpenLineage (pre 2.3 zatiaľ nie je build, otestované na 2.3.0); 1 JM (1 GB), TaskManagery podľa `lab.env` (default 1 × 1,6 GB, 4 sloty), checkpoint 10 s do `file:///checkpoints`, `table.exec.source.idle-timeout: 10 s` |
| SQL Client | rovnaký image | `bin/flink-sql`, tabuľky zo `sql/00-init.sql` |
| Table API | image `flink-lab-jdk:2.3.0` (target `tableapi` = lab + JDK) | `bin/table-api Name.java` – `javac` + `flink run` programu z `tableapi/` |
| DataStream | rovnaký image ako Table API | `bin/datastream` – `javac` všetkých `datastream/*.java` (balík `training`), JAR sa zostaví v `/tmp` kontajnera, odošle sa `flink run -d`; `--rest` použije `POST /jars/upload` a `/jars/:id/run`. Flink a konektory sú v `/opt/flink/lib`, takže netreba Maven. |
| PostgreSQL | `postgres:17-alpine`, profil `db` | len keď `lab.env` obsahuje `COMPOSE_PROFILES=db`; `db/*.sql` sa načíta pri prvom štarte; `bin/psql` |
| Generátory | `generator/Gen.java` (kompilovaný nad kafka-clients z `apache/kafka`) | `gen start orders\|sensors\|clicks\|users\|customers\|all [--rate N] [--keys N] [--late-pct P] [--max-late-ms M] [--bad-pct P] [--payments-pct P] [--seed N] [--max-events N]` |

Pomocné príkazy (`bin/`): `lab up|wait|status|stats|urls|logs SERVICE|savepoints|reset|down|prebuild`, `gen`, `kafka <nástroj>`,
`flink <CLI>`, `flink-sql`, `psql`, `table-api`, `datastream [--rest] [Class] [args]` (kompiluje `datastream/*.java`, zbalí JAR a pošle ho cez `flink run -d` alebo cez REST), `rest /path` (Flink REST API), `jobid NAME`, `flink-top` (busy/backpressure/idle
každého vertexu).

## Ďalšie workshopy stavajú na tomto prostredí

Workshopy `flink-NN-*` majú **kópiu** tohto prostredia (každý workshop sa publikuje ako samostatný image).
Prostredie sa upravuje **len tu**, potom:

```bash
scripts/sync-flink-base.sh     # z koreňa educates-labs: skopíruje compose, bin/, flink/, generator/, sql/00-init.sql, setup.d
```

Každý workshop si môže v `lab.env` zmeniť tvar clustra (`TM_COUNT`, `TM_SLOTS`, `TM_MEMORY`, `TM_MEM_LIMIT`),
zapnúť PostgreSQL (`COMPOSE_PROFILES=db`) a zvoliť, čo sa má zostaviť vopred (`LAB_PREBUILD="generator table-api"`).

## Lokálne spustenie

```bash
export PATH=$PWD/bin:$PATH                 # lab, gen, kafka, flink-sql, flink, …
export FLINK_UI_PORT=18081 KAFKA_UI_PORT=18080   # ak sú 8081/8080 obsadené – nastavte VŽDY, inak compose run prerobí JobManager
lab up && lab wait
gen start all --rate 5
flink-sql                                  # SQL Client (súbory pre -f patria do sql/, v kontajneri /opt/sql)
lab stats                                  # spotreba pamäte
lab down                                   # zruší všetko vrátane dát (down -v, všetky profily)
```

## Zmerané zdroje (jeden účastník, Docker lokálne)

2026-12-07, Flink 2.3.0: workshop 11 (JM, 1 TM, Kafka, Kafka UI, PostgreSQL, 2 generátory, 2 joby) ~2,2 GB, s SQL Clientom ~2,5 GB.
Staršie meranie (2026-12-04, Flink 2.0.2):

| Stav | Pamäť spolu |
|------|-------------|
| Kafka + Kafka UI + JM + TM + 3 generátory, bežia 2 SQL joby a SQL Client | ~2,3 GB |
| 3 generátory po 500 ev/s + stavový job s paralelizmom 4 (bez SQL Clientu) | ~2,2 GB (+ ~0,3 GB SQL Client) |

Jednotlivé služby: Kafka ~0,5 GB, TM 0,5–0,7 GB, JM ~0,5 GB, Kafka UI ~0,3 GB, generátor ~0,08 GB, SQL Client ~0,25 GB.
Rozpočet na účastníka **3 GB**, nastavenie Educates: `docker.memory: 5Gi`, `docker.storage: 12Gi`
(default storage je 5Gi, images zaberajú ~2–3 GB). Štart od nuly (obrazy v cache): ~25 s do `lab wait`.

## Pre autora labov

- Tabuľky `orders`, `sensors`, `clicks`, `users`, `customers` (upsert-kafka), `payments` sú v `sql/00-init.sql` (JSON, watermark `ts - 5 s`, metadáta `partition`/`offset`).
  Správy majú kľúč, ale tabuľky ho nepoužívajú (`key.format` sa nastavuje v labe, ktorý to potrebuje).
- `ts` je `yyyy-MM-dd HH:mm:ss.SSS` v UTC (štandardný JSON `TIMESTAMP(3)` formát Flinku).
- Zámerne zapnuté `idle-timeout` – bez neho zamrzne watermark, keď je niektorá partícia prázdna
  (5 kľúčov na 3 partíciách → `sensors` partícia 2 zostáva prázdna). Lab o čase to má vypnúť:
  `SET 'table.exec.source.idle-timeout' = '0 ms';`.
- Joby bežia s `parallelism.default = 1`, 4 sloty sa míňajú rýchlo – lab, ktorý púšťa viac jobov, to má spomenúť.
- `FLINK_PROPERTIES` nesmie obsahovať komentáre – image z každého riadku urobí konfiguračný kľúč.
- Neskoré dáta sa zahadzujú len na **živých** dátach: pri dobiehaní histórie topicu watermark (periodický, 200 ms) nestíha a skoro nič nie je neskoré.
- Výstupné tabuľky si vytvára každý lab sám (in-memory katalóg zaniká so SQL Clientom).

## Educates – čo je overené

Otestované 2026-12-04 na lokálnom Educates 3.8.0 (`educates create-cluster`, Kind) cez
`educates publish-workshop` + `educates deploy-workshop -f resources/workshop.yaml`:

- súbory sa rozbalia do `$HOME` (`/home/eduk8s`), `setup.d` sa spustí, `lab up` postaví compose v session docker daemone,
- `~/.bashrc` dostane PATH s `bin/`, `lab wait` skončí po ~1 min (vrátane sťahovania obrazov),
- ingressy `flink-ui` a `kafka-ui` odpovedajú, generátory, `kafka`, `flink run` a `flink-sql` fungujú v session.

2026-12-07 (Flink 2.3.0) znova v lokálnom Educates: `flink-03-flink-sql` (inštrukcie sa vykreslia, `lab wait`,
generátor, `SELECT` z Kafky, prebuild Table API obrazu) a `flink-11-connectors-joins` (`COMPOSE_PROFILES=db`
z `lab.env`, PostgreSQL healthy, JDBC `SELECT` z Flinku, CSV v `data/`). Ostatné workshopy sú v portáli, ale relácia
v nich spustená nebola (lokálne sa zmestí len jedna naraz).

Neoverené: klikanie na `terminal:execute` bloky v prehliadači a viac súbežných session.
Obrazy `flink-lab:2.3.0`, `flink-lab-jdk:2.3.0` a `flink-lab-generator:2` zostavuje CI (job `build-lab-images`) a publikuje ich do
`ghcr.io/tbocinec/`; compose ich len sťahuje (jedna vrstva z GHCR, žiadny build ani Maven v relácii). Lokálny build: `LAB_BUILD=1 lab up`
(použije `docker-compose.build.yml`). Pri zmene `flink/Dockerfile` alebo `generator/` treba zmeniť aj tag v compose.

### Lokálny Educates za firemnou sieťou (WSL, TLS inšpekcia, wildcard DNS)

Chyby, ktoré sme pri teste narazili, nesúvisia s workshopom, ale s prostredím:

| Príznak | Príčina | Riešenie |
|---------|---------|----------|
| Kyverno `ImagePullBackOff`, `x509: certificate signed by unknown authority` | proxy podpisuje TLS vlastnou CA, ktorú Kind node nepozná | `docker cp /etc/ssl/certs/ca-certificates.crt educates-control-plane:/etc/ssl/certs/` + `docker exec educates-control-plane systemctl restart containerd` |
| Envoy nikdy neready, `Network is unreachable` na verejnú IPv6 | `search` domény z hostiteľa majú wildcard DNS, krátke meno `contour` sa preloží mimo clustra | odstrániť `search` z `/etc/resolv.conf` Kind node (`grep -v ^search … | cat >`) |
| Session sa nenačíta, `vendir`: certifikát `registry.default.svc.cluster.local` patrí cudziemu serveru | to isté (wildcard DNS) | to isté riešenie, potom novú session |
| Po reštarte PC/WSL: `Renderer Failed`, `vendir`: `connection refused` na `registry.default.svc` | Kind node aj register dostali po reštarte nové IP, `EndpointSlice registry-1` v `default` ukazuje na staré | `docker inspect educates-registry` (IP v sieti `kind`) a `kubectl --context kind-educates -n default patch endpointslice registry-1 --type=json -p '[{"op":"replace","path":"/endpoints/0/addresses/0","value":"<IP>"}]'`; po reštarte znova aj `resolv.conf` a CA z riadkov vyššie |
