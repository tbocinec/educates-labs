---
title: Úvod a štart prostredia
---

# 11 · Kafka, PostgreSQL, súbory a joiny

Flink nie je len „Kafka → Kafka“. V tomto labe spojíte tri rôzne zdroje a vyskúšate štyri druhy joinov:

```
  Kafka: orders, payments, customers ──┐
                                       ├──► Flink SQL ──► PostgreSQL: revenue_by_category
  PostgreSQL: products (číselník) ─────┤
                                       │
  CSV súbor: countries.csv ────────────┘
```

| Krok | Zdroj | Join | Otázka, na ktorú odpovedá |
|------|-------|------|---------------------------|
| 1 | PostgreSQL | – | ako čítať tabuľku z databázy |
| 2 | CSV súbor | – | ako čítať súbor, dávka vs. stream |
| 3 | Kafka + PostgreSQL | **lookup join** | aká je cena produktu *teraz*? |
| 4 | Kafka + Kafka + súbor | **temporal join** | aká bola úroveň zákazníka *v čase objednávky*? |
| 5 | Kafka + Kafka | **interval join** | zaplatil zákazník do minúty? |
| 6 | → PostgreSQL | – | ako zapísať výsledok späť do databázy |

## Štart

V tomto labe beží aj **PostgreSQL** (`lab.env` zapína profil `db`):

```terminal:execute
command: lab wait
session: 1
```

> Ak terminál hlási `lab: command not found`, načítajte profil: `source ~/.bashrc`.
> Ak `lab wait` čaká dlhšie ako 5 minút, pozrite log: `cat /tmp/lab-up.log`.

Objednávky – 90 % z nich zákazník do 30 sekúnd zaplatí (topic `payments`). A zákazníci:

```terminal:execute
command: gen start orders --rate 5 --seed 1 --payments-pct 90 && gen start customers
session: 1
```

```terminal:execute
command: flink-sql
session: 2
```
