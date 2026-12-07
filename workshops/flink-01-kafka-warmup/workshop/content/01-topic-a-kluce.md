---
title: Topic, kľúč a partícia
---

# Topic, kľúč a partícia

## Vlastný topic

Vytvorte topic `warmup` s **tromi partíciami**:

```terminal:execute
command: kafka topics --create --topic warmup --partitions 3 --replication-factor 1
session: 1
```

Pozrite sa, ako vyzerá:

```terminal:execute
command: kafka topics --describe --topic warmup
session: 1
```

Každá partícia má svojho **lídra** (`Leader: 1`). Máme len jeden broker, takže je to všade broker 1.
`ReplicationFactor: 1` znamená jednu kópiu dát. V produkcii sa používajú aspoň tri.

## Správy s kľúčom

Pošleme šesť správ. Pred dvojbodkou je **kľúč** (meno používateľa), za ňou hodnota (akcia):

```terminal:execute
command: |-
  printf 'jana:login\npeter:login\njana:add_to_cart\nlucia:login\njana:checkout\npeter:logout\n' | kafka console-producer --topic warmup --reader-property parse.key=true --reader-property key.separator=:
session: 1
```

> **Najprv si tipnite:** budú všetky správy používateľky `jana` v tej istej partícii?

Prečítajte topic od začiatku. Vypíšeme aj partíciu, offset a kľúč:

```terminal:execute
command: kafka console-consumer --topic warmup --from-beginning --max-messages 6 --formatter-property print.partition=true --formatter-property print.offset=true --formatter-property print.key=true
session: 1
```

Čo vidíte:

- Všetky správy s kľúčom `jana` sú v **jednej partícii** a v **poradí**, v akom ste ich poslali
  (`login` → `add_to_cart` → `checkout`).
- Offset sa počíta **v každej partícii zvlášť** – každá partícia začína od `0`.
- Výstup je zoradený po partíciách, nie podľa času odoslania. Poradie platí len **v rámci partície**.

> **Prečo?** Producer z kľúča vypočíta hash a podľa neho vyberie partíciu. Rovnaký kľúč = rovnaká
> partícia, pokiaľ producer nezadá partíciu sám alebo nepoužije vlastný partitioner. A pokiaľ sa
> nezmení počet partícií topicu.

## Rovnaké v Kafka UI

V Kafka UI otvorte **Topics → warmup → Messages**. Vidíte stĺpce *Partition*, *Offset* a *Key*.
Kliknite na správu – zobrazí sa jej hodnota, hlavičky a čas.

## Reálne dáta

Spustite generátor vymyslených používateľov (2 správy za sekundu, stále rovnaká postupnosť vďaka `--seed`):

```terminal:execute
command: gen start users --rate 2 --seed 7
session: 1
```

V Kafka UI otvorte **Topics → users → Messages**. Kľúč je `user-N`.
Nájdite niekoľko správ jedného používateľa (napr. `user-17`) a overte, že sú vždy v tej istej partícii.

> **Čo si odniesť:** partícia je jednotka poradia a paralelizmu. Flink číta každú partíciu
> jedným subtaskom – preto bude počet partícií dôležitý aj vo Flinku.
