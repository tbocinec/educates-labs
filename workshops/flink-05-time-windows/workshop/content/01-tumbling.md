---
title: Tumbling okno a watermark
---

# Tumbling okno a watermark

Počet objednávok v **10-sekundových oknách**. Stĺpec `emitted` ukazuje, **kedy** Flink výsledok poslal:

```terminal:execute
command: |-
  SELECT window_start, window_end, COUNT(*) AS orders, CURRENT_TIMESTAMP AS emitted
  FROM TABLE(TUMBLE(TABLE orders, DESCRIPTOR(ts), INTERVAL '10' SECOND))
  GROUP BY window_start, window_end;
session: 2
```

Na začiatku prídu výsledky rýchlo za sebou. Flink spracúva históriu topicu. Potom prichádza
**jeden riadok každých 10 sekúnd**.

> **Najprv si tipnite:** okno `10:00:00–10:00:10` končí o `10:00:10`. Kedy príde jeho výsledok?

Porovnajte `window_end` a `emitted` pri nových riadkoch. Výsledok príde približne **5–6 sekúnd po
konci okna**. Okno sa zavrie, až keď **watermark** prekročí jeho koniec. Watermark je o 5 s
za najnovšou udalosťou.

Každé okno má presne **jeden riadok** a stĺpec `op` je vždy `+I`. Okno sa pošle raz a viac sa
nemení. Preto sa výsledok okna dá zapísať aj do append-only sinku, napríklad do bežného `kafka`.

## Watermark vo Flink UI

Otvorte **Flink UI → Running Jobs →** job s `SELECT window_start…`. V grafe kliknite na box
s `GlobalWindowAggregate` a otvorte záložku **Watermarks**. Pri každom subtasku je číslo
(milisekundy od roku 1970) a stĺpec *Datetime of Watermark Timestamp* – ten istý čas v časovom
pásme vášho prehliadača. Dáta v `ts` sú v UTC.

Obnovte stránku niekoľkokrát. Watermark sa posúva spolu s dátami a je o niekoľko sekúnd starší
než aktuálny čas. Ak by watermark stál, okná by sa nikdy nezavreli. To uvidíme v kroku 4.

> **Prečo dva boxy?** Plán má `LocalWindowAggregate` (predpočíta v každom subtasku zdroja) a
> `GlobalWindowAggregate` (spojí čiastkové výsledky). Tejto optimalizácii sa hovorí *two-phase aggregation*.

```terminal:interrupt
session: 2
```
