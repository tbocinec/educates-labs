---
title: 5 s alebo 30 s?
---

# 5 s alebo 30 s?

Väčšie oneskorenie watermarku znamená **menej zahodených** udalostí, ale **neskorší výsledok**.
Overíme to na rovnakých dátach.

## Dve tabuľky nad tým istým topicom

`LIKE` skopíruje definíciu tabuľky `orders`. Zmeníme len to, čo potrebujeme. Obe tabuľky čítajú
**len nové** správy (`latest-offset`), aby porovnanie nekazila história (pozri predchádzajúci krok):

```terminal:execute
command: |-
  CREATE TABLE orders_live
  WITH ('scan.startup.mode' = 'latest-offset', 'properties.group.id' = 'orders-live')
  LIKE orders;
session: 2
```

```terminal:execute
command: |-
  CREATE TABLE orders_live_wm30 (
    WATERMARK FOR ts AS ts - INTERVAL '30' SECOND
  ) WITH ('scan.startup.mode' = 'latest-offset', 'properties.group.id' = 'orders-live-wm30')
  LIKE orders (OVERWRITING WATERMARKS);
session: 2
```

## Jeden dotaz, dva watermarky

`UNION ALL` spojí výsledky oboch okien do jedného výpisu:

```terminal:execute
command: |-
  SELECT 'wm 5s' AS wm, window_start, COUNT(*) AS orders, CURRENT_TIMESTAMP AS emitted
  FROM TABLE(TUMBLE(TABLE orders_live, DESCRIPTOR(ts), INTERVAL '10' SECOND))
  GROUP BY window_start, window_end
  UNION ALL
  SELECT 'wm 30s', window_start, COUNT(*), CURRENT_TIMESTAMP
  FROM TABLE(TUMBLE(TABLE orders_live_wm30, DESCRIPTOR(ts), INTERVAL '10' SECOND))
  GROUP BY window_start, window_end;
session: 2
```

Nechajte ho bežať **aspoň minútu**. Prvé jedno-dve okná budú neúplné (dotaz začal uprostred okna).
Potom nájdite rovnaké `window_start` v oboch riadkoch a porovnajte:

| | wm 5s | wm 30s |
|---|---|---|
| kedy príde výsledok (`emitted − window_start − 10 s`) | asi **5–6 s** po konci okna | asi **30 s** po konci okna |
| `orders` | **menej** | **viac** – neskoré objednávky sa stihli započítať |

V našom teste: okno s `wm 5s` = **46**, s `wm 30s` = **54** objednávok; v inom okne 49 vs. 52.
Vaše čísla budú iné, ale `wm 30s` bude mať takmer vždy viac.

```terminal:interrupt
session: 2
```

## Ako vybrať oneskorenie

- Zmerajte, ako veľmi zdroje **naozaj meškajú** (napr. rozdiel medzi časom spracovania a `ts`).
- Vyberte hodnotu, ktorá pokryje väčšinu prípadov – nie každý extrém.
- Pre zvyšok rozhodnite **vedome**: zahodiť, poslať bokom (v DataStream API *side output*),
  alebo prepočítať neskôr dávkou.

> **Žiadne nastavenie nie je „správne“.** Dashboard chce rýchlo, fakturácia chce presne.
> Ten istý tok môže mať dva joby s rôznym watermarkom.
