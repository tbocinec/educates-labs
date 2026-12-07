---
title: Pád TaskManagera
---

# Pád TaskManagera

Job `clicks-per-user` beží a každých 10 sekúnd robí **checkpoint**. Teraz natvrdo zabijeme
TaskManager, na ktorom beží – ako keby vypadol server.

## Kde job beží?

V UI otvorte job **clicks-per-user**, kliknite na ľubovoľný box a otvorte záložku **TaskManagers**.
V stĺpci *Endpoint* je `flink-base-taskmanager-1…` alebo `flink-base-taskmanager-2…`.

Skontrolujte aj záložku **Checkpoints**: v *Overview* má rásť počet *Completed*.

> **Najprv si tipnite:**
> 1. Za ako dlho si JobManager všimne, že TaskManager chýba?
> 2. Začne počítanie klikov znova od nuly?

## Zabite ho

Kliknite na **ten, ktorý ste našli**:

```terminal:execute
command: docker kill flink-base-taskmanager-1
session: 1
```

```terminal:execute
command: docker kill flink-base-taskmanager-2
session: 1
```

Hneď sa pozrite na **Overview** a obnovujte stránku. Chvíľu sa nič nedeje: TaskManagers sú
stále `2` a job je `RUNNING`.

Po **približne 30–50 sekundách** (v našom teste ~45 s) zostane jeden TaskManager. Job krátko prejde
stavom `RESTARTING` a znova je `RUNNING`, tentoraz na zostávajúcom TaskManageri.

> **Prečo to trvá?** Proces zmizol bez rozlúčenia. JobManager sa to dozvie z **heartbeatu**:
> pýta sa každých `heartbeat.interval` (10 s). TaskManager sa vyhlási za nedostupný, keď neodpovie
> do `heartbeat.timeout` (50 s) alebo keď zlyhajú dve volania za sebou (`heartbeat.rpc-failure-threshold`).
> V Kubernetes môže výpadok zistiť skôr aj operátor alebo samotný Kubernetes.

## Čo sa stalo so stavom?

V detaile jobu otvorte:

- **Exceptions** – `TaskManager with id … is no longer reachable`. Toto je **koreň príčiny**,
  nie chyba v kóde.
- **Checkpoints → Overview** – v časti *Latest Restore* vidíte ID checkpointu, z ktorého sa job
  obnovil (`chk-N`), a cestu `file:/checkpoints/…`.

Pozrite sa na výstup:

```terminal:execute
command: TAIL=6 lab logs taskmanager
session: 1
```

Počty **nezačali od 1**. Pokračujú od stavu z posledného checkpointu. Udalosti medzi posledným
checkpointom a pádom sa spracovali **znova** (zdroj sa vrátil na pozíciu z checkpointu).
Preto `print` sink vypíše niektoré zmeny dvakrát. Pri transakčnom sinku by ich čitateľ nevidel.
To je téma časti o stave a exactly-once.

## Vráťte TaskManager späť

```terminal:execute
command: lab up
session: 1
```

`lab up` porovná skutočný stav s `docker-compose.yml` a spustí chýbajúci kontajner.
O chvíľu sú na **Overview** znova **2** TaskManagery a **4** sloty. Job sa sám **nepresunie**.
Beží ďalej tam, kde je – Flink job neprerozdeľuje, kým nemusí.

> **V praxi:** v Kubernetes vytvorí chýbajúci pod operátor alebo Deployment sám. Ručne to robiť netreba.
