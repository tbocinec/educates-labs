---
title: Neskoré dáta
---

# Neskoré dáta

Generátor posiela 20 % objednávok s časom udalosti až o **20 s** starším. Watermark však
čaká len **5 s**.

> **Najprv si tipnite:** objednávka s `ts = 10:00:03` príde o `10:00:18`. Okno `10:00:00–10:00:10`
> sa zavrelo okolo `10:00:15`. Čo s ňou Flink urobí?

Odpoveď: **zahodí ju**. Okno už poslalo výsledok `+I` a Flink ho neopravuje. Neskorá udalosť
sa nezapočíta nikam a job pokračuje bez chyby.

## Kde to vidieť

Spustite znova dotaz s oknom:

```terminal:execute
command: SELECT window_start, window_end, COUNT(*) AS orders FROM TABLE(TUMBLE(TABLE orders, DESCRIPTOR(ts), INTERVAL '10' SECOND)) GROUP BY window_start, window_end;
session: 2
```

Vo Flink UI otvorte tento job, kliknite na box `GlobalWindowAggregate` a otvorte záložku **Metrics**.
Kliknite na **Add metric** a vyberte `…GlobalWindowAggregate….numLateRecordsDropped`.
Počkajte pol minúty. Hodnota **rastie** – každá jednotka je zahodená objednávka.

> **Pozor pri čítaní histórie.** Keď job dobieha starú históriu topicu, neskoré záznamy sa skoro
> nezahadzujú. Watermark sa posiela periodicky (predvolene každých 200 ms). Pri rýchlom čítaní
> histórie stihne medzi dvoma watermarkami prejsť veľa záznamov naraz, a tak väčšina neskorých
> „nestihne“ byť neskorá. Zahadzovanie uvidíte až na **nových** dátach. Preto má metrika zmysel
> sledovať až po dobehnutí.

```terminal:interrupt
session: 2
```

> **V praxi:** `numLateRecordsDropped` patrí do monitoringu každého jobu s oknami. Keď začne rásť,
> niektorý zdroj mešká viac, než watermark dovolí, alebo sa zmenil spôsob, akým zdroj posiela dáta.
