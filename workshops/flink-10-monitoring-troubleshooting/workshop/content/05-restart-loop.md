---
title: Reštartovacia slučka
---

# Reštartovacia slučka (bonus)

Nový dodávateľ dát začal posielať sumy v „európskom“ formáte. Zapneme generátor, ktorý v 2 %
objednávok pošle `"amount":"215,03"` – text s čiarkou namiesto čísla:

```terminal:execute
command: gen start orders --rate 50 --keys 5 --bad-pct 2
session: 1
```

Počkajte 30 sekúnd a pozrite sa na job **lab10-fixed** vo Flink UI. Obnovujte stránku.

## Úloha 4: čo sa deje a prečo?

> **Otázky:** v akom stave je job? Koľkokrát sa reštartoval? Čo je **koreň** chyby?
> Pomôže reštart jobu?

```terminal:execute
command: rest "/jobs/$(jobid lab10-fixed)/metrics?get=numRestarts"
session: 1
```

```section:begin
title: Riešenie
```

Job sa strieda medzi `RESTARTING` a `RUNNING`. `numRestarts` rastie (v našom teste 8 za ~45 s).
Rozostupy sa predlžujú. Predvolená stratégia pri zapnutých checkpointoch je **exponential-delay**:
začína na 1 s, násobí sa 1,5-krát a končí na 1 min.

V záložke **Exceptions** je vrchná chyba všeobecná. Dôležité sú riadky **`Caused by`** úplne dole:

```
java.io.IOException: Failed to deserialize consumer record due to
Caused by: java.io.IOException: Failed to deserialize JSON '{…,"amount":"215,03",…}'.
Caused by: org.apache.flink.formats.json.JsonParseException: Fail to deserialize at field: amount.
```

Po každom reštarte sa job vráti na offset z checkpointu, narazí na **ten istý** vadný záznam
a znova spadne. **Reštart nepomôže nikdy.** Toto je *poison pill*.

```section:end
```

## Oprava

Možnosti: opraviť zdroj dát, čítať pole ako `STRING` a previesť ho v SQL, alebo vadné riadky
tolerovať. Tu zvolíme poslednú možnosť:

```terminal:execute
command: flink cancel $(jobid lab10-fixed)
session: 1
```

```terminal:execute
command: flink-sql
session: 2
```

```terminal:execute
command: CREATE TABLE orders_tolerant WITH ('json.ignore-parse-errors' = 'true', 'properties.group.id' = 'lab10-tolerant') LIKE orders;
session: 2
```

```terminal:execute
command: SELECT order_id, customer_id, amount FROM orders_tolerant WHERE amount IS NULL;
session: 2
```

Dotaz beží a nepadá. Vadné sumy sú `NULL`. Pole, ktoré sa nedalo prečítať, Flink nastaví na `NULL`
a riadok pošle ďalej.

```terminal:interrupt
session: 2
```

> **Pozor:** `ignore-parse-errors` chybu **skryje**. Objednávka s `amount = NULL` sa v `SUM` nezapočíta
> a nikto si to nevšimne. V praxi vadné riadky počítajte a posielajte bokom (dead-letter topic),
> aby sa dali opraviť a dohrať.

```terminal:execute
command: QUIT;
session: 2
```
