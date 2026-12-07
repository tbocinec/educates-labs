---
title: Keď chýbajú sloty
---

# Keď chýbajú sloty

Job `clicks-per-user` stále beží a drží **2 sloty**. Voľné sú ešte 2.

> **Najprv si tipnite:** spustíme ten istý job s **paralelizmom 4**. Čo sa stane?

```terminal:execute
command: SET 'parallelism.default' = '4';
session: 2
```

```terminal:execute
command: SET 'pipeline.name' = 'clicks-p4';
session: 2
```

```terminal:execute
command: INSERT INTO per_user SELECT user_id, COUNT(*) AS clicks FROM clicks_gen WHERE page <> 'aaaa' GROUP BY user_id;
session: 2
```

SQL Client hlási úspech a vypíše `Job ID`. Žiadna chyba.

V UI otvorte **Jobs → Running Jobs**. Job `clicks-p4` je **RUNNING**. Otvorte ho:

- tasky sú v stave **SCHEDULED** (sivé), nie RUNNING,
- *Records Received* a *Records Sent* zostávajú na `0`.

Pozrite sa aj na **Overview**: *Available Task Slots* je **0**, hoci prvý job drží len 2 sloty.
Nový job si 2 voľné sloty **už zabral** a čaká na ďalšie dva. Potrebuje 4 sloty naraz a kým ich
nemá, nespustí nič. Ani jeden ďalší job by sa teraz nedostal k slotu.

> **Čo sa stane potom?** Po chvíli (v našom teste asi po 2 minútach) job zlyhá s chybou
> `NoResourceAvailableException: Could not acquire the minimum required resources.` Reštartovacia
> stratégia ho potom skúša znova a znova. Kým ho nezrušíte, zostáva v slučke a drží voľné sloty.
> Ak sa chcete pozrieť, nechajte ho bežať a otvorte záložku **Exceptions**.
>
> **V praxi:** „job beží, ale nič nerobí“ je typický príznak. Najprv sa pozrite na
> **Available Task Slots** na Overview a na stav taskov v detaile jobu.

Ako by sa to riešilo:

| Riešenie | Kedy |
|----------|------|
| znížiť paralelizmus jobu | job nepotrebuje toľko |
| pridať TaskManager | session cluster, ručne alebo cez operátor |
| application mode / Kubernetes operátor | každý job má vlastný cluster s presne toľkými slotmi |
| reactive mode / autoscaler | paralelizmus sa prispôsobí dostupným zdrojom |

Zrušte čakajúci job. V zozname nájdite jeho ID:

```terminal:execute
command: flink list
session: 1
```

```terminal:execute
command: flink cancel $(flink list 2>/dev/null | grep 'clicks-p4' | awk '{print $4}')
session: 1
```

Vráťte paralelizmus na 2:

```terminal:execute
command: SET 'parallelism.default' = '2';
session: 2
```
