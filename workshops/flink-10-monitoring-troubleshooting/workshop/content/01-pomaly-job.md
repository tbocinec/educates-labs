---
title: Pomalý job
---

# Pomalý job

Spustite „produkčný“ job:

```terminal:execute
command: flink-sql -f /opt/sql/01-slow-consumer.sql
session: 1
```

Pozrite sa, čo robí:

```editor:open-file
file: ~/sql/01-slow-consumer.sql
```

Počet objednávok na zákazníka a k tomu nejaký výpočet. Zatiaľ nič podozrivé.

**Počkajte asi minútu.** JVM sa musí zahriať (JIT), prvé metriky sú zavádzajúce.

## Úloha 1: kde je úzke miesto?

Vo Flink UI otvorte **Jobs → Running Jobs → lab10-slow-consumer**. V grafe sú dva boxy. Každý
ukazuje *Backpressured (max)* a *Busy (max)*. Kliknite na box a otvorte záložku **BackPressure**.

> **Otázka:** ktorý box je úzke miesto? Ten s vysokým *backpressured*, alebo ten s vysokým *busy*?

```section:begin
title: Riešenie
```

| Box | Backpressured | Busy | Význam |
|-----|---------------|------|--------|
| `Source: KafkaSource … -> Calc` | **~100 %** (čierny / HIGH) | ~0 % | **čaká**, kým ďalší operátor prevezme dáta |
| `GroupAggregate -> Calc -> heavy_out` | 0 % | **~100 %** (červený) | **pracuje** na plný výkon |

**Úzke miesto je druhý box.** Backpressure sa šíri **proti prúdu**. Zdroj nie je pomalý, len ho
brzdí operátor za ním. Pravidlo: hľadajte **prvý operátor po prúde**, ktorý je *busy* a sám
*nie je* backpressured.

Úzke miesto je `Calc` za agregáciou. `REGEXP_REPLACE` nad 1100-znakovým reťazcom je pre každý
záznam drahý.

```section:end
```

## Úloha 2: dobieha job dáta?

> **Otázka:** stíha job vstup? Ako to zistíte bez Flink UI?

```terminal:execute
command: kafka consumer-groups --describe --group flink-base-orders
session: 1
```

Spustite príkaz ešte raz o 30 sekúnd.

```section:begin
title: Riešenie
```

Stĺpec `LAG` **rastie**. Job nestíha: v našom teste spracoval asi 260 záznamov za sekundu
pri vstupe 500. Flink commituje offsety do Kafky pri každom dokončenom checkpointe, preto lag
rastie skokmi.

Pozrite sa aj na **Checkpoints**. Checkpoint trvá desiatky sekúnd namiesto milisekúnd.
Checkpoint barrier musí prejsť cez plné buffre, takže backpressure spomaľuje aj checkpointy.
Pri ešte silnejšom backpressure by checkpointy začali vypršať (`execution.checkpointing.timeout`,
predvolene 10 min). Pomôcť môžu *unaligned checkpoints*.

> Metrika zdroja `pendingRecords` by mala ukazovať to isté. Pri silnom backpressure sa však
> neobnovuje pravidelne – v našom teste ukazovala ~3 000, kým skutočný lag bol ~60 000.
> Lag consumer group (alebo exportér lagu pre Prometheus) je spoľahlivejší.

```section:end
```
