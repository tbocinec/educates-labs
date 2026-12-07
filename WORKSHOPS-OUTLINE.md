# Osnova Educates workshopov – Flink školenie (na review)

Stav (2026-12-07): **postavené a lokálne otestované na Flink 2.3.0**: flink-base (upgrade), 01, 02, 03, 05, 07, 10, 11. 06 v zálohe, 08 a 09 vynechané (09 = demo lektora na kind). Pôvodný text osnovy nižšie. Po tvojom schválení postavím workshopy v tomto poradí: `flink-base` (upgrade) → 01 → 02 → 03 → 05 → 07 → 10 → voliteľné.
Všetky workshopy stavajú na spoločnom prostredí `flink-base` (Kafka + Kafka UI + Flink session cluster + SQL Client + generátory). Texty sú po slovensky, príkazy klikateľné.

---

## A. Rozhodnutia, ktoré potrebujem od teba

1. **Najnovšia verzia Flinku.** Najnovšia stabilná je **2.3.1** (Maven Central, flink.apache.org). Oficiálny Docker image má zatiaľ len **2.3.0** (`flink:2.3.0-java17`, 2026-12-07); 2.3.1 tam ešte nie je. Možnosti:
   - **(a, odporúčam)** `flink:2.3.0-java17` teraz, premenná `FLINK_VERSION` v Dockerfile, na 2.3.1 prepnúť keď image vyjde,
   - (b) zostaviť image z Apache binárky 2.3.1 (viac údržby).
   - Kafka konektor pre 2.3 existuje: `flink-sql-connector-kafka 5.1.0-2.3` (Maven Central).
   - Operátor 1.16.1 podporuje Flink 1.19–2.4 (Part 9 sa nemení).
2. **Dopad „všade najnovšia verzia“ na prezentáciu** (to je samostatná, väčšia práca – spravím po workshopoch, alebo pred nimi, ako povieš):
   - prepísať „2.0“ na „2.3“ v nadpisoch, pätičke a poznámkach; slajd „Flink after 2.0“ prerobiť na „What changed since 1.x / 2.0“,
   - **znova overiť fakty pre 2.3** (config kľúče, defaulty, odstránené API, KafkaSink timeout 1 h vs 15 min, tabuľka konektorov zelená/červená, Flink CDC a Debezium, operátor),
   - zopakovať všetky otestované demá na novej verzii (zmeny sa môžu ukázať: názvy metrík, EXPLAIN plány, správanie UI),
   - **nové možnosti:** `CREATE MODEL` / `ML_PREDICT` a `VECTOR_SEARCH` sa dajú skutočne vyskúšať (v 2.0.2 nie).
3. **Flink UI a 2 TaskManagery.** Lab 02 (slajd) hovorí „2 TM × 2 sloty“, ale `flink-base` má 1 TM so 4 slotmi. Odporúčam pre workshop 02 compose override s **2 TM po ~1,2 GB** (rozpočet 3 GB/osoba ostáva, treba zmerať). Alternatíva: ponechať 1 TM a upraviť text labu aj slajd.
4. **Mock dáta** – navrhujem pre všetky workshopy toto (detaily v časti B):
   - **Datafaker** v existujúcom generátore (`Gen.java`) – realistické mená, e-maily, IP, adresy, produkty,
   - **Flink `datagen`** v SQL tam, kde Kafka netreba,
   - **mock HTTP služby** (malý server) pre Async I/O, lookup join a `ML_PREDICT`,
   - `flink-faker` **nepoužijem**: nie je na Maven Central, posledné vydanie v0.5.3 z 2023-04-19, kompatibilita s Flink 2.x neoverená.
5. **Voliteľné workshopy navyše** (časť D) – chceš ich, alebo stačí 6 z prezentácie?
6. **Heslo a portál:** `lab.prodplane.com` je už v slajdoch a poznámkach. Workshopy treba najprv vydať (tag v `educates-labs`, `lab_release` na remote) – to spravím až s tvojím OK.

---

## B. Spoločné veci pre všetky workshopy

