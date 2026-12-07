---
title: Zhrnutie
---

# Zhrnutie

| Videli ste | Čo si zapamätať |
|------------|-----------------|
| tumbling okno | výsledok príde, až keď watermark prejde koniec okna (tu ~5–6 s) |
| neskoré dáta | po zavretí okna sa zahodia bez chyby → sledujte `numLateRecordsDropped` |
| watermark 5 s vs 30 s | väčšie oneskorenie = presnejšie, ale neskôr |
| prázdna partícia | watermark stojí, okná nič nepošlú → `table.exec.source.idle-timeout` |
| HOP, CUMULATE, SESSION | rovnaký zápis `TABLE(...)`, iný tvar okien |

## Upratanie

```terminal:execute
command: gen stop all
session: 1
```

```terminal:execute
command: QUIT;
session: 2
```

Ďalej: **DataStream API** (demo) a **Stav, checkpointy a savepointy**.
