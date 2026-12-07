---
title: Stavový job
---

# Stavový job

## Výstupná tabuľka

Jeden aktuálny riadok na zákazníka, preto `upsert-kafka` s primárnym kľúčom:

```terminal:execute
command: |-
  CREATE TABLE orders_per_customer (
    customer_id INT,
    orders      BIGINT,
    revenue     DECIMAL(12, 2),
    PRIMARY KEY (customer_id) NOT ENFORCED
  ) WITH (
    'connector' = 'upsert-kafka',
    'topic' = 'orders_per_customer',
    'properties.bootstrap.servers' = 'kafka:9092',
    'key.format' = 'json',
    'value.format' = 'json'
  );
session: 2
```

## Job

```terminal:execute
command: SET 'pipeline.name' = 'orders-per-customer';
session: 2
```

```terminal:execute
command: |-
  INSERT INTO orders_per_customer
  SELECT customer_id, COUNT(*), SUM(amount)
  FROM orders /*+ OPTIONS('scan.startup.mode' = 'latest-offset') */
  GROUP BY customer_id;
session: 2
```

Hint `OPTIONS` zmení voľbu tabuľky len pre tento dotaz. Job začne čítať **od konca topicu**
(`latest-offset`) – počíta len nové objednávky. Prečo je to dôležité, uvidíte v poslednom kroku.

## Výsledok

Výsledok čítame z Kafky ďalším dotazom. Tabuľka `orders_per_customer` sa dá použiť aj ako zdroj –
`upsert-kafka` z nej vráti aktuálny stav na kľúč:

```terminal:execute
command: SELECT * FROM orders_per_customer;
session: 2
```

Čísla rastú. **Zapamätajte si** približný počet pre zákazníka 1. Potom dotaz zastavte
(job `INSERT` beží ďalej):

```terminal:interrupt
session: 2
```