- **Štruktúra každého kroku:** cieľ → príkaz (klikateľný) → „najprv tipni“ → očakávaný výstup → čo robiť, keď to nejde → zhrnutie.
- **Prostredie:** `flink-base` image s konektormi zapečenými v image; Educates `docker.memory: 5Gi`, `storage: 12Gi`; čakanie na `docker info` v `setup.d/01-start-lab.sh` (oprava z commitu `3155c82`, zatiaľ nevydaná).
- **Reset:** `lab reset` (zmaže témy a joby), aby každý workshop začínal z čistého stavu.
- **Mock dáta – generátor (Datafaker):**
  - scenáre `orders`, `sensors`, `clicks` zostávajú, **nové** `users` (Kafka warm-up) a `customers` (číselník pre join),
  - polia z Datafakeru: meno, e-mail, krajina, mesto, IP, user-agent, názov produktu, kategória; **kľúče a časy zostávajú riadené nami** (aby watermarky, skew a neskoré dáta boli opakovateľné),
  - voľby: `--seed N` (rovnaké dáta pri každom behu), `--rate`, `--keys`, `--late-pct`, `--max-late-ms`, nové `--bad-pct` (vadné záznamy: zlý typ poľa, `null`, rozbitý JSON – pre workshop 10),
  - Datafaker 3.0.0 je na Maven Central (overené 2026-12-07).
- **Čo nie je mock:** Kafka, Flink aj Kafka UI sú skutočné. Mock je len zdroj dát a (v 03/11) vzdialené služby.

---

## C. Workshopy z prezentácie (6)

### 01 · `flink-01-kafka-warmup` · 10 min · Part 1
- Cieľ: overiť prostredie a zopakovať Kafku, na ktorej stojí celý deň.
- Mock: generátor `users` (fake meno, e-mail, krajina; kľúč = `user_id`).
- Kroky:
  - otvoriť Kafka UI a terminál, vytvoriť tému s 3 partíciami,
  - poslať kľúčované správy (CLI aj UI) – **kľúč → partícia**, poradie v rámci kľúča,
  - dve consumer groups – sledovať **lag** pri rýchlom producerovi,
  - reset offsetov a **replay** logu.
- „Tipni si“: čo sa stane, ak spustím druhého konzumenta v tej istej skupine?
- Aha: log sa dá prehrať; skupiny sú nezávislé.
- Riziko: pomalý štart Docker sidecaru → čakanie v setup skripte.

### 02 · `flink-02-architecture` · 20 min · Part 3
- Cieľ: čítať Web UI ako prevádzkar (vysvetlit čo kde je), tuto časť si moc neverím tak by som bol rád ak by sa prešla hlavne vo workshope
- Mock: SQL `datagen` (bez Kafky) – job s `keyBy`/`GROUP BY`, aby bol vidieť reťazec a shuffle.
- Kroky:
  - prehliadka UI: JobManager, TaskManagery, sloty,
  - job s paralelizmom 2 – nájsť **chain** a **shuffle** v grafe,
  - druhý job s paralelizmom 4 – prečo je „RUNNING“, ale nič nebeží (nedostatok slotov),
  - **zabiť TaskManager** (`docker kill`) – heartbeat timeout, reštart, obnova z checkpointu,
  - nájsť **rozpis pamäte** v logu TaskManagera.
  - Prepínanie rôznych modov vo flinksql konzole,,napr či ma vracat ako table, alebo aj tie zmeny atd.
- Závisí na rozhodnutí A3 (2 TM).
- Riziko: čas heartbeat timeoutu – počítať s ~1 min čakania.

### 03 · `flink-03-flink-sql` · 30 min · Part 4
- Cieľ: prvá cesta Kafka → Flink SQL → Kafka, vrátane typických chýb.
- Zacni s nejakzm jednoduchym selecto Select "ahoj", alebo Select timestamp, a potom postupne nabaluj, vysvetluj konštrukcie atď. 
- Mock: generátor `orders` + `customers` (Datafaker: meno, krajina) pre join.
- Na konci by sme tie iste veci čo sa robili v sql ukazal aj v table api.
- Kroky:
  - tabuľka nad témou `orders` s metadátami `partition` a `offset`,
  - priebežný dotaz s agregáciou – čítať changelog `+I / -U / +U`,
  - **zámerná chyba:** zápis aktualizácií do append-only sinku → oprava cez `upsert-kafka`,
  - `EXPLAIN` (vrátane `CHANGELOG_MODE`) – nájsť shuffle,
  - join s číselníkom `customers` + `STATE_TTL`,
  - bonus: zavrieť SQL Client a otvoriť znova – kde sú tabuľky (in-memory katalóg).

  
- Riziko: najdlhší lab – kroky označiť „povinné“ a „bonus“.

