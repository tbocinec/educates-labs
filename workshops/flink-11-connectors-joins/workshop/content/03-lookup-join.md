---
title: "Lookup join: Kafka + PostgreSQL"
---

# Lookup join: Kafka + PostgreSQL

Ku každej objednávke chceme kategóriu a cenníkovú cenu produktu z PostgreSQL. Číselník má byť
**aktuálny** – keď niekto zmení cenu v databáze, nové objednávky ju majú vidieť hneď.

**Lookup join** sa pri každej objednávke pozrie do databázy (`SELECT … WHERE product = ?`).
Potrebuje *processing time* – `PROCTIME()` – a zápis `FOR SYSTEM_TIME AS OF`:

```terminal:execute
command: |-
  CREATE TEMPORARY VIEW orders_pt AS
  SELECT *, PROCTIME() AS pt FROM orders /*+ OPTIONS('scan.startup.mode' = 'latest-offset') */;
session: 2
```

```terminal:execute
command: |-
  SELECT o.order_id, o.product, p.category, p.list_price, o.amount
  FROM orders_pt AS o
  JOIN products FOR SYSTEM_TIME AS OF o.pt AS p
    ON o.product = p.product;
session: 2
```

Nechajte dotaz bežať a v **hornom** termináli zmeňte cenu notebooku:

```terminal:execute
command: psql -c "UPDATE products SET list_price = 999.00 WHERE product = 'laptop'"
session: 1
```

Nové objednávky `laptop` majú hneď `999.00` (v našom teste: 17 objednávok s `899.00`, potom už len `999.00`).
Staršie riadky výsledku sa **nezmenili**. Lookup join nič neopravuje, každú objednávku spáruje raz.

```terminal:interrupt
session: 2
```

> **Cena za aktuálnosť:** jeden dotaz do databázy na každú udalosť. Pri tisícoch udalostí za sekundu
> je to záťaž pre databázu. JDBC konektor má **cache** – predvolene je vypnutá (`'lookup.cache' = 'NONE'`).
> Dá sa zapnúť: `'lookup.cache' = 'PARTIAL'`, `'lookup.partial-cache.max-rows' = '10000'`,
> `'lookup.partial-cache.expire-after-write' = '1 min'`. Potom zmena ceny „dorazí“ až po vypršaní cache.

| | Regular join | Lookup join |
|---|---|---|
| stav vo Flinku | obe strany | žiadny (prípadne cache) |
| zmena číselníka | opraví staré výsledky | platí len pre nové udalosti |
| záťaž | pamäť Flinku | dotazy do databázy |
