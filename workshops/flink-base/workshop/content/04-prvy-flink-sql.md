---
title: Prvý Flink SQL
---

# Prvý Flink SQL

Teraz najdôležitejšie: SQL nad Kafkou. Tabuľky `orders`, `sensors`, `clicks` a ďalšie sú už
**vytvorené** (súbor `sql/00-init.sql`) – každá je len *popis*, ako čítať príslušný topic.
Žiadne dáta sa nekopírujú.

Uistite sa, že generátory bežia (`gen status`), a v **druhom termináli** spustite SQL Client:

```terminal:execute
command: flink-sql
session: 2
```

Počkajte na prompt `Flink SQL>`.

## Zoznámenie s tabuľkami

```terminal:execute
command: SHOW TABLES;
session: 2
```

```terminal:execute
command: DESCRIBE orders;
session: 2
```

Všimnite si stĺpce `kafka_partition` a `kafka_offset` (metadáta z Kafky) a `WATERMARK FOR ts`
– o tom bude celá časť o čase.

## Prvý dotaz

```terminal:execute
command: SELECT * FROM orders LIMIT 5;
session: 2
```

Dostanete 5 riadkov – ale **dotaz stále beží**. Pozrite sa do Flink UI (**Running Jobs**): job je
v stave `RUNNING`. Streamingový dotaz nad Kafkou sa sám neskončí, pretože topic nemá „koniec“ –
môžu prísť ďalšie správy. Zastavíme ho:

```terminal:interrupt
session: 2
```

## Dotaz, ktorý nikdy neskončí

```terminal:execute
command: SELECT customer_id, COUNT(*) AS orders, SUM(amount) AS revenue FROM orders GROUP BY customer_id;
session: 2
```

Sledujte výstup: pre každého zákazníka sa výsledok **opakovane aktualizuje**, ako prichádzajú
nové objednávky. V tabuľke vidíte stĺpec `op` (`+I`, `-U`, `+U`) – to je *changelog*.
Pozrite sa do Flink UI: v **Running Jobs** je nový job. Zastavte dotaz:

```terminal:interrupt
session: 2
```

SQL Client vypíše `Query terminated` a vráti sa k promptu. Job z Flink UI zmizne.

## Časové okno

```terminal:execute
command: SELECT window_start, location, COUNT(*) AS readings, ROUND(AVG(humidity),1) AS avg_humidity FROM TABLE(TUMBLE(TABLE sensors, DESCRIPTOR(ts), INTERVAL '10' SECOND)) GROUP BY window_start, window_end, location;
session: 2
```

Výsledok prichádza po **10-sekundových oknách** a každý riadok sa objaví len raz (`+I`).
Prvé riadky uvidíte až po chvíli – tabuľka najprv čítala už nahromadené správy.

```terminal:interrupt
session: 2
```

## Job, ktorý beží stále: INSERT

`SELECT` v SQL Client zmizne, keď klienta zavriete. Skutočný job je `INSERT INTO`.
Vytvoríme výstupný topic a zapíšeme doň len vlhké miesta:

```terminal:execute
command: CREATE TABLE humid_readings (sensor_id STRING, location STRING, humidity DOUBLE, ts TIMESTAMP(3)) WITH ('connector' = 'kafka', 'topic' = 'humid_readings', 'properties.bootstrap.servers' = 'kafka:9092', 'format' = 'json');
session: 2
```

```terminal:execute
command: INSERT INTO humid_readings SELECT sensor_id, location, humidity, ts FROM sensors WHERE humidity > 65;
session: 2
```

SQL Client vypíše `Job ID` a vráti sa k promptu – job beží v clustri. Overte to:

```terminal:execute
command: flink list
session: 1
```

V **Flink UI → Running Jobs → insert-into…** si pozrite:

- **job graph** (zdroj → filter → sink),
- záložku **Checkpoints** – počet dokončených checkpointov rastie každých 10 sekúnd,
- v **Overview** je teraz o **1 slot menej** voľný.

A výsledok v Kafke:

```terminal:execute
command: kafka console-consumer --topic humid_readings --from-beginning --max-messages 3
session: 1
```

## Upratanie

Zastavte job (Job ID z `flink list`):

```terminal:execute
command: flink cancel $(flink list 2>/dev/null | grep -E 'insert-into' | grep RUNNING | awk '{print $4}')
session: 1
```

A SQL Client zatvorte:

```terminal:execute
command: QUIT;
session: 2
```

> **Čo sa nestratilo?** Topic `humid_readings` v Kafke zostal. Čo sa **stratilo**: definícia tabuľky
> `humid_readings` – SQL Client používa katalóg v pamäti, takže po zatvorení zmizne. Preto `flink-sql`
> pri každom štarte načíta `sql/00-init.sql`.