### 05 · `flink-05-time-windows` · 15 min · Part 5
- Cieľ: pochopiť event time, watermarky a neskoré dáta na vlastných číslach.
- Mock: `orders` s `--late-pct 20`, `sensors` s partíciou bez dát, `clicks` pre session okná; všetko so `--seed`.
- Kroky:
  - 10 s **tumbling** okno a watermark v UI,
  - 20 % neskorých udalostí → `numLateRecordsDropped`,
  - watermark delay 5 s vs 30 s – strata dát vs latencia,
  - **nečinná partícia** (`sensors`) → oprava idle timeoutom,
  - bonus: SESSION, HOP, CUMULATE.
- Odkaz na **simulátor watermarkov** (`/app`) – čaká na rozhodnutie o hostingu (viď E).
- „Tipni si“: čo ukáže okno, keď je jedna partícia prázdna?

### 07 · `flink-07-state-checkpoints` · 20 min · Part 7
- Cieľ: stav prežije pád aj plánovaný reštart.
- Mock: `orders` s 5 zákazníkmi (Datafaker mená, aby výstup bol čitateľný).
- Kroky:
  - stavový job `COUNT(*) GROUP BY customer_id` → `upsert-kafka`,
  - sledovať checkpointy v UI,
  - **zabiť TaskManager** – počty pokračujú (tipni si: začnú od 1?),
  - **savepoint** (`flink stop`) a obnova toho istého dotazu,
  - bonus: chyba „state larger than max permitted memory-backed state“ (bez adresára checkpointov).
- Riziko: v Educates treba overiť spôsob zastavenia TM (`docker compose stop`).

### 10 · `flink-10-monitoring-troubleshooting` · 20 min · Part 10 (môžeš vždy nechat uživatela premyšlať ale nakonci mu ukáž riešenie)
- Cieľ: nájsť úzke miesto a diagnostikovať reštartovaciu slučku.
- Mock: `orders` rýchlosťou 500/s, `--bad-pct` pre vadné záznamy; pomalý operátor je zámerný výraz v SQL.
- Kroky (už otestované na 2.0.2):
  - job s pomalým operátorom → backpressure na zdroji, busy na agregácii,
  - REST API (`curl http://jobmanager:8081/...`) – `backpressure`, `pendingRecords`,
  - paralelizmus 4 s 5 kľúčmi → **skew**, jeden subtask nič,
  - oprava príčiny → lag zmizne,
  - bonus: schéma s chybou → **reštartovacia slučka** a koreň príčiny v „Caused by“.
- Riziko: JIT zahrievanie (~1 min) a výraz laděný na hardvér – v Educates treba prekalibrovať.

## 11. Pačil by sa mi workshop, kde by uživatel skusil napojit flink aj na niečo ine napr SQL,subbor, alebo kombinaciu s kafkou. A potom napriklad skusil nejake joiny.

---

## D. Voliteľné / „na doma“ workshopy (navrhujem, nie je to v prezentácii ako lab)

### 06 · `flink-06-datastream` · ~15 min · Part 6 (demo)
- Zostaviť a spustiť `SensorBuckets` (Maven v image), pozrieť side output neskorých dát, `uid()` a savepoint.
- Mock: generátor `sensors` s neskorými dátami.


### 09 · `flink-09-k8s-operator` · ~25 min · Part 9 (demo) – **riziková** --tento by som vynechal, môžeš mne pripraviť nejakú ukážku, spustit lokalne kubernetes a v nom ten operator, a poukazovať to, využi kind.
- Potrebuje vcluster v Educates a operátor; zatiaľ **neotestované** a nie je overené, či Educates vcluster podporuje. Navrhujem ponechať ako demo lektora a workshop odložiť, kým sa to neoverí.

---

## E. Ďalšie otvorené body
- **Simulátor watermarkov** (`/app`): hosting na `slide.prodplane.com/watermark-simulator/` cez `scripts/deploy-slides.sh` – čaká na tvoj súhlas.
- **Rozpočet pamäte:** po upgrade na 2.3 a prípadných 2 TM zmerať na účastníka (cieľ ≤ 3 GB v compose, `docker.memory: 5Gi`).
- **Skúška s 14 reláciami naraz** na AKS – ešte nebola (testované 2 relácie).
- **Poradie práce, ktoré odporúčam:** schváliš osnovu → upgrade `flink-base` na 2.3 + Datafaker v generátore → workshopy 01–10 → opakovanie všetkých demo-testov na 2.3 → prepis prezentácie na 2.3 s novým overením faktov → release tag + test na AKS.
