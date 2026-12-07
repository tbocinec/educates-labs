---
title: Checkpointy v UI
---

# Checkpointy v UI

Vo Flink UI otvorte **Jobs → Running Jobs → orders-per-customer → Checkpoints**. Sú tu štyri záložky:

| Záložka | Čo tam nájdete |
|---------|----------------|
| **Overview** | počty (*Triggered, Completed, Failed, Restored*), posledný dokončený checkpoint a jeho cesta, *Latest Savepoint*, *Latest Restore* |
| **History** | posledné checkpointy: trvanie, veľkosť, stav – rozkliknite na jednotlivé operátory |
| **Summary** | min / priemer / max trvania a veľkosti |
| **Configuration** | interval (10 s), režim `EXACTLY_ONCE`, timeout, koľko sa ich drží |

Na čo sa pozrieť:

- **Completed** rastie každých 10 sekúnd.
- **Failed: 1** hneď po štarte je normálne. Prvý checkpoint sa spustil skôr, než sa všetky tasky
  rozbehli (v logu JobManagera: `Failed to trigger checkpoint … since Checkpoint triggering task … is not being executed`).
  Ak *Failed* rastie aj potom, je to problém.
- V **Overview → Operators** má najväčší stav operátor `GroupAggregate` – tam sú počty. Zdroj má len
  pár bajtov: **offsety Kafky**.

> **Offsety sú súčasťou checkpointu.** Flink si pamätá, kde v každej partícii skončil,
> spolu so stavom agregácie. Po obnove pokračuje presne odtiaľ. Preto sa nič nezapočíta dvakrát
> ani nevynechá. Commit do consumer group v Kafke je len informácia pre monitoring.

## Checkpointy na disku

```terminal:execute
command: docker exec flink-base-jobmanager-1 bash -c 'ls /checkpoints/*/'
session: 1
```

Pre každý job je adresár s jeho ID:

- `chk-N` – posledný dokončený checkpoint. Flink drží predvolene **jeden**
  (`execution.checkpointing.num-retained: 1`) a staršie maže.
- `shared`, `taskowned` – súbory, ktoré zdieľa viac checkpointov (pri inkrementálnych checkpointoch).

> **V produkcii** je `/checkpoints` zdieľané úložisko – S3, Azure Blob, GCS, HDFS. Lokálny disk
> by po páde stroja nepomohol. JobManager aj všetky TaskManagery musia vidieť tú istú cestu.
