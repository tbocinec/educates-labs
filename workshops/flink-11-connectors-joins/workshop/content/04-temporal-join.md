---
title: "Temporal join: zákazník v čase objednávky"
---

# Temporal join: zákazník v čase objednávky

Zákazník mení úroveň (`tier`) aj mesto. Pre výkaz chceme úroveň, ktorú mal **v čase objednávky** –
nie dnešnú a nie poslednú známu. Toto je **event-time temporal join**.

Potrebuje **verziovanú tabuľku**: primárny kľúč a čas udalosti s watermarkom. Topic `customers`
je číta `upsert-kafka` s kľúčom `customer_id` – pridáme len watermark:

```terminal:execute
command: CREATE TABLE customers_v (WATERMARK FOR ts AS ts - INTERVAL '5' SECOND) LIKE customers;
session: 2
```

```terminal:execute
command: |-
  SELECT o.order_id, o.ts AS ordered, o.customer_id, c.tier, c.country,
         c.ts AS customer_version
  FROM orders AS o
  JOIN customers_v FOR SYSTEM_TIME AS OF o.ts AS c
    ON o.customer_id = c.customer_id;
session: 2
```

`customer_version` je čas verzie zákazníka, ktorá sa použila. Je vždy **pred** `ordered` – Flink
vybral poslednú verziu platnú v čase objednávky.

Rozdiel oproti regular joinu z labu 03: keď sa zákazníkovi neskôr zmení úroveň, staré výsledky
sa **neopravia**. Objednávka si drží úroveň zo svojho času. Presne to chce účtovníctvo.

```terminal:interrupt
session: 2
```

> **Prečo výsledok mešká?** Temporal join čaká na **watermark z oboch strán**. Kým watermark
> zákazníkov nedosiahne čas objednávky, Flink nevie, či ešte nepríde novšia verzia. Generátor
> zákazníkov posiela zmeny zriedka, preto výsledky chodia v dávkach.
>
> Objednávky, pre ktoré ešte neexistuje žiadna verzia zákazníka (úplne prvé sekundy), inner join vynechá.

## Plus súbor: región zákazníka

K temporal joinu pridáme regular join s CSV súborom:

```terminal:execute
command: |-
  SELECT o.order_id, c.tier, c.country, k.region, k.sales_manager, o.amount
  FROM orders AS o
  JOIN customers_v FOR SYSTEM_TIME AS OF o.ts AS c ON o.customer_id = c.customer_id
  JOIN countries AS k ON c.country = k.country;
session: 2
```

Jeden dotaz teraz spája **dva Kafka topicy a súbor**. Súbor sa načíta raz do stavu joinu.

```terminal:interrupt
session: 2
```
