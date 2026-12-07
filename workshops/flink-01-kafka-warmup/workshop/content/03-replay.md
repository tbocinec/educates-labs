---
title: Reset offsetov a replay
---

# Reset offsetov a replay

Kafka je **log**: správa po prečítaní nezmizne. Keď skupine posunieme offset dozadu,
prečíta dáta znova. Tomu sa hovorí **replay**. Používa sa po oprave chyby v aplikácii
alebo pri spustení novej verzie, ktorá má prepočítať históriu.

## Najprv nasucho

Skupina `dashboard` teraz nemá žiadneho konzumenta, takže jej offsety sa dajú meniť.
Pozrime sa, čo by sa stalo (`--dry-run` nič nemení):

```terminal:execute
command: kafka consumer-groups --group dashboard --reset-offsets --to-earliest --topic users --dry-run
session: 1
```

## Naostro

```terminal:execute
command: kafka consumer-groups --group dashboard --reset-offsets --to-earliest --topic users --execute
session: 1
```

> Ak dostanete chybu `Assignments can only be reset if the group 'dashboard' is inactive`,
> niektorý konzument ešte beží. Zastavte ho (Ctrl+C v jeho termináli) a skúste znova.

Spustite konzumenta znova a sledujte offsety – začínajú od `0`:

```terminal:execute
command: kafka console-consumer --topic users --group dashboard --max-messages 5 --formatter-property print.partition=true --formatter-property print.offset=true
session: 1
```

## Ďalšie možnosti resetu

| Voľba | Kam posunie offset |
|-------|--------------------|
| `--to-earliest` | na začiatok (najstaršia správa, ktorú retencia ešte drží) |
| `--to-latest` | na koniec – staré správy sa preskočia |
| `--to-datetime 2026-12-08T09:00:00.000` | na prvú správu od daného času |
| `--shift-by -100` | o 100 správ dozadu v každej partícii |

> **A vo Flinku?** Flink si offsety ukladá **vo vlastnom checkpointe**, nie len v consumer group.
> Pri obnove z checkpointu alebo savepointu začne tam, kde skončil, bez ohľadu na consumer group.
> Odkiaľ začne nový job, určuje voľba `scan.startup.mode`. To uvidíme pri Flink SQL.

## Upratanie

```terminal:execute
command: gen stop users
session: 1
```
