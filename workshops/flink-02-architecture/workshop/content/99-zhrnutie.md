---
title: Zhrnutie
---

# Zhrnutie

| Videli ste | Kde v UI | Čo si zapamätať |
|------------|----------|-----------------|
| sloty a TaskManagery | **Overview**, **Task Managers** | prvá kontrola pri každom probléme |
| reťazenie a shuffle | graf jobu: boxy a šípky `HASH` | box = chain v jednom vlákne, šípka = sieť |
| slot sharing | Overview: 4 subtasky v 2 slotoch | job potrebuje sloty podľa max. paralelizmu |
| job bez slotov | tasky `SCHEDULED`, záznamy 0 | `RUNNING` neznamená, že job pracuje |
| pád TaskManagera | **Exceptions**, **Checkpoints → Latest Restore** | výpadok sa zistí z heartbeatu, stav sa obnoví z checkpointu |
| pamäť | TaskManager → **Metrics**, log pri štarte | nastavujte `process.size`, heap je len časť |
| režimy výsledkov | SQL Client `table / changelog / tableau` | streaming výsledok je postupnosť zmien `+I -U +U -D` |

Ďalej: **Flink SQL**.
