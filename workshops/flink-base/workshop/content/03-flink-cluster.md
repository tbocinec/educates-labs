---
title: Flink cluster a UI
---

# Flink cluster a UI

Teraz sa pozrime na Flink. Máte **session cluster**: JobManager a TaskManager bežia stále
a joby sa do nich odosielajú. Ako vyzerá taký cluster zvnútra?

```dashboard:open-dashboard
name: Flink UI
```

## Prehliadka UI

Prejdite si záložky v ľavom menu:

| Záložka | Čo tam nájdete |
|---------|----------------|
| **Overview** | sloty a aplikácie (Flink 2.3: aplikácia = jeden alebo viac jobov) |
| **Task Managers** | zoznam TaskManagerov – kliknite na ten náš: **Metrics** ukazuje rozdelenie pamäte (heap, managed, network…), **Logs** jeho log |
| **Job Manager** | **Configuration** – overte, že tam vidíte nastavenia z `FLINK_PROPERTIES` |
| **Jobs** | bežiace a skončené joby |

V **Job Manager → Configuration** vyhľadajte `checkpointing` a `numberOfTaskSlots`.

## Prvý job cez Flink CLI

Flink obsahuje pár vzorových programov. Odošleme klasický **WordCount**:

```terminal:execute
command: flink run -d /opt/flink/examples/streaming/WordCount.jar
session: 1
```

`-d` (detached) znamená, že príkaz nečaká na dokončenie. Zoznam jobov:

```terminal:execute
command: flink list -a
session: 1
```

Job je krátky (spracuje vstavané vety a skončí), takže ho nájdete medzi **Completed Jobs**.
V Flink UI otvorte **Jobs → Completed Jobs → WordCount** a pozrite sa na:

- **job graph** – operátory spojené šípkami; čo je v jednom boxe a čo sú samostatné kroky?
- **parallelism** každého operátora (predvolene `1`),
- záložku **Timeline**.

> V ďalších labách budeme joby púšťať hlavne cez SQL. CLI (`flink run`, `flink cancel`,
> `flink savepoint`) sa vráti pri prevádzke a troubleshootingu.
