---
title: Zmeňte kód a nasaďte ho znova
---

# Zmeňte kód a nasaďte ho znova

Takto vyzerá bežný vývoj: upravíte kód, zbalíte ho a nasadíte novú verziu.
Zmeníme veľkosť koša z 10 sekúnd na 5.

Najprv **zrušte bežiaci job**. Ak by ste ho nezrušili, bežali by dva a zaberali by dva sloty:

```terminal:execute
command: flink cancel $(jobid sensor-buckets)
session: 1
```

Zmeňte konštantu `BUCKET_MS`:

```terminal:execute
command: sed -i 's/BUCKET_MS = 10_000/BUCKET_MS = 5_000/' ~/datastream/SensorBuckets.java
session: 1
```

```editor:select-matching-text
file: ~/datastream/SensorBuckets.java
text: BUCKET_MS = 5_000
```

Skompilujte a odošlite novú verziu:

```terminal:execute
command: datastream
session: 1
```

Počkajte asi pol minúty, kým sa nový job rozbehne, a potom čítajte **nové** výstupy asi 30 sekúnd
(na konci príkaz skončí hláškou o timeoute, to je v poriadku):

```terminal:execute
command: kafka console-consumer --topic sensor-buckets --timeout-ms 30000
session: 1
```

Pozrite sa na `bucket_end`. Pri koši 10 s končili všetky hodnoty na `0000`. Teraz sa striedajú
`…0000` a `…5000`, lebo kôš má 5 sekúnd.

> **Čo sa stalo so stavom?** Nová verzia začala od nuly. `OffsetsInitializer.latest()` číta len nové
> správy a po `flink cancel` žiadny stav neostal. V produkcii by ste job zastavili cez `flink stop`
> (savepoint) a nasadili novú verziu z neho. Preto majú operátory `uid`. To je téma workshopu o stave.
