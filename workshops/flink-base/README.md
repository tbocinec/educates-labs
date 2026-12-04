# flink-base

Spoločné prostredie pre všetky Flink laby (workshop je v slovenčine). Ďalšie laby (SQL, čas a okná, stav,
troubleshooting…) majú stavať na tomto `docker-compose.yml`, `sql/00-init.sql` a generátoroch.

| Služba | Verzia | Pozn. |
|--------|--------|-------|
| Kafka (KRaft, 1 node) | `apache/kafka:4.2.2` | topicy `orders`, `sensors`, `clicks` (3 partície); listener `kafka:9092` (v sieti) a `localhost:9094` (mimo Dockeru) |
| Kafka UI | `ghcr.io/kafbat/kafka-ui:v1.5.1` | |
| Flink | `flink:2.0.2-java17` + `flink-sql-connector-kafka 4.0.1-2.0` v image (`flink/Dockerfile`) | 1 JM (1 GB), 1 TM (1,6 GB, 4 sloty), checkpoint 10 s do `file:///checkpoints`, `table.exec.source.idle-timeout: 10 s` |
| SQL Client | rovnaký image | `bin/flink-sql`, tabuľky zo `sql/00-init.sql` |
| Generátory | `generator/Gen.java` (kompilovaný nad kafka-clients z `apache/kafka`) | `bin/gen start orders\|sensors\|clicks\|all [--rate N] [--late-pct P] [--max-late-ms M] [--keys N] [--max-events N]` |

## Lokálne spustenie

```bash
export PATH=$PWD/bin:$PATH                 # lab, gen, kafka, flink-sql, flink
export FLINK_UI_PORT=18081 KAFKA_UI_PORT=18080   # ak sú 8081/8080 obsadené
lab up && lab wait
gen start all --rate 5
flink-sql                                  # SQL Client (súbory pre -f patria do sql/, v kontajneri /opt/sql)
lab stats                                  # spotreba pamäte
lab down                                   # zruší všetko vrátane dát (down -v)
```

## Zmerané zdroje (jeden účastník, 2026-12-04, Docker lokálne)

| Stav | Pamäť spolu |
|------|-------------|
| Kafka + Kafka UI + JM + TM + 3 generátory, bežia 2 SQL joby a SQL Client | ~2,3 GB |
| 3 generátory po 500 ev/s + stavový job s paralelizmom 4 (bez SQL Clientu) | ~2,2 GB (+ ~0,3 GB SQL Client) |

Jednotlivé služby: Kafka ~0,5 GB, TM 0,5–0,7 GB, JM ~0,5 GB, Kafka UI ~0,3 GB, generátor ~0,08 GB, SQL Client ~0,25 GB.
Rozpočet na účastníka **3 GB**, nastavenie Educates: `docker.memory: 5Gi`, `docker.storage: 12Gi`
(default storage je 5Gi, images zaberajú ~2–3 GB). Štart od nuly (obrazy v cache): ~25 s do `lab wait`.

## Pre autora labov

- Tabuľky `orders`, `sensors`, `clicks` sú v `sql/00-init.sql` (JSON, watermark `ts - 5 s`, metadáta `partition`/`offset`).
  Správy majú kľúč, ale tabuľky ho nepoužívajú (`key.format` sa nastavuje v labe, ktorý to potrebuje).
- `ts` je `yyyy-MM-dd HH:mm:ss.SSS` v UTC (štandardný JSON `TIMESTAMP(3)` formát Flinku).
- Zámerne zapnuté `idle-timeout` – bez neho zamrzne watermark, keď je niektorá partícia prázdna
  (5 kľúčov na 3 partíciách → `sensors` partícia 2 zostáva prázdna). Lab o čase to má vypnúť:
  `SET 'table.exec.source.idle-timeout' = '0 ms';`.
- Joby bežia s `parallelism.default = 1`, 4 sloty sa míňajú rýchlo – lab, ktorý púšťa viac jobov, to má spomenúť.
- Výstupné tabuľky si vytvára každý lab sám (in-memory katalóg zaniká so SQL Clientom).

## Educates – čo je overené

Otestované 2026-12-04 na lokálnom Educates 3.8.0 (`educates create-cluster`, Kind) cez
`educates publish-workshop` + `educates deploy-workshop -f resources/workshop.yaml`:

- súbory sa rozbalia do `$HOME` (`/home/eduk8s`), `setup.d` sa spustí, `lab up` postaví compose v session docker daemone,
- `~/.bashrc` dostane PATH s `bin/`, `lab wait` skončí po ~1 min (vrátane sťahovania obrazov),
- ingressy `flink-ui` a `kafka-ui` odpovedajú, generátory, `kafka`, `flink run` a `flink-sql` fungujú v session.

Neoverené: pohľad v prehliadači (dashboardy, `terminal:execute` bloky) a viac súbežných session.
Prvé spustenie buildí 2 image (Flink s konektorom a generátor, v ňom sa sťahuje `eclipse-temurin:17-jdk`).
Rýchlejšie by bolo publikovať `flink-lab:2.0.2` a `flink-lab-generator:1` do registra a v compose použiť tie.

### Lokálny Educates za firemnou sieťou (WSL, TLS inšpekcia, wildcard DNS)

Chyby, ktoré sme pri teste narazili, nesúvisia s workshopom, ale s prostredím:

| Príznak | Príčina | Riešenie |
|---------|---------|----------|
| Kyverno `ImagePullBackOff`, `x509: certificate signed by unknown authority` | proxy podpisuje TLS vlastnou CA, ktorú Kind node nepozná | `docker cp /etc/ssl/certs/ca-certificates.crt educates-control-plane:/etc/ssl/certs/` + `docker exec educates-control-plane systemctl restart containerd` |
| Envoy nikdy neready, `Network is unreachable` na verejnú IPv6 | `search` domény z hostiteľa majú wildcard DNS, krátke meno `contour` sa preloží mimo clustra | odstrániť `search` z `/etc/resolv.conf` Kind node (`grep -v ^search … | cat >`) |
| Session sa nenačíta, `vendir`: certifikát `registry.default.svc.cluster.local` patrí cudziemu serveru | to isté (wildcard DNS) | to isté riešenie, potom novú session |
