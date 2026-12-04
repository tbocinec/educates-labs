---
title: Kafka a generátory dát
---

# Kafka a generátory dát

Kafka je zatiaľ prázdna. Dáta do nej budú tiecť z **generátorov** – malých programov,
ktoré simulujú tri typické zdroje udalostí:

| Topic | Udalosť | Príklad |
|-------|---------|---------|
| `orders` | objednávka v e-shope | `{"order_id":…,"customer_id":3,"product":"laptop","amount":176.50,"ts":"…"}` |
| `sensors` | meranie senzora | `{"sensor_id":"sensor-02","location":"kitchen","temperature":22.3,"humidity":48.7,"ts":"…"}` |
| `clicks` | klik používateľa na webe | `{"user_id":"user-9","page":"/checkout","action":"view","ts":"…"}` |

Každá správa nesie **čas udalosti** v poli `ts` – ten bude dôležitý pri časových oknách.

## Topicy

```terminal:execute
command: kafka topics --list
session: 1
```

```terminal:execute
command: kafka topics --describe --topic orders
session: 1
```

Topic má **3 partície**, replikačný faktor 1 (jeden broker).

## Spustite generátor

```terminal:execute
command: gen start orders --rate 5
session: 1
```

Spustí sa kontajner `gen-orders`, ktorý posiela **5 objednávok za sekundu**. Prvé spustenie
môže chvíľu trvať (build generátora).

```terminal:execute
command: gen status
session: 1
```

Prečítajte si pár správ priamo z Kafky:

```terminal:execute
command: kafka console-consumer --topic orders --from-beginning --max-messages 5
session: 1
```

## Pozrite si dáta v Kafka UI

```dashboard:open-dashboard
name: Kafka UI
```

Choďte do **Topics → orders → Messages**. Všimnite si:

- ktorá správa je v ktorej **partícii** a aký má **offset**,
- **kľúč** správy je `customer_id` – správy toho istého zákazníka vždy končia v tej istej partícii,
- v **Overview** rastie počet správ.

## Spustite ostatné generátory

```terminal:execute
command: gen start sensors --rate 5 && gen start clicks --rate 5
session: 1
```

```terminal:execute
command: gen status
session: 1
```

Tri generátory = **15 udalostí za sekundu** spolu. Pre Flink je to smiešne málo – ale na
učenie ideálne, lebo stále vidíte, čo sa deje.

## Otázky na zamyslenie

1. Prečo má správa v `orders` kľúč `customer_id`? Čo sa tým zaručí?
2. Čo by sa stalo s poradím správ jedného zákazníka, keby kľúč nemala?
