---
title: Výstup v Kafke
---

# Výstup v Kafke

Job píše do dvoch topicov. Hlavný výstup – počty meraní v desaťsekundových košoch:

```terminal:execute
command: kafka console-consumer --topic sensor-buckets --from-beginning --max-messages 8
session: 1
```

Každý riadok je tvaru `sensor-02 bucket_end=… readings=…`. `bucket_end` je koniec koša v milisekundách
od roku 1970. Prvý výstup prichádza až po ~15 sekundách, lebo kôš sa vypíše, keď **watermark prejde jeho koniec**.

> Ak príkaz skončí bez riadkov, počkajte pár sekúnd a spustite ho znova.

A teraz **side output** – neskoré merania, teda tie, ktoré prišli po vypísaní svojho koša:

```terminal:execute
command: kafka console-consumer --topic sensor-late --from-beginning --max-messages 5
session: 1
```

Riadok vyzerá `sensor-05 late reading ts=… watermark=…`. Čas merania je **starší než watermark**,
preto ho kôš už nemohol prijať. SQL okno by takú udalosť potichu zahodilo. Tu ste ju zachytili
a môžete s ňou urobiť niečo vlastné, napríklad ju zapísať do samostatného topicu.

> **Pozn.:** sink je `AT_LEAST_ONCE`, aby bol príklad jednoduchý. Exactly-once cez transakcie
> je v časti o konektoroch.
