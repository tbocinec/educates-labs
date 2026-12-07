---
title: "Interval join: objednávka a platba"
---

# Interval join: objednávka a platba

Platba príde **po** objednávke, zvyčajne do 30 sekúnd. Spárujeme ich, ale len vtedy, ak platba
prišla **do 1 minúty**:

```terminal:execute
command: |-
  SELECT o.order_id, o.ts AS ordered, p.ts AS paid,
         TIMESTAMPDIFF(SECOND, o.ts, p.ts) AS seconds_to_pay, p.`method`
  FROM orders AS o
  JOIN payments AS p
    ON o.order_id = p.order_id
   AND p.ts BETWEEN o.ts AND o.ts + INTERVAL '1' MINUTE;
session: 2
```

> `method` je v Flink SQL rezervované slovo, preto je v spätných úvodzovkách.

Podmienka na čas je to, čo robí z joinu **interval join**. Flink si pamätá objednávku len
1 minútu (plus oneskorenie watermarku). Potom ju zo stavu zmaže – stav nerastie donekonečna.

```terminal:interrupt
session: 2
```

## Nezaplatené objednávky

> **Najprv si tipnite:** ako nájsť objednávky, ku ktorým platba **neprišla**? Kedy to Flink môže vedieť?

```terminal:execute
command: |-
  SELECT o.order_id, o.ts, o.amount
  FROM orders AS o
  LEFT JOIN payments AS p
    ON o.order_id = p.order_id
   AND p.ts BETWEEN o.ts AND o.ts + INTERVAL '1' MINUTE
  WHERE p.order_id IS NULL;
session: 2
```

Výsledok **nepríde hneď**. Flink musí počkať, kým watermark prejde `ts + 1 minúta`. Až vtedy
je isté, že platba už nepríde. Potom pošle objednávku s prázdnou stranou platby. Je to asi 10 %
objednávok (`--payments-pct 90`).

```terminal:interrupt
session: 2
```

> **V praxi:** „nezaplatené do X minút“, „zásielka nedoručená do 2 dní“, „prihlásenie bez
> odhlásenia“ – všetko sú interval joiny alebo okná. Bez časovej podmienky by to bol regular join
> s nekonečným stavom.
