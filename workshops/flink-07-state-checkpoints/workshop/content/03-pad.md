---
title: Pád TaskManagera
---

# Pád TaskManagera

Máme **jeden** TaskManager. Zabijeme ho.

> **Najprv si tipnite:** keď TaskManager vrátime, začnú počty znova od 1?

```terminal:execute
command: docker kill flink-base-taskmanager-1
session: 1
```

Vo Flink UI sledujte job (obnovujte stránku):

1. Asi **30–50 s** sa nič nedeje – JobManager čaká na heartbeat (v našom teste ~36 s).
2. Potom sa job reštartuje. Tasky zostanú v stave **CREATED** – nie je kam ich nasadiť,
   na **Overview** je **0** slotov.
3. Job čaká. Kafka medzitým prijíma ďalšie objednávky.

Vráťte TaskManager:

```terminal:execute
command: lab up
session: 1
```

Do pár sekúnd sú tasky **RUNNING**. Pozrite sa na výsledok:

```terminal:execute
command: SELECT * FROM orders_per_customer;
session: 2
```

Počty **pokračujú** od stavu pred pádom. Započítali sa aj objednávky, ktoré prišli, kým TaskManager
nebežal. Job sa vrátil na offsety z checkpointu a dobehol ich.

```terminal:interrupt
session: 2
```

V detaile jobu skontrolujte:

- **Exceptions** – `TaskManager with id … is no longer reachable`,
- **Checkpoints → Overview → Latest Restore** – ktorý `chk-N` sa použil.

> **Exactly-once vo vnútri Flinku:** stav a offsety sú v checkpointe spolu. Udalosti po poslednom
> checkpointe sa spracujú znova, ale stav sa vrátil do bodu pred nimi. Výsledok je ako bez pádu.
> Do Kafky však upsert sink mohol niektoré medzivýsledky zapísať dvakrát. Pri upserte to nevadí,
> lebo platí posledná hodnota. End-to-end exactly-once rieši časť o konektoroch.
