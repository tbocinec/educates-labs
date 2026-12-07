---
title: Úvod a štart prostredia
---

# 10 · Nájdi úzke miesto

Ste na pohotovosti. Prišiel alert: *„dashboard objednávok mešká“*. Job beží, nepadá,
v logu nie je žiadna chyba. Kde je problém?

V tomto labe:

1. nájdete **úzke miesto** pomocou backpressure a busy time vo Flink UI,
2. to isté zistíte cez **REST API** – tak, ako to robí monitoring,
3. skúsite **pridať paralelizmus** a uvidíte, prečo to nestačí (**skew**),
4. opravíte **príčinu**,
5. (bonus) rozlúštite **reštartovaciu slučku**.

Pri každej otázke najprv **premýšľajte sami**. Riešenie je v sekcii *Riešenie*. Rozbaľte ju
až potom.

## Štart

```terminal:execute
command: lab wait
session: 1
```

> Ak terminál hlási `lab: command not found`, načítajte profil: `source ~/.bashrc`.
> Ak `lab wait` čaká dlhšie ako 5 minút, pozrite log: `cat /tmp/lab-up.log`.

Tentoraz posielame **500 objednávok za sekundu** od 5 zákazníkov:

```terminal:execute
command: gen start orders --rate 500 --keys 5
session: 1
```

Pomocné príkazy v tomto labe:

| Príkaz | Čo robí |
|--------|---------|
| `flink-sql -f /opt/sql/<súbor>` | spustí SQL súbor zo `sql/` (môžete si ho otvoriť v editore) |
| `jobid lab10` | ID bežiaceho jobu, ktorého meno obsahuje `lab10` |
| `rest /jobs/overview` | volanie Flink REST API (JobManager, port 8081) |
| `flink-top` | busy / backpressure / idle pre každý vertex bežiacich jobov |
