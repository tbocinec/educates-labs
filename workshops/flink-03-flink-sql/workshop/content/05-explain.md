---
title: "EXPLAIN: čo Flink naozaj spustí"
---

# EXPLAIN: čo Flink naozaj spustí

`EXPLAIN` ukáže plán dotazu bez spustenia. `CHANGELOG_MODE` k nemu pridá, aké zmeny
(`I`, `UB`, `UA`, `D`) tečú medzi operátormi:

```terminal:execute
command: EXPLAIN CHANGELOG_MODE INSERT INTO revenue_per_customer_upsert SELECT customer_id, COUNT(*), SUM(amount) FROM orders GROUP BY customer_id;
session: 2
```

Výstup má tri časti: *Abstract Syntax Tree* (ako ste dotaz napísali), *Optimized Physical Plan*
a *Optimized Execution Plan*. Pozrite sa na **Optimized Physical Plan** a čítajte ho **zdola nahor**:

```
Sink(table=[...revenue_per_customer_upsert], ...)               changelogMode=[NONE]
+- Calc(select=[customer_id, CAST(...) AS orders, ...])         changelogMode=[I,UA]
   +- GroupAggregate(groupBy=[customer_id], ...)                changelogMode=[I,UA]
      +- Exchange(distribution=[hash[customer_id]])             changelogMode=[I]
         +- Calc(select=[customer_id, amount])                  changelogMode=[I]
            +- TableSourceScan(table=[[... orders ...]], ...)   changelogMode=[I]
```

| Riadok | Čo hovorí |
|--------|-----------|
| `TableSourceScan` | čítanie Kafky, len inserty (`I`) |
| `Calc` | výber stĺpcov – Flink číta len `customer_id` a `amount` |
| `Exchange(distribution=[hash[customer_id]])` | **shuffle** podľa zákazníka. Vo Flink UI je to šípka `HASH` |
| `GroupAggregate … [I,UA]` | agregácia posiela inserty a „nové hodnoty“ (`UA` = `+U`) |

> **Zaujímavosť:** v SQL Cliente ste videli `-U` aj `+U`. Tu agregácia posiela len `UA`.
> Upsert sink pozná kľúč a starú hodnotu nepotrebuje, preto ju plánovač vynechal.
> Do append-only sinku by nešlo ani `UA` – preto chyba z predchádzajúceho kroku.

**V praxi:** `EXPLAIN` je prvý krok pri pomalom dotaze. Hľadajte `Exchange` (shuffle),
stavové operátory (`GroupAggregate`, `Join`) a `changelogMode` s `UB` a `D`.
To sú miesta, ktoré stoja pamäť a sieť.

## Zastavte zápisový job

```terminal:execute
command: flink list
session: 1
```

```terminal:execute
command: flink cancel $(flink list 2>/dev/null | grep 'insert-into' | awk '{print $4}')
session: 1
```
