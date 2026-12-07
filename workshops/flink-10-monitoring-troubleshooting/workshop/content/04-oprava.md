---
title: Oprava príčiny
---

# Oprava príčiny

Odstránime drahý výraz. Paralelizmus necháme **1**:

```terminal:execute
command: flink cancel $(jobid lab10) && flink-sql -f /opt/sql/03-fixed.sql
session: 1
```

```editor:open-file
file: ~/sql/03-fixed.sql
```

Po pol minúte:

```terminal:execute
command: flink-top
session: 1
```

```terminal:execute
command: kafka consumer-groups --describe --group flink-base-orders
session: 1
```

Oba vertexy sú takmer celý čas **idle**. `LAG` klesol na stovky – to je len rozdiel medzi
checkpointmi. Job s **jedným** subtaskom dobehol celú históriu (desaťtisíce správ) za pár
desiatok sekúnd.

> **Postup, ktorý si zapamätať:**
> 1. nájdi vertex, ktorý je *busy* a nie je *backpressured*,
> 2. zisti, **čo** v ňom je (`EXPLAIN`, názov vertexu, kód UDF),
> 3. skontroluj skew (SubTasks, Data Skew),
> 4. oprav príčinu. Paralelizmus je až posledná možnosť, nie prvá.
>
> Pri vlastnom kóde (UDF, DataStream) pomôže **FlameGraph** na vertexe. Zapína sa voľbou
> `rest.flamegraph.enabled: true`, tu je vypnutý.

Nechajte job bežať – v ďalšom kroku ho rozbijeme.
