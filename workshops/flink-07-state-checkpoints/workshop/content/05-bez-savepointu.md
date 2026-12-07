---
title: Bez savepointu (bonus)
---

# Bez savepointu (bonus)

Čo ak job zrušíme `cancel` a spustíme znova **bez** savepointu?

```terminal:execute
command: flink cancel $(flink list 2>/dev/null | grep 'orders-per-customer' | awk '{print $4}')
session: 1
```

> **Najprv si tipnite:** dotaz číta od `latest-offset`. Aké čísla uvidíme?

```terminal:execute
command: |-
  INSERT INTO orders_per_customer
  SELECT customer_id, COUNT(*), SUM(amount)
  FROM orders /*+ OPTIONS('scan.startup.mode' = 'latest-offset') */
  GROUP BY customer_id;
session: 2
```

```terminal:execute
command: SELECT * FROM orders_per_customer;
session: 2
```

Počty začali **znova od nuly**. Nový job nemá stav a podľa `latest-offset` začal od konca topicu.
Celá história sa stratila.

```terminal:interrupt
session: 2
```

Dve veci, ktoré si treba zapamätať:

1. **`scan.startup.mode` platí len pre job bez stavu.** Pri obnove z checkpointu alebo savepointu
   ho Flink ignoruje a pokračuje z offsetov uložených v stave.
2. **S `earliest-offset`** by nový job prepočítal všetko od začiatku topicu a čísla by sedeli –
   ale len ak Kafka ešte drží celú históriu (retencia). Pri veľkých topicoch to trvá hodiny.

Zrušte job:

```terminal:execute
command: flink cancel $(flink list 2>/dev/null | grep 'orders-per-customer' | awk '{print $4}')
session: 1
```
