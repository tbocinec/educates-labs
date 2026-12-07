---
title: Pomôže paralelizmus?
---

# Pomôže paralelizmus?

Prvý nápad na pohotovosti: *„pridajme paralelizmus“*. Máme 4 sloty, skúsme 4.

```terminal:execute
command: flink cancel $(jobid lab10) && flink-sql -f /opt/sql/02-scale-out.sql
session: 1
```

Počkajte minútu a pozrite sa:

```terminal:execute
command: flink-top
session: 1
```

## Úloha 3: prečo to nestačí?

V UI otvorte job **lab10-scaled**, kliknite na druhý box a otvorte **SubTasks**. Pozrite sa na
*Records Received* pre každý subtask. Otvorte aj záložku jobu **Data Skew**.

> **Otázka:** pracujú všetky 4 subtasky? Prečo?

```section:begin
title: Riešenie
```

V našom teste dostali subtasky `8542 / 0 / 8350 / 8045` záznamov. **Jeden nedostal nič.**
`flink-top` ukazuje *busy max 999*. REST vracia pre `busyTimeMsPerSecond` `skew: 50`.

Máme len **5 kľúčov** (`--keys 5`). `GROUP BY customer_id` posiela každého zákazníka na jeden
subtask podľa hashu kľúča. Na 4 subtasky sa 5 kľúčov rozdelí nerovnomerne. Jeden dostane dva,
iný žiadny. Paralelizmus nad počet kľúčov nepomôže vôbec.

Aj pri rovnomernom rozdelení by išlo len o prenášanie problému na viac CPU. **Príčinou je
drahý výpočet, nie málo paralelizmu.**

```section:end
```

> **V praxi:** skew vzniká pri málo kľúčoch, pri „horúcom“ kľúči (jeden zákazník má polovicu
> prevádzky) alebo pri `NULL` kľúči. Záložka *Data Skew* a metrika `skew` v REST to ukážu.
> Pri agregáciách pomáha *local-global* agregácia (`table.optimizer.agg-phase-strategy`, potrebuje
> mini-batch). Pri joinoch pomáha zmena kľúča.
