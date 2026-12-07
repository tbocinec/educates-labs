---
title: Zhrnutie
---

# Zhrnutie

| Krok | Čo ste videli | Čo si zapamätať |
|------|---------------|-----------------|
| `SELECT 'ahoj'` | aj mini dotaz je job | ohraničený vstup → job skončí |
| tabuľka nad Kafkou | `CREATE TABLE` je len popis | konektor, formát, metadáta, watermark |
| `SELECT` nad Kafkou | dotaz nikdy neskončí | streaming = nekonečný vstup |
| `GROUP BY` | `+I / -U / +U` | výsledok je **changelog**, agregácia drží **stav** |
| `INSERT` do `kafka` | `doesn't support consuming update changes` | append-only sink nevie opravy → `upsert-kafka` s `PRIMARY KEY` |
| `EXPLAIN CHANGELOG_MODE` | `Exchange hash[...]`, `[I,UA]` | shuffle a typ zmien vidno pred spustením |
| regular join | opravy starých výsledkov | stav rastie → `STATE_TTL` |
| Table API | rovnaký plán | SQL a Table API sa dajú kombinovať |

## Upratanie

```terminal:execute
command: gen stop all
session: 1
```

```terminal:execute
command: QUIT;
session: 2
```

Ďalej: **Čas, watermarky a okná**.
