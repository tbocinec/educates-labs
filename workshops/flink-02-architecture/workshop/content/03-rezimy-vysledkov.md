---
title: Režimy výsledkov v SQL Cliente
---

# Režimy výsledkov v SQL Cliente

`SELECT` v SQL Cliente nemá kam zapisovať. Výsledok sa preto posiela späť do klienta.
Ako ho klient zobrazí, určuje voľba `sql-client.execution.result-mode`. Na jednom malom
dotaze si pozrieme všetky tri režimy.

Dotaz počíta kliky na používateľa z piatich pevných riadkov (`VALUES`):

```
SELECT user_id, COUNT(*) AS clicks
FROM (VALUES (1), (2), (1), (3), (1)) AS t(user_id)
GROUP BY user_id;
```

## 1. `table` – priebežne aktualizovaná tabuľka

Toto je **predvolený** režim Flinku (naše prostredie ho pri štarte prepína na `tableau`).

```terminal:execute
command: SET 'sql-client.execution.result-mode' = 'table';
session: 2
```

```terminal:execute
command: SELECT user_id, COUNT(*) AS clicks FROM (VALUES (1), (2), (1), (3), (1)) AS t(user_id) GROUP BY user_id;
session: 2
```

Otvorí sa celoobrazovkové okno. Vidíte len **aktuálny stav**: používateľ 1 má `3`. Starší medzivýsledok
(1, potom 2) sa prepísal. Ukončite ho klávesom **`Q`** v dolnom termináli.

## 2. `changelog` – každá zmena zvlášť

```terminal:execute
command: SET 'sql-client.execution.result-mode' = 'changelog';
session: 2
```

```terminal:execute
command: SELECT user_id, COUNT(*) AS clicks FROM (VALUES (1), (2), (1), (3), (1)) AS t(user_id) GROUP BY user_id;
session: 2
```

Teraz vidíte celú históriu v stĺpci `op`:

| op | Význam |
|----|--------|
| `+I` | insert – nový riadok |
| `-U` | update before – „tento starý výsledok už neplatí“ |
| `+U` | update after – „toto je nový výsledok“ |
| `-D` | delete – riadok zmizol (tu nevznikne) |

Používateľ 1 prešiel `+I 1` → `-U 1, +U 2` → `-U 2, +U 3`. Presne toto posiela Flink ďalej
do sinku. Ukončite klávesom **`Q`**.

## 3. `tableau` – výpis do terminálu

```terminal:execute
command: SET 'sql-client.execution.result-mode' = 'tableau';
session: 2
```

```terminal:execute
command: SELECT user_id, COUNT(*) AS clicks FROM (VALUES (1), (2), (1), (3), (1)) AS t(user_id) GROUP BY user_id;
session: 2
```

Rovnaké zmeny ako `changelog`, ale vypísané rovno do terminálu. Dajú sa kopírovať a zostanú
na obrazovke. Preto ho používame celý deň.

## Bonus: rovnaký dotaz v dávkovom režime

```terminal:execute
command: SET 'execution.runtime-mode' = 'batch';
session: 2
```

```terminal:execute
command: SELECT user_id, COUNT(*) AS clicks FROM (VALUES (1), (2), (1), (3), (1)) AS t(user_id) GROUP BY user_id;
session: 2
```

Žiadny stĺpec `op` a len **konečný výsledok**. Dávka vie, že vstup skončil, a nemusí
nič opravovať. Prepnite späť na streaming:

```terminal:execute
command: SET 'execution.runtime-mode' = 'streaming';
session: 2
```

> **Čo si odniesť:** streaming výsledok je *postupnosť zmien*. To, či ju vidíte ako tabuľku
> alebo ako zoznam zmien, je len spôsob zobrazenia. Pre sink to však rozhoduje: niektoré sinky
> vedia len `+I` (append), iné aj `-U/+U` (upsert). K tomu sa vrátime vo Flink SQL labe.
