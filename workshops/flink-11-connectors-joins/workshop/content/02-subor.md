---
title: CSV súbor ako tabuľka
---

# CSV súbor ako tabuľka

V adresári `data/` je súbor s krajinami a obchodnými regiónmi:

```editor:open-file
file: ~/data/countries.csv
```

Adresár je pripojený ako `/opt/data` v JobManageri, TaskManageri aj SQL Cliente. Zdroj beží na
TaskManageri, preto ho musí vidieť aj TaskManager. V produkcii je to S3, Azure Blob alebo HDFS.

```terminal:execute
command: |-
  CREATE TABLE countries (
    country       STRING,
    country_name  STRING,
    region        STRING,
    sales_manager STRING
  ) WITH (
    'connector' = 'filesystem',
    'path'      = 'file:///opt/data/countries.csv',
    'format'    = 'csv'
  );
session: 2
```

```terminal:execute
command: SELECT * FROM countries;
session: 2
```

Aj tento dotaz skončí. Súborový zdroj **predvolene prečíta súbor raz**. Ak nastavíte
`'source.monitor-interval' = '10 s'`, sleduje adresár a číta aj nové súbory – je z neho stream.

```terminal:execute
command: SELECT region, COUNT(*) AS countries FROM countries GROUP BY region;
session: 2
```

> **Typické použitie:** referenčné dáta, ktoré sa menia zriedka (kurzy, regióny, mapovania kódov).
> Rovnaký konektor vie aj **zapisovať** súbory (CSV, JSON, Parquet…) – napríklad archív zo streamu
> do dátového jazera.
