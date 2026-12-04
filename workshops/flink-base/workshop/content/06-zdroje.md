---
title: Zdroje a riešenie problémov
---

# Zdroje a riešenie problémov

Každý účastník dostane **vlastné** prostredie. Pozrime sa, koľko ho stojí.

## Spotreba pamäte

Teraz by mal bežať jeden alebo viac generátorov. Zmerajte:

```terminal:execute
command: lab stats
session: 1
```

Typický výsledok (jeden účastník, tri generátory, bežiaci SQL dotaz):

| Služba | Pamäť | Poznámka |
|--------|-------|----------|
| Kafka | ~0,5 GB | heap 512 MB |
| Flink TaskManager | ~0,5 GB | limit procesu 1,6 GB (`taskmanager.memory.process.size`) |
| Flink JobManager | ~0,5 GB | limit procesu 1 GB |
| Kafka UI | ~0,3 GB | |
| 3 × generátor | ~0,25 GB | |
| SQL Client | ~0,3–0,4 GB | len keď je zapnutý |
| **Spolu** | **~2,3 GB** | |

Zmerané aj pri zvýšenej záťaži (3 generátory po 500 udalostí/s a stavový job s paralelizmom 4):
~2,5 GB aj so SQL Clientom. Pre rezervu počítame **~3 GB na účastníka** (v clustri s 20 účastníkmi
je to ~60 GB). Educates docker daemon má pridelených 5 GB.

## Keď niečo nefunguje

| Príznak | Pravdepodobná príčina | Riešenie |
|---------|-----------------------|----------|
| `lab: command not found` | profil sa nenačítal | `source ~/.bashrc` |
| `lab wait` nikdy neskončí | služba sa nespustila | `lab status`, potom `docker compose logs <služba>` |
| `flink-sql` zlyhá s `Connection refused` | JobManager ešte nebeží | počkajte na `lab wait` |
| Dotaz nevracia nič | generátor nebeží | `gen status` → `gen start …` |
| `No resources available` / job visí na *Scheduled* | všetky 4 sloty sú obsadené | `flink list`, zrušte nepotrebný job (`flink cancel <id>`) |
| Okno nikdy nevráti výsledok | nečinná partícia / pomalý watermark | časť o čase; teraz pomáha `idle-timeout` |
| Po zatvorení SQL Client zmizli tabuľky | katalóg v pamäti | `flink-sql` ich načíta zo `sql/00-init.sql` |
| Čokoľvek iné | | `lab reset` – všetko od nuly (stratíte dáta) |

## Obsadenosť slotov

Keď spustíte viac jobov, sloty sa míňajú. Skúste:

```terminal:execute
command: flink list
session: 1
```

Každý bežiaci job so `parallelism 1` zaberá aspoň jeden slot z 4. Kým nezrušíte staré dotazy,
nové sa nemusia spustiť. Toto je otázka, ktorá sa v praxi opakuje – sloty sú prvý limit
clustra.

## Úloha na záver

1. Spustite **dva** `SELECT` dotazy naraz (druhý terminál, dve SQL Client relácie – otvorte
   si tretí terminál).
2. Pozrite sa na Flink UI Overview: koľko slotov je voľných?
3. Čo by sa stalo, keby ste spustili päť dotazov? Skúste a sledujte job v stave `SCHEDULED`.
