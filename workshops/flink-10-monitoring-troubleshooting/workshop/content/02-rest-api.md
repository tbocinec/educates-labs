---
title: To isté cez REST API
---

# To isté cez REST API

Flink UI je len klient REST API. Monitoring a skripty používajú to isté API.

ID jobu:

```terminal:execute
command: J=$(jobid lab10); echo $J
session: 1
```

Vertexy jobu (ID a názvy):

```terminal:execute
command: rest /jobs/$J | grep -E '"(id|name|parallelism)"' | head -8
session: 1
```

Busy a backpressure pre všetky subtasky vertexu. Prvý vertex je zdroj:

```terminal:execute
command: V=$(rest /jobs/$J | grep -m1 '"id"' | cut -d'"' -f4); rest "/jobs/$J/vertices/$V/subtasks/metrics?get=busyTimeMsPerSecond,backPressuredTimeMsPerSecond,idleTimeMsPerSecond"
session: 1
```

Každá metrika má `min`, `max`, `avg`, `sum` a `skew` cez všetky subtasky. Tri časy sa sčítajú
na **1000 ms za sekundu**: task je buď *busy*, *backpressured*, alebo *idle*.

Rovnaký pohľad pre všetky vertexy naraz:

```terminal:execute
command: flink-top
session: 1
```

```
lab10-slow-consumer  (…)
  vertex                                                p  busy backpr  idle
  Source: KafkaSource-default_catalog.default_database  1     0   1000     1
  GroupAggregate[4] -> Calc[5] -> heavy_out[6]: Writer  1   999      0     1
```

> **Do monitoringu patrí:** `busyTimeMsPerSecond` a `backPressuredTimeMsPerSecond` (max cez subtasky),
> lag consumer group, trvanie checkpointov a `numRestarts`. Prometheus reporter vystaví tie isté
> metriky. Výpočet je rovnaký ako tu.
