---
title: Savepoint a obnova
---

# Savepoint a obnova

Checkpoint je pre **pád**. Flink ho riadi sám a sám ho maže. **Savepoint** je pre **plánovaný**
reštart: upgrade Flinku, nová verzia dotazu, presun na iný cluster. Vytvoríte ho vy a patrí vám.

## Zastavenie so savepointom

```terminal:execute
command: flink stop $(flink list 2>/dev/null | grep 'orders-per-customer' | awk '{print $4}')
session: 1
```

Výstup:

```
Savepoint completed. Path: file:/checkpoints/savepoints/savepoint-xxxxxx-xxxxxxxxxxxx
```

`flink stop` najprv urobí savepoint a až potom job ukončí. Na rozdiel od `flink cancel` nič nestratíte.
Zoznam savepointov (najnovší prvý):

```terminal:execute
command: lab savepoints
session: 1
```

## Obnova

Nechajte job chvíľu stáť – objednávky medzitým pribúdajú. Potom v SQL Cliente povedzte, odkiaľ
obnoviť. **Cestu skopírujte** z výstupu `lab savepoints`:

```
SET 'execution.state-recovery.path' = 'file:///checkpoints/savepoints/savepoint-xxxxxx-xxxxxxxxxxxx';
```

A spustite **ten istý** dotaz:

```terminal:execute
command: |-
  INSERT INTO orders_per_customer
  SELECT customer_id, COUNT(*), SUM(amount)
  FROM orders /*+ OPTIONS('scan.startup.mode' = 'latest-offset') */
  GROUP BY customer_id;
session: 2
```

Voľba `execution.state-recovery.path` platí pre **každý ďalší** job v tejto relácii SQL Clientu –
aj pre obyčajný `SELECT`, ktorý by sa zo savepointu obnoviť nevedel. Hneď ju preto zrušte:

```terminal:execute
command: RESET 'execution.state-recovery.path';
session: 2
```

```terminal:execute
command: SELECT * FROM orders_per_customer;
session: 2
```

Počty pokračujú. Započítali sa aj objednávky z času, keď job stál. V UI je v
**Checkpoints → Overview → Latest Restore** cesta k savepointu.

```terminal:interrupt
session: 2
```

> **Kedy obnova nevyjde.** Flink priraďuje stav operátorom podľa ich ID. V SQL ID vznikajú z plánu,
> takže zmena dotazu (nový stĺpec, iný `GROUP BY`, iný join) môže zmeniť plán a stav sa nenapáruje.
> Vtedy obnova zlyhá, alebo s `execution.state-recovery.ignore-unclaimed-state = true` časť stavu zahodí.
> V DataStream API sa to rieši pevnými `uid()` na operátoroch. Pred zmenou SQL jobu v produkcii
> si obnovu vyskúšajte na kópii.
