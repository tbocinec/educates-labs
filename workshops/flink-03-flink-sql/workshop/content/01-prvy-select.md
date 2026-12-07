---
title: Prvý SELECT bez tabuliek
---

# Prvý SELECT bez tabuliek

Flink SQL je štandardné SQL. Najjednoduchší dotaz nepotrebuje žiadnu tabuľku:

```terminal:execute
command: SELECT 'ahoj';
session: 2
```

Výsledok má jeden riadok a stĺpec `op` s hodnotou `+I` (*insert*). Flink aj takýto mini dotaz
spustí ako **job**. Vo Flink UI ho nájdete v **Jobs → Completed Jobs**. Skončil, lebo vstup mal
jeden riadok a ďalší už neprídu.

## Aliasy, čas a výpočty

```terminal:execute
command: SELECT 'ahoj' AS pozdrav, CURRENT_TIMESTAMP AS teraz, 1 + 1 AS vysledok;
session: 2
```

- `AS` dá stĺpcu meno, inak by sa volal `EXPR$0`.
- `CURRENT_TIMESTAMP` je čas spracovania – „teraz“ podľa hodín stroja.

## Funkcie

Flink má stovky vstavaných funkcií. Zoznam: `SHOW FUNCTIONS;`.

```terminal:execute
command: SELECT UPPER('flink') AS velke, CHAR_LENGTH('flink') AS dlzka, DATE_FORMAT(CURRENT_TIMESTAMP, 'yyyy-MM-dd') AS dnes;
session: 2
```

## Dáta priamo v dotaze: VALUES

`VALUES` vytvorí malú dočasnú tabuľku. Hodí sa na rýchle skúšanie:

```terminal:execute
command: |-
  SELECT product, price, price * 1.23 AS with_vat
  FROM (VALUES ('laptop', 899.00), ('phone', 599.00), ('dock', 189.00)) AS t(product, price)
  WHERE price > 500;
session: 2
```

`WHERE` vyradil `dock`. Výpočet `price * 1.23` je nový stĺpec. Doteraz nič nové oproti
bežnej databáze. Rozdiel príde, keď vstup **nikdy neskončí**.
