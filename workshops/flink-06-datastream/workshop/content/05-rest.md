---
title: 'Druhý spôsob: REST API'
---

# Druhý spôsob: REST API

JAR sa do clustra dá dostať aj inak než cez `flink run`. Flink UI a skripty v CI používajú **REST API**
JobManagera. Má dva kroky: nahrať JAR (`POST /jars/upload`) a spustiť ho (`POST /jars/:id/run`).

Zrušte aktuálny job a odošlite ten istý program cez REST:

```terminal:execute
command: flink cancel $(jobid sensor-buckets)
session: 1
```

```terminal:execute
command: datastream --rest
session: 1
```

Vo výstupe vidíte oba kroky: najprv odpoveď na upload (`"status":"success"` a názov súboru),
potom odpoveď na spustenie s `jobid`.

Pozrite, čo je v clustri nahraté:

```terminal:execute
command: rest /jars
session: 1
```

Teraz otvorte **Flink UI → Submit New Job**. Uvidíte tam nahraný JAR. Tretí spôsob, ako ho
spustiť, je kliknúť na neho a zadať triedu `training.SensorBuckets`. Tak to robí Web UI.

A job beží vo **Running Jobs** presne tak ako predtým.

> Spôsoby, ako sa kód dostane do Flinku, ste videli tri: `flink run`, REST a Web UI.
> Všetky ukazujú do **session clustra**. V produkcii sa JAR zvyčajne zabalí do image
> a spúšťa sa v **application mode** (napríklad cez Flink Kubernetes Operator). To je téma
> časti o nasadení na Kubernetes.
