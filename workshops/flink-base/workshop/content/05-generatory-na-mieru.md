---
title: Generátory na mieru
---

# Generátory na mieru

Generátor nie je len „pustiť a zabudnúť“. Dá sa nastaviť tak, aby vyrobil **situácie, ktoré
potrebujeme na ďalších labách**. Všetky voľby:

| Voľba | Význam |
|-------|--------|
| `--rate N` | udalostí za sekundu (predvolene 5) |
| `--keys N` | počet zákazníkov / senzorov / používateľov |
| `--late-pct P` | **P %** udalostí dostane *starší* čas `ts` – neskoré a neusporiadané dáta |
| `--max-late-ms M` | ako starý môže byť takýto čas (predvolene 20 000 ms) |
| `--max-events N` | po N udalostiach sa generátor sám zastaví |

Generátory je potrebné pri zmene nastavení spustiť znova (`gen start` ten starý nahradí).

## Neskoré dáta

```terminal:execute
command: gen start orders --rate 5 --late-pct 30 --max-late-ms 30000
session: 1
```

Pozrite sa na čas `ts` v posledných správach:

```terminal:execute
command: kafka console-consumer --topic orders --partition 0 --offset latest --max-messages 6 --timeout-ms 15000
session: 1
```

Hodnoty `ts` už nerastú rovnomerne – každá tretia správa je „z minulosti“. Presne takto
vyzerá realita: mobil sa pripojí po tuneli, sieť zdrží správu… V časti o watermarkoch uvidíme,
ako s tým Flink pracuje.

## Nečinná partícia

Jeden jediný kľúč = všetky správy skončia v **jednej** partícii. Ostatné dve sa prestanú plniť:

```terminal:execute
command: gen start clicks --rate 5 --keys 1
session: 1
```

Zmerajte počty správ v partíciách, počkajte pár sekúnd a zmerajte znova:

```terminal:execute
command: kafka get-offsets --topic clicks && sleep 10 && kafka get-offsets --topic clicks
session: 1
```

Formát je `topic:partícia:počet`. Medzi meraniami rastie **len jedna** partícia. Zvyšné dve
stoja – a práve to je jeden z najčastejších dôvodov, prečo okná „nikdy nevyprodukujú
výsledok“: Flink čaká na watermark aj z partícií, v ktorých sa nič nedeje.
Cluster má preto zapnuté `table.exec.source.idle-timeout: 10 s`, aby okná v týchto labách
fungovali; v časti o čase ho vypneme a uvidíte rozdiel.

> Topic `clicks` už obsahuje staršie správy z predchádzajúcich krokov. Ak chcete začať
> odznova, `lab reset` zmaže všetko vrátane dát v Kafke.

## Vráťte generátory do normálu

```terminal:execute
command: gen start orders --rate 5 && gen start clicks --rate 5
session: 1
```

## Rýchlosť

Skúste si, ako sa správa cluster pri väčšom prúde:

```terminal:execute
command: gen start orders --rate 500
session: 1
```

Pozrite sa na `lab stats` – Kafka aj generátor pracujú viac. Potom sa vráťte k bežnej rýchlosti:

```terminal:execute
command: gen start orders --rate 5
session: 1
```
