---
title: Job, reťazenie a shuffle
---

# Job, reťazenie a shuffle

Spustíme jednoduchý stavový job: **počet klikov na používateľa**. Dáta nebudú z Kafky.
Vyrobí ich Flink sám konektorom `datagen` (20 riadkov za sekundu, 10 používateľov).

V **dolnom termináli** spustite SQL Client a počkajte na `Flink SQL>`:

```terminal:execute
command: flink-sql
session: 2
```

## Zdroj a cieľ

Zdroj – generátor náhodných klikov:

```terminal:execute
command: |-
  CREATE TABLE clicks_gen (
    user_id INT,
    page    STRING
  ) WITH (
    'connector' = 'datagen',
    'rows-per-second' = '20',
    'fields.user_id.min' = '1',
    'fields.user_id.max' = '10',
    'fields.page.length' = '4'
  );
session: 2
```

Cieľ – konektor `print` vypisuje riadky do výstupu TaskManagera:

```terminal:execute
command: CREATE TABLE per_user (user_id INT, clicks BIGINT) WITH ('connector' = 'print');
session: 2
```

## Paralelizmus 2 a názov jobu

```terminal:execute
command: SET 'parallelism.default' = '2';
session: 2
```

```terminal:execute
command: SET 'pipeline.name' = 'clicks-per-user';
session: 2
```

> **Najprv si tipnite:** dotaz má štyri kroky – *čítaj → filtruj → spočítaj podľa používateľa → vypíš*.
> Koľko boxov uvidíte v grafe jobu? A koľko slotov job obsadí?

```terminal:execute
command: INSERT INTO per_user SELECT user_id, COUNT(*) AS clicks FROM clicks_gen WHERE page <> 'aaaa' GROUP BY user_id;
session: 2
```

SQL Client vypíše `Job ID` a vráti sa k promptu. Job beží v clustri.

## Graf jobu

Vo Flink UI otvorte **Jobs → Running Jobs → clicks-per-user**. Hore vidíte *Job State*
`RUNNING` a záložky **Overview, Exceptions, Data Skew, TimeLine, Checkpoints, Configuration**.

V grafe sú **dva boxy**, nie štyri:

| Box | Čo obsahuje | Prečo spolu |
|-----|-------------|-------------|
| `Source: clicks_gen -> Calc` | čítanie a filter `WHERE` | **chain** – riadok ide ďalej v tom istom vlákne, bez siete a bez serializácie |
| `GroupAggregate -> Sink: per_user` | počítanie a výpis | znova chain |

Medzi boxami je šípka **HASH**. To je **shuffle**: každý riadok sa podľa `user_id` pošle tomu
subtasku, ktorý má stav pre daného používateľa. Shuffle ide cez sieť a reťaz preruší.

> **Pravidlo:** chain sa preruší tam, kde sa mení rozdelenie dát (`HASH`, `REBALANCE`…)
> alebo paralelizmus. Každá taká hrana je miesto, kde môže vzniknúť **backpressure**.

## Subtasky a sloty

V každom boxe je *Parallelism: 2*. Dva boxy × 2 = **4 subtasky**. Na **Overview** sa však
voľné sloty znížili len zo 4 na **2**.

To je **slot sharing**: jeden slot môže držať po jednom subtasku z každého boxu, teda celý
„rez“ pipeline. Job potrebuje toľko slotov, aký je jeho **najväčší paralelizmus**, nie súčet subtaskov.

Kliknite na box `GroupAggregate -> Sink`. Otvorí sa panel so záložkami
**Detail, SubTasks, TaskManagers, Watermarks, Accumulators, BackPressure, Metrics, FlameGraph**:

- **SubTasks** – každý subtask zvlášť: koľko prijal a poslal, kde beží,
- **TaskManagers** – na ktorom TaskManageri subtasky bežia. **Zapamätajte si ten názov**
  (`flink-base-taskmanager-1` alebo `-2`) – o chvíľu ho budeme potrebovať.

> Flink predvolene nerozkladá sloty jobu rovnomerne medzi TaskManagery – oba subtasky sú
> často na jednom TM. Dá sa to zmeniť voľbou `taskmanager.load-balance.mode: SLOTS`.

## Kde je výstup?

Konektor `print` píše na štandardný výstup TaskManagera. V Dockeri to je log kontajnera:

```terminal:execute
command: TAIL=8 lab logs taskmanager
session: 1
```

Riadky `+I[3, 1]`, `-U[3, 1]`, `+U[3, 2]` sú **changelog**: počet pre používateľa 3 sa zmenil
z 1 na 2. Tie isté značky uvidíte v ďalšom kroku v SQL Cliente.

> V Kubernetes by ste rovnaký výstup našli cez `kubectl logs <pod TaskManagera>`.
> Záložka *Stdout* v UI ho tu nemá, pretože kontajner píše výstup do konzoly, nie do súboru.

**Job nechajte bežať** – budeme ho potrebovať.
