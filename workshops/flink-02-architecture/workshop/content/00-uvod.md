---
title: Úvod a štart prostredia
---

# 02 · Architektúra vo Flink UI

V prednáške sme hovorili o JobManageri, TaskManageroch, slotoch a o tom, ako sa z dotazu stane
graf taskov. Teraz to isté **uvidíte naživo** – vo Flink Web UI, tak ako ho vidí prevádzkar.

Na konci budete vedieť:

- čo je v ktorej časti UI a čo tam hľadať pri probléme,
- ako vyzerá **reťazenie** operátorov (chain) a **shuffle** v grafe jobu,
- prečo môže byť job `RUNNING`, a pritom nič nespracúva,
- čo sa stane, keď **spadne TaskManager**,
- ako sa delí **pamäť TaskManagera**.

## Váš cluster

V tomto labe máte **dva TaskManagery po dvoch slotoch** (súbor `lab.env`):

```
                 ┌─────────────────────────┐
  flink-sql ───► │       JobManager        │ ◄── Flink UI
                 │ plánuje, checkpointy,   │
                 │ REST API, Web UI        │
                 └──────┬───────────┬──────┘
                        │           │  heartbeat každých 10 s
             ┌──────────▼──┐   ┌────▼────────┐
             │ TaskManager │   │ TaskManager │
             │ slot │ slot │   │ slot │ slot │
             └─────────────┘   └─────────────┘
               taskmanager-1     taskmanager-2
```

## Štart

Prostredie sa zostavuje na pozadí. Počkajte, kým je pripravené (prvýkrát 1–3 minúty):

```terminal:execute
command: lab wait
session: 1
```

> Ak terminál hlási `lab: command not found`, načítajte profil: `source ~/.bashrc`.
> Ak `lab wait` čaká dlhšie ako 5 minút, pozrite log: `cat /tmp/lab-up.log`.

Pozrite sa, aké kontajnery bežia:

```terminal:execute
command: lab status
session: 1
```

Uvidíte `jobmanager` a **dva** riadky `taskmanager`. Každý TaskManager je samostatný proces
(tu kontajner, v Kubernetes pod). Rozmery clustra sú v súbore `lab.env`:

```editor:open-file
file: ~/lab.env
```
