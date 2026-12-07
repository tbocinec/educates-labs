---
title: "Zápis do Kafky: chyba a oprava"
---

# Zápis do Kafky: chyba a oprava

`SELECT` zobrazuje výsledok v klientovi. Skutočná pipeline výsledok **zapisuje** cez
`INSERT INTO`. Zapíšeme tržbu na zákazníka do nového topicu.

## Prvý pokus

Výstupná tabuľka s konektorom `kafka`:

```terminal:execute
command: |-
  CREATE TABLE revenue_per_customer (
    customer_id INT,
    orders      BIGINT,
    revenue     DECIMAL(12, 2)
  ) WITH (
    'connector' = 'kafka',
    'topic' = 'revenue_per_customer',
    'properties.bootstrap.servers' = 'kafka:9092',
    'format' = 'json'
  );
session: 2
```

> **Najprv si tipnite:** pôjde to?

```terminal:execute
command: INSERT INTO revenue_per_customer SELECT customer_id, COUNT(*), SUM(amount) FROM orders GROUP BY customer_id;
session: 2
```

Nepôjde:

```
Table sink 'default_catalog.default_database.revenue_per_customer' doesn't support consuming
update changes which is produced by node GroupAggregate(groupBy=[customer_id], ...)
```

**Prečo:** konektor `kafka` vie len **pridávať** správy (*append-only*). Agregácia však posiela
aj opravy (`-U/+U`). Flink by nevedel, ako „opraviť“ správu, ktorá už je v Kafke. Preto dotaz
odmietne ešte pred spustením. Je to dobrá vlastnosť, nie chyba Flinku.

## Oprava: upsert-kafka

Konektor `upsert-kafka` zapisuje každý výsledok so **kľúčom**. Novšia správa s rovnakým kľúčom
nahrádza staršiu. Potrebuje `PRIMARY KEY` a formát kľúča:

```terminal:execute
command: |-
  CREATE TABLE revenue_per_customer_upsert (
    customer_id INT,
    orders      BIGINT,
    revenue     DECIMAL(12, 2),
    PRIMARY KEY (customer_id) NOT ENFORCED
  ) WITH (
    'connector' = 'upsert-kafka',
    'topic' = 'revenue_per_customer',
    'properties.bootstrap.servers' = 'kafka:9092',
    'key.format' = 'json',
    'value.format' = 'json'
  );
session: 2
```

`NOT ENFORCED` znamená, že Flink unikátnosť **nekontroluje**. Kľúč je informácia pre plánovač
a pre konektor.

```terminal:execute
command: INSERT INTO revenue_per_customer_upsert SELECT customer_id, COUNT(*), SUM(amount) FROM orders GROUP BY customer_id;
session: 2
```

Tentoraz SQL Client vypíše `Job ID` a vráti sa k promptu. **Job beží v clustri** aj vtedy, keď
SQL Client zavriete. Vo Flink UI je v **Running Jobs**.

## Čo je v topicu

```terminal:execute
command: kafka console-consumer --topic revenue_per_customer --from-beginning --max-messages 6 --formatter-property print.key=true
session: 1
```

Kľúč je `{"customer_id":1}` a hodnota je aktuálny výsledok. Pre toho istého zákazníka je v topicu
viac správ. Platí vždy **posledná**. Ak by bol topic *compacted*, Kafka by staré verzie časom zmazala.

> **Čo by sa stalo pri mazaní?** Keby výsledok pre kľúč zmizol (`-D`), upsert-kafka zapíše správu
> s hodnotou `null` (*tombstone*). Čitateľ ju chápe ako zmazanie kľúča.

V Kafka UI otvorte **Topics → revenue_per_customer → Messages** a pozrite sa na kľúče.
