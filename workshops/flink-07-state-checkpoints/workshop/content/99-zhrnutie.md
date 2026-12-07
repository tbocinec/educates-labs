---
title: Zhrnutie
---

# Zhrnutie

| Situácia | Čo Flink použije | Čo ste videli |
|----------|------------------|---------------|
| pád TaskManagera | posledný **checkpoint** (automaticky) | počty pokračovali, offsety sa vrátili |
| plánovaný reštart | **savepoint** (`flink stop` → `execution.state-recovery.path`) | počty pokračovali |
| nový job bez stavu | `scan.startup.mode` | počty od nuly |

- Checkpoint = **stav + offsety** v jednom konzistentnom bode.
- Checkpointy musia byť na **zdieľanom** úložisku (S3, Blob, HDFS).
- `flink cancel` stav zahodí. Na zastavenie, ktoré chcete obnoviť, používajte `flink stop`.
- Zmena SQL dotazu môže obnovu zo savepointu znemožniť – vyskúšajte si ju vopred.

## Upratanie

```terminal:execute
command: gen stop all
session: 1
```

```terminal:execute
command: QUIT;
session: 2
```

Ďalej: **Konektory, CDC a end-to-end exactly-once**.
