---
title: Prehliadka Flink UI
---

# Prehliadka Flink UI

Otvorte Flink UI:

```dashboard:open-dashboard
name: Flink UI
```

Vľavo je menu. Prejdeme ho zhora nadol. Zatiaľ nebeží žiadny job – ideme len „po budove“.

## Overview – domovská stránka

Flink 2.3 má prepracovanú domovskú stránku. Hore sú dve dlaždice:

| Dlaždica | Čo ukazuje | Čo by ste mali vidieť teraz |
|----------|------------|-----------------------------|
| **Available Task Slots** | voľné sloty; pod ním *Total Task Slots* a počet *Task Managers* | `4` voľné, spolu `4`, Task Managers `2` |
| **Running Applications** | bežiace aplikácie; pod ním *Finished / Canceled / Failed* | `0` |

Pod nimi sú zoznamy **Running Application List** a **Completed Application List**.

> **Aplikácia a job.** Flink 2.3 zaviedol nový pojem *application*. Aplikácia je to, čo
> odošlete (napríklad jeden SQL `INSERT`), a obsahuje jeden alebo viac jobov. Job zo SQL Clientu
> uvidíte ako `SingleJobApplication(<názov jobu>)`. V starších verziách UI bol na tejto stránke
> rovno zoznam jobov.

**Prvá vec pri probléme:** sú tu všetky TaskManagery? Je voľný aspoň jeden slot?

## Applications a Jobs

- **Applications → Running / Completed Applications** – zoznam aplikácií.
- **Jobs → Running Jobs / Completed Jobs** – zoznam jobov. Odtiaľto sa dostanete do detailu jobu.
  Ten budeme potrebovať najviac.

## Task Managers

Kliknite na **Task Managers**. Pre každý TaskManager vidíte:

| Stĺpec | Význam |
|--------|--------|
| **Path, ID** | adresa procesu (`pekko.tcp://…`) – podľa IP ho nájdete v logoch |
| **Last Heartbeat** | kedy sa naposledy ozval JobManagerovi |
| **All Slots / Free Slots** | koľko slotov má a koľko je voľných |
| **CPU Cores, Physical MEM** | čo vidí JVM: pamäť je tu limit kontajnera (1,37 GB), jadrá sú všetky jadrá stroja, lebo kontajner nemá CPU limit |
| **JVM Heap Size, Flink Managed MEM** | dve najdôležitejšie časti pamäte – o nich na konci labu |

Kliknite na prvý TaskManager. Hore sú záložky:

- **Metrics** – využitie pamäte (heap, managed, network, metaspace) a JVM,
- **Logs**, **Stdout**, **Log List** – log TaskManagera,
- **Thread Dump** – čo práve robia všetky vlákna (pri „zaseknutom“ jobe),
- **Profiler** – profilovanie CPU; experimentálna funkcia, predvolene vypnutá (`rest.profiling.enabled: false`).

## Job Manager

Kliknite na **Job Manager → Configuration**. Toto je **efektívna konfigurácia** clustra.
Do vyhľadávania napíšte `checkpointing` – nájdete `execution.checkpointing.interval = 10s`
a adresár `execution.checkpointing.dir`. Potom vyhľadajte `numberOfTaskSlots`.

> **Tip z praxe:** keď sa niekto pýta „aké máme nastavenie?“, nepozerajte do gitu.
> Pozrite sem – to je to, čo cluster naozaj načítal.

Záložka **Logs** ukazuje log JobManagera. Tu hľadáte, prečo job nenaštartoval alebo prečo
sa reštartuje.

## Submit New Job

Tu sa dá nahrať JAR a spustiť ho. Predvolene je to zapnuté (`web.submit.enable: true`), v produkcii sa to často vypína.
Joby sa nasadzujú cez CI/CD alebo Kubernetes operátor, nie ručne cez UI.
