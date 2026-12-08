---
title: Kompilácia a odoslanie jobu
---

# Kompilácia a odoslanie jobu

Príkaz `datastream` urobí tri veci:

1. skompiluje zdrojáky z `~/datastream/` (`javac`),
2. zbalí ich do JAR súboru,
3. odošle ho do clustra príkazom `flink run -d`.

```terminal:execute
command: datastream
session: 1
```

Trvá to asi pol minúty. Na konci uvidíte `Job has been submitted with JobID …`.

> Z čoho sa JAR skladá? Len z dvoch tried (`SensorBuckets`, `SensorReading`). Flink aj Kafka konektor
> už sú v clustri v adresári `/opt/flink/lib`, preto ich netreba baliť do JAR-ky. V Maven projekte sa
> to robí závislosťami so scope `provided`.

Pozrite sa, čo Flink spustil:

```terminal:execute
command: flink list
session: 1
```

Potom otvorte **Flink UI** (záložka vyššie) → **Running Jobs** → `sensor-buckets`.

Čo hľadať:

- **Graf jobu** má dva bloky: `Source: sensors-source` a `bucket-counter -> (Sink: Writer …, Sink: Writer …)`. Druhý je operátor zreťazený s oboma sinkmi (chain, o ktorom ste sa učili). Názvy pochádzajú z `.name(...)` v kóde.
- Hrana medzi blokmi je **HASH** – to je `keyBy`. Presne ten istý shuffle, aký ste videli pri `GROUP BY` v SQL.
- **Watermarks** na operátore `bucket-counter` – rastú spolu s časom udalostí.
- Job beží s paralelizmom 1 (predvolená hodnota). Zaberá **jeden slot**.
