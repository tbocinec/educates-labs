---
title: Zhrnutie
---

# Zhrnutie

| Join | Zápis | Stav vo Flinku | Kedy ho použiť |
|------|-------|----------------|----------------|
| regular | `a JOIN b ON …` | obe strany, bez konca (→ `STATE_TTL`) | malé tabuľky, potrebujete opravy |
| lookup | `JOIN dim FOR SYSTEM_TIME AS OF a.proctime` | žiadny / cache | číselník v databáze, aktuálna hodnota |
| temporal | `JOIN versioned FOR SYSTEM_TIME AS OF a.ts` | verzie číselníka | hodnota platná v čase udalosti |
| interval | `ON … AND b.ts BETWEEN a.ts AND a.ts + INTERVAL …` | len časové okno | dve udalosti, ktoré k sebe patria v čase |

| Konektor | Zdroj | Sink |
|----------|-------|------|
| `kafka` / `upsert-kafka` | stream | append / upsert |
| `jdbc` | ohraničený scan, lookup | append alebo upsert (s `PRIMARY KEY`) |
| `filesystem` | ohraničený (alebo sledovanie adresára) | súbory (CSV, JSON, Parquet…) |

## Upratanie

```terminal:execute
command: gen stop all
session: 1
```

```terminal:execute
command: QUIT;
session: 2
```
