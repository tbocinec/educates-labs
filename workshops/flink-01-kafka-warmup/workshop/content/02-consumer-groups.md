---
title: Consumer groups a lag
---

# Consumer groups a lag

Konzumenti v jednej **consumer group** si delia partície. Každá partícia patrí v skupine
práve jednému konzumentovi. Skupina si pamätá, kde skončila – **commitnutý offset**.

## Prvý konzument

V **dolnom termináli** spustite konzumenta v skupine `dashboard`:

```terminal:execute
command: kafka console-consumer --topic users --group dashboard --formatter-property print.partition=true
session: 2
```

Správy pribúdajú. V hornom termináli sa pozrite na skupinu:

```terminal:execute
command: kafka consumer-groups --describe --group dashboard
session: 1
```

Stĺpce, ktoré treba poznať:

| Stĺpec | Význam |
|--------|--------|
| `CURRENT-OFFSET` | kam skupina commitla (po túto správu je spracované) |
| `LOG-END-OFFSET` | koniec partície (posledná zapísaná správa + 1) |
| `LAG` | rozdiel = koľko správ skupina ešte nespracovala |
| `CONSUMER-ID` | ktorý konzument partíciu číta |

Všetky tri partície má teraz **jeden** konzument.

## Druhý konzument v tej istej skupine

> **Najprv si tipnite:** čo sa stane, keď spustíme druhého konzumenta v skupine `dashboard`?
> Dostanú obaja všetky správy?

Otvorte tretí terminál:

```dashboard:create-dashboard
name: Konzument 2
url: terminal:consumer2
```

A spustite v ňom druhého konzumenta:

```terminal:execute
command: kafka console-consumer --topic users --group dashboard --formatter-property print.partition=true
session: consumer2
```

Vráťte sa na záložku **Terminal** a znova sa pozrite na skupinu:

```terminal:execute
command: kafka consumer-groups --describe --group dashboard
session: 1
```

Teraz sú v stĺpci `CONSUMER-ID` **dve rôzne hodnoty**. Skupina prešla *rebalancom* a partície
sa rozdelili. Každý konzument vypisuje len správy zo svojich partícií – pozrite sa na `Partition:`
v oboch termináloch.

> Tretí konzument by dostal poslednú partíciu. **Štvrtý by nedostal nič** – partície sú len tri.
> Rovnako vo Flinku: viac subtaskov zdroja než partícií neznamená rýchlejšie čítanie.

## Iná skupina = iná aplikácia

Iná skupina číta ten istý topic **nezávisle** a od vlastného offsetu. Prečítajte 5 správ
v skupine `audit`:

```terminal:execute
command: kafka console-consumer --topic users --group audit --from-beginning --max-messages 5 --formatter-property print.offset=true
session: 1
```

Skupina `audit` začala od offsetu `0`, hoci `dashboard` je už ďaleko. Kafka po prečítaní
nič nemaže. Správy zostávajú podľa retencie topicu.

```terminal:execute
command: kafka consumer-groups --describe --group audit
session: 1
```

Skupina `audit` má veľký `LAG` a žiadneho aktívneho konzumenta. Takto vyzerá aplikácia, ktorá zaostáva alebo nebeží.

## Lag v Kafka UI

V Kafka UI otvorte **Consumers**. Vidíte obe skupiny, ich stav a celkový lag (*Consumer Lag*).
Kliknite na `dashboard` – uvidíte rozdelenie partícií medzi konzumentov.

Zastavte oboch konzumentov:

```terminal:interrupt
session: 2
```

```terminal:interrupt
session: consumer2
```
