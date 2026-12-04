---
title: Spustenie a kontrola
---

# Spustenie a kontrola

Prostredie sa pri štarte workshopu zostavuje na pozadí (stiahnutie obrazov a build
Flink image trvá minútu-dve). Počkajme, kým je všetko pripravené:

```terminal:execute
command: lab wait
session: 1
```

> Ak terminál hlási `lab: command not found`, načítajte si profil: `source ~/.bashrc`

Skontrolujte stav služieb:

```terminal:execute
command: lab status
session: 1
```

Mali by ste vidieť:

- `kafka`, `jobmanager` – **healthy**,
- `kafka-ui`, `taskmanager` – **Up**,
- `init-checkpoints` a `kafka-init` – **Exited (0)**. Sú to jednorazové kontajnery:
  jeden pripraví zdieľaný adresár pre checkpointy, druhý vytvorí topicy.

## Otvorte webové rozhrania

```dashboard:open-dashboard
name: Flink UI
```

Na stránke **Overview** nájdite:

- **Task Managers: 1**,
- **Available Task Slots: 4**,
- **Running Jobs: 0**.

Teraz Kafka UI:

```dashboard:open-dashboard
name: Kafka UI
```

V **Topics** uvidíte `orders`, `sensors` a `clicks`, zatiaľ prázdne.

## Pozrite sa do konfigurácie

Celé prostredie je v jednom súbore. Otvorte ho a nájdite sekciu `FLINK_PROPERTIES`:

```editor:open-file
file: docker-compose.yml
```

Všimnite si:

- `taskmanager.numberOfTaskSlots: 4` – koľko paralelných úloh sa zmestí do jedného TaskManagera,
- `execution.checkpointing.interval: 10s` – checkpoint každých 10 sekúnd,
- `state.checkpoints.dir` – kam sa checkpointy ukladajú,
- `table.exec.source.idle-timeout: 10 s` – o tomto sa dozviete viac pri časových oknách.
