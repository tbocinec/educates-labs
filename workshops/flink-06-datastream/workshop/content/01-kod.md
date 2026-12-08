---
title: Prečítajte si kód
---

# Prečítajte si kód

Otvorte program. Má asi 100 riadkov:

```editor:open-file
file: ~/datastream/SensorBuckets.java
```

Job počíta merania po senzoroch v **desaťsekundových košoch podľa času udalosti**. Okno si tu
napísali ručne. Všimnite si, že kód má štyri očíslované bloky. Prejdite ich:

| Blok v kóde | Čo sa tam deje | Vo svete SQL |
|-------------|----------------|--------------|
| **1. Source** | `KafkaSource` číta topic `sensors`; `WatermarkStrategy` s toleranciou 5 s a `withIdleness` | `CREATE TABLE … WITH ('connector'='kafka')` + `WATERMARK FOR ts AS ts - INTERVAL '5' SECOND` |
| **2. Transformácia** | `keyBy(r -> r.sensor_id)` a `process(new BucketCounter())` | `GROUP BY sensor_id` + okno |
| **3. Sinky** | `sinkTo(...)` do `sensor-buckets` a **side output** neskorých meraní do `sensor-late` | `INSERT INTO …` |
| **4. Spustenie** | `env.execute("sensor-buckets")` | odoslanie dotazu |

Pozrite sa na triedu `BucketCounter` pri spodku súboru:

```editor:select-matching-text
file: ~/datastream/SensorBuckets.java
text: class BucketCounter
```

- **`MapState<Long, Long>`** je stav kľúča: pre každý senzor pamätá počet meraní v každom koši.
- **`registerEventTimeTimer(bucketEnd - 1)`** si zaregistruje časovač. Keď watermark prejde koniec koša,
  zavolá sa `onTimer` a kôš sa vypíše.
- Ak je kôš pre meranie **už vypísaný**, meranie je neskoré. Nejde do stavu, ale do **side outputu**.

> **Otázka na rozmýšľanie:** v SQL to robí jedna dvojica riadkov (`TUMBLE` + `GROUP BY`).
> Čo všetko ste tu museli napísať sami? (Stav, časovač, neskoré dáta, `uid`.) A čo vďaka tomu
> viete urobiť, čo v SQL nejde? (Vlastná logika pre neskoré dáta, ľubovoľný stav.)

Všimnite si aj `.uid("...")` pri každom operátore. Podľa nich Flink priradí uložený stav operátorom
pri obnove zo savepointu. Bez nich by ich vygeneroval z tvaru programu.
