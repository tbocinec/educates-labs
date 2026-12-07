---
title: Zhrnutie
---

# Zhrnutie

| Príznak | Kde ho vidieť | Čo to znamená |
|---------|---------------|---------------|
| zdroj *backpressured*, ďalší vertex *busy* | Flink UI, `flink-top`, REST | úzke miesto je ten *busy* vertex |
| `LAG` consumer group rastie | `kafka consumer-groups`, Kafka UI | job nestíha vstup |
| checkpointy trvajú desiatky sekúnd | Checkpoints → History | backpressure brzdí aj checkpoint barrier |
| jeden subtask má 0 záznamov | SubTasks, Data Skew, `skew` v REST | málo kľúčov alebo horúci kľúč |
| `RESTARTING` ↔ `RUNNING`, `numRestarts` rastie | Exceptions → posledný `Caused by` | poison pill – reštart nepomôže |

**Postup pri pomalom jobe:** busy vertex → čo v ňom beží → skew → oprava príčiny → až potom paralelizmus.

## Upratanie

```terminal:execute
command: gen stop all
session: 1
```

```terminal:execute
command: flink list
session: 1
```

Ďalej: **Patterns & AI**.
