---
title: Zhrnutie
---

# Zhrnutie

Prostredie funguje a poznáte jeho súčasti:

- ✅ **Kafka** s topicmi `orders`, `sensors`, `clicks` a **Kafka UI** na prehliadanie,
- ✅ **Flink 2.0** session cluster – 1 TaskManager, 4 sloty, checkpointy po 10 s,
- ✅ **SQL Client** s predpripravenými tabuľkami,
- ✅ **Generátory**, ktoré vedia vyrobiť aj neskoré dáta a nečinné partície,
- ✅ viete, koľko pamäte prostredie potrebuje.

## Príkazy, ktoré sa budú opakovať

```
lab status | stats | reset           stav, pamäť, nový začiatok
gen start orders --rate 10            generátor (orders | sensors | clicks | all)
gen stop all                          zastaviť generátory
kafka topics --list                   Kafka CLI
kafka console-consumer --topic …      čítanie správ
flink-sql                             SQL Client s tabuľkami
flink list | cancel <id>              správa jobov
```

## Čo bude ďalej

Na tomto prostredí stavajú ďalšie laby:

| Lab | Na čo sa pozrieme |
|-----|-------------------|
| Architektúra clustra | sloty, paralelizmus, zlyhanie TaskManagera |
| Kafka → Flink SQL → Kafka | changelog, `upsert-kafka`, joiny, TTL, EXPLAIN |
| Čas a okná | event time, watermarky, neskoré dáta, nečinné partície |
| Stav a checkpointy | savepointy, obnova po páde, exactly-once |
| Troubleshooting | najčastejšie chyby v prevádzke |

> Prostredie môžete nechať bežať, alebo ho vyčistiť príkazom `lab reset`.
