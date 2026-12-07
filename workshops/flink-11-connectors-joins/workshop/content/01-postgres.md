---
title: Tabuľka z PostgreSQL
---

# Tabuľka z PostgreSQL

## Čo je v databáze

Databáza `shop` má číselník produktov (súbor `db/01-shop.sql` sa načítal pri prvom štarte):

```terminal:execute
command: psql -c 'SELECT * FROM products'
session: 1
```

## Tá istá tabuľka vo Flinku

Konektor `jdbc` potrebuje URL, meno tabuľky a prihlasovacie údaje. Typy stĺpcov sa musia dať
previesť (`TEXT` → `STRING`, `NUMERIC(10,2)` → `DECIMAL(10,2)`):

```terminal:execute
command: |-
  CREATE TABLE products (
    product    STRING,
    category   STRING,
    list_price DECIMAL(10, 2),
    PRIMARY KEY (product) NOT ENFORCED
  ) WITH (
    'connector'  = 'jdbc',
    'url'        = 'jdbc:postgresql://postgres:5432/shop',
    'table-name' = 'products',
    'username'   = 'lab',
    'password'   = 'lab'
  );
session: 2
```

> Heslo v DDL je v poriadku len v labe. V produkcii patria tajomstvá do katalógu, do premenných
> prostredia alebo do Kubernetes Secretu, nie do SQL súboru v gite.

```terminal:execute
command: SELECT * FROM products;
session: 2
```

Dotaz **skončí**. JDBC zdroj prečíta tabuľku raz (`SELECT` do databázy) a hotovo – je *ohraničený*.
Vo Flink UI je job v **Completed Jobs**.

## Dávkový režim

Nad ohraničenými zdrojmi sa dá použiť aj dávkový režim. Výsledok je len konečný, bez `op`:

```terminal:execute
command: SET 'execution.runtime-mode' = 'batch';
session: 2
```

```terminal:execute
command: SELECT category, COUNT(*) AS products, AVG(list_price) AS avg_price FROM products GROUP BY category;
session: 2
```

```terminal:execute
command: SET 'execution.runtime-mode' = 'streaming';
session: 2
```

> **Čo JDBC konektor nie je:** nie je to CDC. Zmeny v tabuľke po prečítaní Flink nevidí.
> Na priebežné zmeny z databázy sa používa CDC (Debezium, Flink CDC) – to je časť o konektoroch.
