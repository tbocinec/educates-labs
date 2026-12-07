---
title: Zhrnutie
---

# Zhrnutie

Zopakovali ste si:

- ✅ **topic a partície** – partícia je jednotka poradia a paralelizmu,
- ✅ **kľúč → partícia** – rovnaký kľúč skončí v rovnakej partícii (pokiaľ producer nezvolí partíciu
  sám a nezmení sa počet partícií), poradie platí len v rámci partície,
- ✅ **consumer group** – partície sa delia medzi konzumentov, viac konzumentov než partícií nepomôže,
- ✅ **lag** – `LOG-END-OFFSET − CURRENT-OFFSET`, prvý signál, že aplikácia nestíha,
- ✅ **replay** – offset sa dá posunúť dozadu a log prečítať znova.

## Kde sa to vráti vo Flinku

| Kafka | Flink |
|-------|-------|
| partícia | jeden subtask zdroja číta jednu alebo viac partícií |
| kľúč | `GROUP BY` / `keyBy` – rovnaký kľúč spracuje rovnaký subtask |
| lag | metrika `pendingRecords` a lag consumer group – „nestíhame“ |
| replay | `scan.startup.mode`, obnova z checkpointu a savepointu |

Ďalej: **Stream processing a Flink 2.x**.
