---
title: Tabuľka nad Kafkou
---

# Tabuľka nad Kafkou

Pri štarte SQL Client načítal súbor `sql/00-init.sql` s tabuľkami nad Kafka topicmi:

```terminal:execute
command: SHOW TABLES;
session: 2
```

## Ako vyzerá definícia

```terminal:execute
command: SHOW CREATE TABLE orders;
session: 2
```

Prečítajte si ju po častiach:

| Časť | Význam |
|------|--------|
| `order_id BIGINT, … ts TIMESTAMP(3)` | stĺpce = polia JSON správy |
| `kafka_partition INT METADATA FROM 'partition' VIRTUAL` | **metadáta** zo správy (partícia, offset); `VIRTUAL` = len na čítanie |
| `WATERMARK FOR ts AS ts - INTERVAL '5' SECOND` | `ts` je **čas udalosti**, správy môžu meškať do 5 s. O tom je časť o čase |
| `'connector' = 'kafka'`, `'topic' = 'orders'` | odkiaľ čítať |
| `'scan.startup.mode' = 'earliest-offset'` | nový dotaz číta topic **od začiatku** |
| `'format' = 'json'` | ako rozparsovať hodnotu správy |

> **Tabuľka neobsahuje dáta.** Je to len *popis*, ako čítať topic. Žiadne dáta sa nekopírujú.
> `CREATE TABLE` sa zapíše do **katalógu**. Tu je to katalóg v pamäti SQL Clientu, ktorý po
> zatvorení zmizne.

## Nekonečný dotaz

```terminal:execute
command: SELECT order_id, customer_id, product, amount, kafka_partition, kafka_offset FROM orders;
session: 2
```

Riadky stále pribúdajú. Najprv rýchlo (história topicu), potom 5 za sekundu (nové objednávky).
**Dotaz sa sám neskončí** – topic nemá koniec. Vo Flink UI je job v **Running Jobs**.

Všimnite si `kafka_partition`: zákazník (`customer_id`) je vždy v tej istej partícii,
lebo kľúč správy je `customer_id`.

Zastavte dotaz:

```terminal:interrupt
session: 2
```

## Filter a vypočítané stĺpce

```terminal:execute
command: |-
  SELECT order_id,
         UPPER(product) AS product,
         amount,
         CAST(amount * 1.23 AS DECIMAL(10, 2)) AS with_vat,
         CASE WHEN amount >= 300 THEN 'big' ELSE 'small' END AS size
  FROM orders
  WHERE amount > 100;
session: 2
```

Všetko funguje **riadok po riadku**. Flink si nemusí nič pamätať, takže tento dotaz nemá
žiadny *stav*. Ide len *filter + projekcia*.

```terminal:interrupt
session: 2
```
