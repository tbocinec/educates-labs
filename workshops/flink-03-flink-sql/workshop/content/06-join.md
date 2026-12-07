---
title: Join so zákazníkmi a STATE_TTL
---

# Join so zákazníkmi a STATE_TTL

Objednávka má len `customer_id`. Meno a úroveň vernostného programu sú v topicu `customers`.
Je to **číselník**: pre každého zákazníka platí posledná správa.

Spustite generátor zákazníkov. Najprv pošle všetkých 5 zákazníkov, potom občas zmení úroveň
(`tier`) alebo mesto:

```terminal:execute
command: gen start customers
session: 1
```

## Číselník ako tabuľka

Tabuľka `customers` používa konektor `upsert-kafka` s kľúčom `customer_id`:

```terminal:execute
command: SELECT customer_id, name, city, tier FROM customers;
session: 2
```

Najprv 5 riadkov `+I`. Po chvíli príde zmena – `-U` so starou hodnotou a `+U` s novou.
Flink číta topic ako **changelog**: správa s rovnakým kľúčom je aktualizácia.

```terminal:interrupt
session: 2
```

## Join

```terminal:execute
command: |-
  SELECT o.order_id, o.customer_id, c.name, c.tier, o.amount
  FROM orders AS o
  JOIN customers AS c ON o.customer_id = c.customer_id;
session: 2
```

Každá objednávka teraz má meno a úroveň zákazníka. Sledujte výstup asi pol minúty.
Okrem `+I` uvidíte aj riadky `-U` a `+U`. Keď sa zákazníkovi zmení `tier` alebo mesto, Flink
**opraví aj staré výsledky joinu**: pre každú jeho staršiu objednávku pošle `-U` (starý riadok)
a `+U` (nový riadok).

> **Prečo?** Toto je *regular join*. Flink si pamätá **všetky objednávky aj všetkých zákazníkov**
> v stave. Keď sa zmení jedna strana, prepočíta spárované riadky z druhej strany.
> Je to presné, ale stav rastie s každou objednávkou – **donekonečna**.

```terminal:interrupt
session: 2
```

## STATE_TTL: koľko si pamätať

Hint `STATE_TTL` (od Flink 1.19) určí, ako dlho si join pamätá riadky **každej strany zvlášť**:

```terminal:execute
command: |-
  SELECT /*+ STATE_TTL('o' = '1h', 'c' = '1d') */
         o.order_id, o.customer_id, c.name, c.tier, o.amount
  FROM orders AS o
  JOIN customers AS c ON o.customer_id = c.customer_id;
session: 2
```

- `'o' = '1h'` – objednávka sa v stave drží hodinu od posledného zápisu. Neskoršia zmena zákazníka
  už staršie objednávky neopraví.
- `'c' = '1d'` – zákazník sa drží deň. Ak sa deň nezmení, zmizne zo stavu. Ďalšia objednávka
  ho nenájde, kým nepríde nová správa o zákazníkovi.

> **Pozor:** keď má tabuľka v dotaze alias (`o`, `c`), hint musí použiť **alias**, nie meno tabuľky.
> Pre celý job sa dá TTL nastaviť aj voľbou `table.exec.state.ttl`. Hint má prednosť.

```terminal:interrupt
session: 2
```

> **Iné typy joinov.** Ak potrebujete „úroveň zákazníka **v čase objednávky**“ a nechcete opravovať
> staré výsledky, použite *temporal join* (`FOR SYSTEM_TIME AS OF`). Pre číselník v databáze
> sa používa *lookup join*. Oba si vyskúšate v labe **11 · Kafka, PostgreSQL, súbory a joiny**.

## Bonus: kde sú tabuľky po zatvorení klienta?

```terminal:execute
command: QUIT;
session: 2
```

```terminal:execute
command: flink-sql
session: 2
```

```terminal:execute
command: SHOW TABLES;
session: 2
```

`orders`, `customers` a ďalšie sú späť, lebo `flink-sql` pri štarte znova načíta `sql/00-init.sql`.
Tabuľka `revenue_per_customer_upsert` **zmizla** – katalóg je len v pamäti klienta. Topic v Kafke
zostal. V produkcii sa preto používa trvalý katalóg (Hive Metastore, JDBC katalóg a pod.)
alebo sa definície tabuliek držia v gite a nasadzujú spolu s jobom.
