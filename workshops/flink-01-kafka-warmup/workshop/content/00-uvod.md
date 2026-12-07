---
title: Úvod a štart prostredia
---

# 01 · Kafka warm-up

Celý deň budeme čítať dáta z **Apache Kafka**. Flink z nej číta a do nej zapisuje.
Preto si najprv zopakujeme štyri veci, na ktorých Flink stojí:

1. **topic a partície** – kde dáta ležia,
2. **kľúč** – ktorá správa ide do ktorej partície,
3. **consumer group a lag** – kto číta a ako veľmi zaostáva,
4. **offset a replay** – log sa dá prečítať znova.

## Čo máte k dispozícii

| Služba | Na čo slúži | Ako sa k nej dostanete |
|--------|-------------|------------------------|
| **Kafka 4.2** (KRaft, 1 broker) | log správ | príkaz `kafka …` v termináli |
| **Kafka UI** | prehliadanie topicov a skupín | záložka *Kafka UI* |
| **Generátor `users`** | vymyslení používatelia (meno, e-mail, krajina) | príkaz `gen …` |
| Flink | dnes ešte nepotrebujeme, beží na pozadí | záložka *Flink UI* |

Príkaz `kafka <nástroj>` je len skratka. Spustí `kafka-<nástroj>.sh` v kontajneri brokera
a sám doplní `--bootstrap-server kafka:9092`.

## Štart

Prostredie sa zostavuje na pozadí. Počkajte, kým je pripravené (prvýkrát to trvá 1–3 minúty):

```terminal:execute
command: lab wait
session: 1
```

> Ak terminál hlási `lab: command not found`, načítajte profil: `source ~/.bashrc`.
> Ak `lab wait` čaká dlhšie ako 5 minút, pozrite log: `cat /tmp/lab-up.log`.

Keď uvidíte `ready`, otvorte Kafka UI:

```dashboard:open-dashboard
name: Kafka UI
```

V časti **Topics** sú pripravené topicy `orders`, `sensors`, `clicks`, `users` a `customers`.
Zatiaľ sú prázdne.
