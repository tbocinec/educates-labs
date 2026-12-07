---
title: Nečinná partícia
---

# Nečinná partícia

Watermark zdroja je **minimum** watermarkov všetkých partícií, ktoré číta. Keď do niektorej
partície nič nechodí, jej watermark stojí. Spolu s ním stojí watermark celého zdroja.

Generátor senzorov spustíme s **jedným** senzorom. Všetky správy majú rovnaký kľúč a skončia
v **jednej** z troch partícií:

```terminal:execute
command: gen stop orders && gen start sensors --keys 1 --rate 5 --seed 3
session: 1
```

```terminal:execute
command: kafka get-offsets --topic sensors
session: 1
```

Dáta má len jedna partícia, ďalšie dve majú `0`.

## Bez idle timeoutu

Naše prostredie má `table.exec.source.idle-timeout = 10 s`. Flinkový default je `0 ms` = vypnuté.
Vypnite ho:

```terminal:execute
command: SET 'table.exec.source.idle-timeout' = '0 ms';
session: 2
```

> **Najprv si tipnite:** dáta chodia 5 za sekundu. Koľko 10-sekundových okien uvidíte za minútu?

```terminal:execute
command: SELECT window_start, COUNT(*) AS readings FROM TABLE(TUMBLE(TABLE sensors, DESCRIPTOR(ts), INTERVAL '10' SECOND)) GROUP BY window_start, window_end;
session: 2
```

**Nič.** Ani po minúte. Dotaz beží a dáta prichádzajú, ale okno sa nikdy nezavrie.

Vo Flink UI otvorte job, kliknite na box `GlobalWindowAggregate` → **Watermarks**:

```
No Watermark (Watermarks are only available if EventTime is used)
```

Hláška je zavádzajúca. Event time používame. Watermark ešte **nikdy nevznikol**, lebo dve partície
sa neozvali.

```terminal:interrupt
session: 2
```

## Oprava

```terminal:execute
command: SET 'table.exec.source.idle-timeout' = '10 s';
session: 2
```

```terminal:execute
command: SELECT window_start, COUNT(*) AS readings FROM TABLE(TUMBLE(TABLE sensors, DESCRIPTOR(ts), INTERVAL '10' SECOND)) GROUP BY window_start, window_end;
session: 2
```

Po asi 10 sekundách Flink označí prázdne partície ako **nečinné** a prestane na ne čakať.
Okná začnú chodiť. Okná, ktoré mali dáta, majú po `50` záznamov.

```terminal:interrupt
session: 2
```

> **V praxi** to robí: topic s viac partíciami než producentov, málo kľúčov, noc bez prevádzky alebo
> nový topic. Príznak: job beží, `numRecordsIn` rastie, ale okná nič nepošlú a watermark stojí.
> Riešenie: idle timeout, alebo v DataStream API `WatermarkStrategy.withIdleness(...)`.
> Pozor: keď sa nečinná partícia znova ozve so starými dátami, môžu byť neskoré.
