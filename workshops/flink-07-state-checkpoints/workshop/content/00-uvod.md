---
title: Úvod a štart prostredia
---

# 07 · Stav, checkpointy a savepointy

Spustíme **stavový** job – počet objednávok a tržbu na zákazníka. Potom ho skúsime rozbiť:

1. sledujeme **checkpointy** vo Flink UI a na disku,
2. **zabijeme TaskManager** – stratia sa počty?
3. job zastavíme so **savepointom** a spustíme znova,
4. (bonus) spustíme ho **bez savepointu** – čo sa stratí.

```
orders (Kafka) ──► Flink: COUNT, SUM podľa customer_id ──► orders_per_customer (Kafka, upsert)
                         │
                         └── stav: pre každého zákazníka počet a súčet
                             checkpoint každých 10 s → /checkpoints
```

## Štart

```terminal:execute
command: lab wait
session: 1
```

> Ak terminál hlási `lab: command not found`, načítajte profil: `source ~/.bashrc`.
> Ak `lab wait` čaká dlhšie ako 5 minút, pozrite log: `cat /tmp/lab-up.log`.

```terminal:execute
command: gen start orders --rate 5 --seed 1
session: 1
```

```terminal:execute
command: flink-sql
session: 2
```
