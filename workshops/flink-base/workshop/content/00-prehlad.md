---
title: Prehľad prostredia
---

# Flink Base – spoločné prostredie

Toto je **základné prostredie** celého školenia. Všetky ďalšie laby (SQL, časové okná,
stav a checkpointy, troubleshooting…) začínajú presne tu – s tými istými službami, tými
istými tabuľkami a tými istými generátormi dát. Čo sa naučíte teraz, použijete celý deň.

Nič sa tu nerozbíja ani nebuduje – cieľom je **zoznámiť sa s prostredím** a overiť, že
všetko funguje.

## Čo máte k dispozícii

```
                    ┌──────────────┐   orders / sensors / clicks   ┌─────────────────┐
  gen start …  ───► │  generátory  │ ────────────────────────────► │      Kafka      │ ◄── Kafka UI
                    └──────────────┘        (JSON správy)          │  (KRaft, 1 node)│     :8080
                                                                    └────────┬────────┘
                                                                             │ topics
                    ┌──────────────┐     ┌────────────────────────┐         ▼
  flink-sql   ───►  │  SQL Client  │ ──► │  Flink 2.3 cluster      │ ◄── Flink UI :8081
                    └──────────────┘     │  JobManager + TaskMgr  │
                                         │  4 slotov, checkpointy │
                                         └────────────────────────┘
```

| Služba | Na čo slúži | Ako sa k nej dostanete |
|--------|-------------|------------------------|
| **Kafka 4.2** (KRaft) | zdroj a cieľ dát; topicy `orders`, `sensors`, `clicks`, `users`, `payments` (3 partície) a `customers` (compacted) | príkaz `kafka …`, **Kafka UI** |
| **Kafka UI** | prehliadanie topicov, správ, consumer groups | záložka dashboardu *Kafka UI* |
| **Flink 2.3.0** | JobManager + 1 TaskManager so 4 slotmi, checkpoint každých 10 s | záložka *Flink UI*, príkaz `flink …` |
| **SQL Client** | interaktívne SQL nad Flinkom, tabuľky sú už pripravené | príkaz `flink-sql` |
| **Generátory** | púšťajú reálne vyzerajúce dáta do Kafky, dajú sa nastavovať | príkaz `gen …` |

## Pomocné príkazy

Všetko sú len tenké obaly nad `docker compose` – nemusíte si pamätať názvy kontajnerov.

| Príkaz | Čo robí |
|--------|---------|
| `lab status` / `lab stats` | stav služieb / spotreba pamäte |
| `lab reset` | zmaže všetko a spustí prostredie od nuly |
| `gen start orders` | spustí generátor (`orders`, `sensors`, `clicks`, alebo `all`) |
| `gen stop all` | zastaví generátory |
| `kafka topics --list` | ľubovoľný Kafka nástroj (`kafka-<nástroj>.sh`) |
| `flink-sql` | SQL Client s načítanými tabuľkami |
| `flink list` | Flink CLI (`list`, `cancel`, `run`, `savepoint`…) |

> **Tip:** Workshop je rozdelený na stránky. Príkazy v šedých blokoch spustíte kliknutím –
> nemusíte nič prepisovať.
