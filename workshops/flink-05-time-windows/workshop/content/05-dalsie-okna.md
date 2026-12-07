---
title: HOP, CUMULATE, SESSION (bonus)
---

# HOP, CUMULATE, SESSION (bonus)

Vráťte objednávky a pustite aj kliky:

```terminal:execute
command: gen stop sensors; gen start orders --rate 5 --seed 1 && gen start clicks --rate 5 --seed 2
session: 1
```

## HOP – kĺzavé okno

Okno dlhé **30 s**, nové začína **každých 10 s**. Jedna objednávka patrí do **troch** okien:

```terminal:execute
command: |-
  SELECT window_start, window_end, COUNT(*) AS orders
  FROM TABLE(HOP(TABLE orders, DESCRIPTOR(ts), INTERVAL '10' SECOND, INTERVAL '30' SECOND))
  GROUP BY window_start, window_end;
session: 2
```

Okná sa prekrývajú (`…:00–…:30`, `…:10–…:40`, …). Typické použitie: „priemer za posledných 5 minút,
aktualizovaný každú minútu“.

```terminal:interrupt
session: 2
```

## CUMULATE – narastajúci súčet

Okno **1 minúta**, medzivýsledok **každých 10 s**. Všetky medzivýsledky začínajú v rovnakom bode:

```terminal:execute
command: |-
  SELECT window_start, window_end, COUNT(*) AS orders, SUM(amount) AS revenue
  FROM TABLE(CUMULATE(TABLE orders, DESCRIPTOR(ts), INTERVAL '10' SECOND, INTERVAL '1' MINUTE))
  GROUP BY window_start, window_end;
session: 2
```

`window_start` sa nemení, `window_end` rastie po 10 s a čísla sa sčítavajú. Typické použitie:
„tržba od začiatku dňa, aktualizovaná každú minútu“.

```terminal:interrupt
session: 2
```

## SESSION – okno podľa aktivity

Okno trvá, kým používateľ kliká. Zavrie sa po **20 s** bez kliku. Každý používateľ má vlastné okná
(`PARTITION BY user_id`):

```terminal:execute
command: |-
  SELECT user_id, window_start, window_end, COUNT(*) AS clicks
  FROM TABLE(SESSION(TABLE clicks PARTITION BY user_id, DESCRIPTOR(ts), INTERVAL '20' SECOND))
  GROUP BY user_id, window_start, window_end;
session: 2
```

Okná majú **rôznu dĺžku** a nezačínajú na „okrúhlom“ čase. Začínajú prvým klikom a končia posledným
klikom + 20 s. Generátor robí používateľom občas 30–90 s prestávky, takže relácie sa prirodzene končia.

```terminal:interrupt
session: 2
```

| Okno | Parametre | Udalosť patrí do | Použitie |
|------|-----------|------------------|----------|
| TUMBLE | veľkosť | 1 okna | počty za minútu/hodinu |
| HOP | krok, veľkosť | veľkosť/krok okien | kĺzavý priemer |
| CUMULATE | krok, max. veľkosť | viacerých narastajúcich | „od začiatku dňa“ |
| SESSION | medzera, `PARTITION BY` | 1 relácie | aktivita používateľa |
