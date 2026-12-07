---
title: Pamäť TaskManagera
---

# Pamäť TaskManagera

Najčastejšia prevádzková otázka: *„Dali sme kontajneru 1,2 GB. Prečo má heap len 240 MB?“*

V UI otvorte **Task Managers**, kliknite na TaskManager a otvorte záložku **Metrics**. Pod ňou je
graf **Flink Memory Model** a tabuľka využitia jednotlivých častí.

Rovnaké čísla vypíše TaskManager pri štarte do logu:

```terminal:execute
command: docker logs flink-base-taskmanager-1 2>&1 | grep -A 15 'Final TaskExecutor Memory configuration'
session: 1
```

## Ako sa 1200 MB rozdelí

Náš TaskManager má `taskmanager.memory.process.size: 1200m`:

```
Total Process Memory       1200 MB   ← celý proces (toto musí sedieť s limitom kontajnera)
├─ JVM Metaspace            256 MB   ← triedy (predvolene 256 MB)
├─ JVM Overhead             192 MB   ← vlákna, natívne veci (10 %, min. 192 MB)
└─ Total Flink Memory       752 MB
   ├─ Framework Heap        128 MB   ← Flink sám
   ├─ Task Heap             120 MB   ← VAŠE operátory a objekty
   ├─ Managed Memory        301 MB   ← 40 %: RocksDB, dávkové triedenie a joiny
   ├─ Framework Off-Heap    128 MB
   ├─ Task Off-Heap           0 MB
   └─ Network                75 MB   ← 10 %: buffre pre shuffle medzi TaskManagermi
```

Čo z toho plynie:

- **Heap je malý.** Pevné časti (metaspace, overhead, framework) sa odpočítajú najprv.
  Pri malých kontajneroch zostane na úlohy málo.
- **Managed memory** používa RocksDB (stav) a dávkové operátory. Pri stave v heape
  (`hashmap` backend) zostáva nevyužitá. Vtedy je rozumné znížiť `taskmanager.memory.managed.fraction`.
- **Network** buffre rastú s počtom shufflov a s paralelizmom. Chyba `Insufficient number of network
  buffers` znamená, že treba zvýšiť `taskmanager.memory.network.fraction` alebo `.min`.
- **Limit kontajnera** (`mem_limit`, v Kubernetes `resources.limits.memory`) musí byť aspoň
  `process.size`. Inak kontajner zabije OOM killer (`OOMKilled`, exit code 137) a v logu Flinku
  nebude žiadna chyba.

> **Tip:** nenastavujte jednotlivé časti ručne. Nastavte `taskmanager.memory.process.size`
> (alebo v operátore `taskManager.resource.memory`) a meňte len to, čo vám ukážu metriky.

## Upratanie

Zrušte job a zatvorte SQL Client:

```terminal:execute
command: flink cancel $(flink list 2>/dev/null | grep 'clicks-per-user' | awk '{print $4}')
session: 1
```

```terminal:execute
command: QUIT;
session: 2
```
