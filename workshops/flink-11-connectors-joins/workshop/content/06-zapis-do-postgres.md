---
title: Výsledok späť do PostgreSQL
---

# Výsledok späť do PostgreSQL

Tržbu podľa kategórie zapíšeme do databázy. Odtiaľ ju môže čítať reporting, aplikácia alebo BI.

Tabuľku v PostgreSQL vytvoríme vopred. Flink tabuľky v databáze nezakladá:

```terminal:execute
command: psql -c 'CREATE TABLE revenue_by_category (category TEXT PRIMARY KEY, orders BIGINT, revenue NUMERIC(12,2))'
session: 1
```

Flink tabuľka nad ňou. **Primárny kľúč** prepne JDBC sink do režimu **upsert**
(`INSERT … ON CONFLICT … DO UPDATE` v PostgreSQL):

```terminal:execute
command: |-
  CREATE TABLE revenue_by_category (
    category STRING,
    orders   BIGINT,
    revenue  DECIMAL(12, 2),
    PRIMARY KEY (category) NOT ENFORCED
  ) WITH (
    'connector'  = 'jdbc',
    'url'        = 'jdbc:postgresql://postgres:5432/shop',
    'table-name' = 'revenue_by_category',
    'username'   = 'lab',
    'password'   = 'lab'
  );
session: 2
```

```terminal:execute
command: SET 'pipeline.name' = 'revenue-to-postgres';
session: 2
```

```terminal:execute
command: |-
  INSERT INTO revenue_by_category
  SELECT p.category, COUNT(*), SUM(o.amount)
  FROM (SELECT *, PROCTIME() AS pt FROM orders) AS o
  JOIN products FOR SYSTEM_TIME AS OF o.pt AS p ON o.product = p.product
  GROUP BY p.category;
session: 2
```

Pozrite sa do databázy. Spustite príkaz viackrát, čísla rastú:

```terminal:execute
command: psql -c 'SELECT * FROM revenue_by_category ORDER BY category'
session: 1
```

V tabuľke sú stále **tri riadky**. Každá zmena výsledku (`+U`) sa prepíše na `UPDATE` existujúceho
riadku. Bez primárneho kľúča by JDBC sink len pridával riadky a nevedel by spracovať opravy.

> **Kedy sa zapisuje?** JDBC sink zbiera riadky do dávok. Zapíše ich pri zaplnení dávky,
> po `sink.buffer-flush.interval` a pri každom checkpointe. Pri páde sa niektoré zmeny zapíšu
> znova – pri upserte podľa kľúča to nevadí (*idempotentný zápis*).

## Upratanie

```terminal:execute
command: flink cancel $(jobid revenue-to-postgres)
session: 1
```
