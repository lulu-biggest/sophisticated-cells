---
navigation:
  title: Upgrades
  position: 30
---

Sophisticated upgrades can be installed in **the container's own interface** or in an
**AE2 Cell Workbench**.

> Backpack items can be opened with right-click; chests and barrels must be placed in the world
> first before their interface can be opened.

> **Note**: AE2's three upgrade cards (**Fuzzy Card, Inverter Card, Overflow Destruction Card**)
> can only be installed or removed in an **AE2 Cell Workbench**.

# Available Sophisticated upgrades

When the container is used as a storage cell, **only these three kinds of upgrades take effect**:

| Upgrade | Effect |
|---|---|
| **Stack Upgrade** | Raises the per-slot limit, directly increasing total capacity |
| **Tank Upgrade** | Lets a backpack store fluids (backpacks only) |
| **Infinity Upgrade** | Makes the container's stored items unlimited |

<ItemGrid>
  <ItemIcon id="sophisticatedstorage:stack_upgrade_tier_4" />
  <ItemIcon id="sophisticatedbackpacks:tank_upgrade" />
  <ItemIcon id="sophisticatedstorage:infinity_upgrade" />
</ItemGrid>

## Install limits

Upgrade install limits **match Sophisticated exactly**. Each stack upgrade has its own cap,
and anything beyond it is rejected.

## Chest and backpack upgrades are not interchangeable

Sophisticated Storage and Sophisticated Backpacks each have their own upgrade items:

* **Chests / barrels** -> only Sophisticated Storage upgrades
* **Backpacks** -> only Sophisticated Backpacks upgrades

They look similar but **cannot be mixed**.

# Infinity Upgrade

Sophisticated has two infinity upgrades; **they behave identically as a storage cell**.

<ItemGrid>
  <ItemIcon id="sophisticatedstorage:infinity_upgrade" />
  <ItemIcon id="sophisticatedstorage:survival_infinity_upgrade" />
</ItemGrid>

| Item | English name | Difference |
|---|---|---|
| **Infinity Upgrade** | Infinity Upgrade (Admin) | Only admins can set infinite items and break the container |
| **Survival Infinity Upgrade** | Survival Infinity Upgrade | Any player can set infinite items and break the container |

Their **storage behavior in cell mode is exactly the same**; only who can operate them differs.

## Effect

* **stored item counts become unlimited**, and can be extracted without limit
* inserting **more of the same item** is absorbed directly, **without taking a new slot**

## Exclusivity

**The Infinity Upgrade is exclusive**: if the container already has any other upgrade
(stack, tank, etc.), the Infinity Upgrade cannot be installed.

This is a Sophisticated rule. If it will not go in, remove the other upgrades first.

# Upgrades that do nothing

The following upgrades are ignored while the container is used as a **storage cell**:

* Filter
* Void
* Compacting
* Smelting / Smoking / Blasting
* Magnet / Pickup
* Feeding / Alchemy
* other behavior upgrades

**Why?**

A cell only keeps the "capacity" and "fluid" effects. Upgrades like Filter and Void change where
items go; if they silently took effect on an AE network, items could easily be destroyed or
vanish without warning.

> Note: these upgrades are **not broken** — when the container is placed in the world as a
> **block** and you open its interface, they work normally. They simply do not participate while
> the container is a cell.

# What the upgrade area looks like

In the Cell Workbench, a container's upgrade area contains:

* Sophisticated upgrade slots (count depends on the container)
* **3 extra AE2 card slots** (see [Partition list & AE2 cards](partition.md))

Every available upgrade slot is shown; just drag items in.
