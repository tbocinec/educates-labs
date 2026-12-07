---
title: Úvod a štart prostredia
---

# 05 · Čas, watermarky a okná

V tomto labe uvidíte na vlastných číslach:

1. ako **tumbling okno** zbiera udalosti a **kedy** pošle výsledok,
2. čo sa stane s **neskorými** udalosťami,
3. čo stojí **väčšie oneskorenie watermarku** – presnosť vs. latencia,
4. prečo jedna **prázdna partícia** zastaví celý job,
5. (bonus) okná **HOP, CUMULATE a SESSION**.

## Dáta s oneskorením

Generátor objednávok pustíme tak, aby **20 %** objednávok prišlo s **časom udalosti až o 20 sekúnd
starším**. Tak to vyzerá v praxi: mobil bez signálu, retry, pomalá integrácia.

```
čas udalosti (ts)  ──●──●──●───────●──●──●──●──►
                                ▲
                          táto prišla teraz, ale ts má spred 15 s
```

## Štart

```terminal:execute
command: lab wait
session: 1
```

> Ak terminál hlási `lab: command not found`, načítajte profil: `source ~/.bashrc`.
> Ak `lab wait` čaká dlhšie ako 5 minút, pozrite log: `cat /tmp/lab-up.log`.

```terminal:execute
command: gen start orders --rate 5 --late-pct 20 --max-late-ms 20000 --seed 1
session: 1
```

V dolnom termináli spustite SQL Client:

```terminal:execute
command: flink-sql
session: 2
```

> **Pripomienka:** tabuľka `orders` má `WATERMARK FOR ts AS ts - INTERVAL '5' SECOND`.
> Watermark hovorí: *„udalosti staršie ako (najväčší videný `ts` − 5 s) už nečakám“.*
