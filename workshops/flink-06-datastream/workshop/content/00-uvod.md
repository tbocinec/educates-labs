---
title: Úvod a štart prostredia
---

# 06 · DataStream API: od kódu k bežiacemu jobu

Doteraz ste písali SQL. Teraz si pozriete **to isté v kóde**: Java program s DataStream API.
Nebudete ho písať. Prečítate si ho, odošlete ho do clustra, uvidíte ho vo Flink UI aj v Kafke,
zmeníte v ňom jedno číslo a nasadíte ho znova.

| Krok | Čo urobíte |
|------|-----------|
| 1 | prečítate si kód jobu (zdroj, watermark, `keyBy`, stav, časovač, sinky) |
| 2 | skompilujete ho a odošlete do clustra jedným príkazom |
| 3 | pozriete si výstup v Kafke a job vo Flink UI |
| 4 | zmeníte veľkosť okna, zrušíte job a nasadíte ho znova |
| 5 | odošlete ten istý JAR cez REST API |

Workshop je krátky a **voliteľný**. Ide o to, aby ste videli, ako sa kód dostane do Flinku.

## Štart

```terminal:execute
command: lab wait
session: 1
```

> Ak terminál hlási `lab: command not found`, načítajte profil: `source ~/.bashrc`.
> Ak `lab wait` čaká dlhšie ako 5 minút, pozrite log: `cat /tmp/lab-up.log`.

Spustite generátor meraní zo senzorov. 20 správ za sekundu, 20 % z nich príde oneskorene
(až o 20 sekúnd). Neskoré dáta budú potrebné neskôr:

```terminal:execute
command: gen start sensors --rate 20 --late-pct 20 --max-late-ms 20000 --seed 1
session: 1
```

Generátor beží na pozadí a zapisuje do topicu `sensors`. Kafka UI aj Flink UI máte v záložkách vyššie.
