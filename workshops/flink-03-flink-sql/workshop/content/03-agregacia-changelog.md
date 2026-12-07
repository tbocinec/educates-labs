---
title: Agregácia a changelog
---

# Agregácia a changelog

> **Najprv si tipnite:** spočítame objednávky a tržbu pre každého zákazníka. Vstup nikdy neskončí.
> Kedy Flink vypíše výsledok?

```terminal:execute
command: SELECT customer_id, COUNT(*) AS orders, SUM(amount) AS revenue FROM orders GROUP BY customer_id;
session: 2
```

Flink nečaká na koniec. Výsledok vypíše **hneď** a pri každej novej objednávke ho **opraví**.
Pozrite sa na stĺpec `op`:

| op | Význam |
|----|--------|
| `+I` | prvý výsledok pre zákazníka |
| `-U` | predchádzajúci výsledok už neplatí |
| `+U` | toto je nový výsledok |

Takejto postupnosti zmien sa hovorí **changelog**. Výsledok dotazu nie je tabuľka, ale
*prúd zmien tabuľky*.

Aby to fungovalo, Flink si pre každého zákazníka **pamätá** aktuálny počet a súčet. To je
**stav**. Stav sa ukladá do checkpointov (tu každých 10 s) a po páde sa obnoví.

```terminal:interrupt
session: 2
```

> **Pozor na veľkosť stavu.** Tu je 5 zákazníkov. Pri `GROUP BY session_id` alebo `GROUP BY order_id`
> by stav rástol donekonečna – každý nový kľúč pribudne a nikdy nezmizne. Riešením je časové okno
> (časť o čase) alebo TTL stavu (krok 6).
