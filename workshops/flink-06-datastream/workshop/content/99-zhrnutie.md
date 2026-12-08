---
title: Zhrnutie
---

# Zhrnutie

| Krok | Čo ste videli | Čo si zapamätať |
|------|---------------|-----------------|
| kód | zdroj → `keyBy` → `ProcessFunction` → sinky | to isté, čo robí SQL, ale píšete to sami |
| `KeyedProcessFunction` | `MapState` + časovač v čase udalosti | stav a časovače sú základ všetkého, aj SQL okien |
| side output | neskoré merania v `sensor-late` | v DataStream API s neskorými dátami urobíte, čo chcete |
| `datastream` | `javac` + JAR + `flink run -d` | Flink a konektor sú v clustri, JAR obsahuje len váš kód |
| zmena kódu | nový `BUCKET_MS` = nová verzia jobu | `cancel` stav zahodí, `stop` so savepointom ho zachová |
| REST | `/jars/upload` a `/jars/:id/run` | za Web UI aj za skriptami v CI stojí REST |

## Upratanie

```terminal:execute
command: flink cancel $(jobid sensor-buckets)
session: 1
```

```terminal:execute
command: gen stop all
session: 1
```

Ďalej: **State a checkpointy**.
