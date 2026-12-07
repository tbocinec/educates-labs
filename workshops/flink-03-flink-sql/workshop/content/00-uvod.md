---
title: Úvod a štart prostredia
---

# 03 · Flink SQL krok za krokom

Začneme úplne jednoducho – `SELECT 'ahoj'` – a postupne pridáme Kafku, agregáciu, zápis,
plán dotazu a join. Na konci si to isté pozriete aj v **Table API** (Java).

| Krok | Čo sa naučíte | |
|------|---------------|---|
| 1 | SELECT bez tabuliek, funkcie, `VALUES` | povinné |
| 2 | tabuľka nad Kafka topicom, metadáta, nekonečný dotaz | povinné |
| 3 | agregácia a **changelog** `+I / -U / +U` | povinné |
| 4 | zápis do Kafky: **typická chyba** a oprava cez `upsert-kafka` | povinné |
| 5 | `EXPLAIN` – shuffle a changelog v pláne | povinné |
| 6 | join so zákazníkmi a `STATE_TTL` | povinné |
| 7 | to isté v Table API | bonus |

## Štart

```terminal:execute
command: lab wait
session: 1
```

> Ak terminál hlási `lab: command not found`, načítajte profil: `source ~/.bashrc`.
> Ak `lab wait` čaká dlhšie ako 5 minút, pozrite log: `cat /tmp/lab-up.log`.

Spustite generátor objednávok – 5 za sekundu, 5 zákazníkov. `--seed 1` znamená, že všetci
dostanú rovnaké dáta:

```terminal:execute
command: gen start orders --rate 5 --seed 1
session: 1
```

V **dolnom termináli** spustite SQL Client a počkajte na prompt `Flink SQL>`:

```terminal:execute
command: flink-sql
session: 2
```

Otvorte si aj Flink UI. Každý dotaz, ktorý spustíte, sa tam objaví ako job:

```dashboard:open-dashboard
name: Flink UI
```
