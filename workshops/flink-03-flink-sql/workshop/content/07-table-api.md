---
title: To isté v Table API (bonus)
---

# To isté v Table API (bonus)

SQL nie je jediný spôsob. **Table API** je to isté v kóde (Java, Python). Za oboma je ten istý
plánovač a ten istý runtime. Výsledný job je rovnaký.

Otvorte program:

```editor:open-file
file: ~/tableapi/OrdersTableApi.java
```

Porovnajte ho so SQL z predchádzajúcich krokov:

| SQL | Table API |
|-----|-----------|
| `CREATE TABLE orders (...) WITH ('connector' = 'kafka', ...)` | `env.createTemporaryTable("orders", TableDescriptor.forConnector("kafka")...)` |
| `SELECT ... FROM orders WHERE amount > 400` | `orders.filter($("amount").isGreater(400)).select(...)` |
| `TUMBLE(... INTERVAL '10' SECOND)` + `GROUP BY` | `.window(Tumble.over(lit(10).seconds()).on($("ts")).as("w")).groupBy(...)` |
| `EXPLAIN` | `table.explain()` |
| SQL nad výsledkom Table API | `env.createTemporaryView(...)` + `env.sqlQuery(...)` |

Spustite ho. Príkaz `table-api` program skompiluje (`javac`) a odošle cez `flink run` do vášho clustra:

```terminal:execute
command: table-api OrdersTableApi.java
session: 1
```

Trvá to asi minútu. Program spustí tri krátke joby za sebou a výsledky vypíše v tvare
`+I[1018, dock, 495.98]`. Vo Flink UI sa medzitým objavia v **Running Jobs**.

Na čo sa pozrieť:

- **`explain()`** – plán má rovnaké časti ako SQL `EXPLAIN`, vrátane `Exchange(distribution=[hash[product]])`.
  Operátor sa tu volá `GroupWindowAggregate`, lebo Table API používa vlastný zápis okien.
  SQL s `TUMBLE(TABLE ...)` vytvorí `WindowAggregate`.
- **Posledný výsledok** je SQL dotaz nad objektom z Table API. Oba svety sa dajú voľne kombinovať.
- V kóde je metóda `printFirst`. Prečíta N riadkov a zavrie výsledok, čím zruší job.
  Bežné `execute().print()` by nad nekonečným streamom čakalo navždy. SQL Client to robí za vás.

> **Kedy čo?** SQL je jednoduchšie na čítanie, review a zdieľanie s analytikmi a DBA.
> Table API sa hodí, keď je dotaz súčasťou aplikácie: skladá sa v kóde, testuje unit testami
> a kombinuje s DataStream API.
