---
navigation:
  title: Storage Capacity
  position: 20
---

# How capacity is calculated

```
per-slot limit = 64 x base stack multiplier x stack upgrade multiplier
total capacity = slot count x per-slot limit
```

## Where the two multipliers come from

**Base stack multiplier**

Only **limited barrels** have one; every other container is 1x.

A limited barrel's multiplier depends on **both tier and material** (higher tiers have more
slots but a lower multiplier, keeping total capacity roughly similar):

| Tier | Slots | Wood | Copper | Iron | Gold | Diamond | Netherite |
|---|:---:|---|---|---|---|---|---|
| I | 1 | 32x | 53x | 64x | 96x | 128x | 160x |
| II | 2 | 16x | 27x | 32x | 48x | 64x | 80x |
| III | 3 | 10x | 17x | 20x | 30x | 40x | 50x |
| IV | 4 | 8x | 13x | 16x | 24x | 32x | 40x |

> These are Sophisticated's default config values. Server admins can change them in
> Sophisticated Storage's config file.

**Stack upgrade multiplier**

Determined by the **stack upgrades** installed in the container. Different tiers give different
multipliers, and **multiple upgrades multiply together**.

**Chests / barrels** use Sophisticated Storage stack upgrades:

| Stack upgrade | Multiplier |
|---|---|
| Stack Upgrade T1 | 2x |
| Stack Upgrade T1 Plus | 3x |
| Stack Upgrade T2 | 4x |
| Stack Upgrade T3 | 8x |
| Stack Upgrade T4 | 16x |
| Stack Upgrade T5 | 32x |
| Stack Upgrade Omega | unlimited |

**Backpacks** use Sophisticated Backpacks stack upgrades:

| Stack upgrade | Multiplier |
|---|---|
| Stack Upgrade Starter | 2x |
| Stack Upgrade T1 | 2x |
| Stack Upgrade T2 | 4x |
| Stack Upgrade T3 | 8x |
| Stack Upgrade T4 | 16x |
| Stack Upgrade Omega | unlimited |

For example, one 2x plus one 4x gives a total of 2 x 4 = 8x.

> The tables above are the built-in multipliers of the Sophisticated upgrade items
> (hard-coded, not configurable).
> This mod's capacity calculation **follows Sophisticated exactly**, so the real capacity always
> matches what the game shows.
> The `Omega` tier uses a 32-bit integer maximum, which effectively means "unlimited per slot".

# Slot (type) limit

Equal to the container's own **item slot count**.

| Container | Slots |
|---|---|
| Barrel, basic chest | 27 |
| Iron chest | 54 |
| Gold chest | 81 |
| Diamond chest | 108 |
| Limited barrel I ~ IV | 1 / 2 / 3 / 4 |
| Backpack | depends on backpack tier |

# An example

**Limited oak barrel IV**

* slots: 4
* base stack multiplier: 8
* no stack upgrade installed

```
per-slot limit = 64 x 8 x 1 = 512
total capacity = 4 x 512 = 2048
```

With a 4x stack upgrade installed:

```
per-slot limit = 64 x 8 x 4 = 2048
total capacity = 4 x 2048 = 8192
```

# Types vs. capacity

These are two different limits:

| Limit | Meaning | When it is reached |
|---|---|---|
| **Slots (types)** | How many **different kinds** of items fit | New types are rejected, but existing types keep stacking |
| **Capacity (count)** | How many items **in total** fit | Nothing can be stored at all |

The drive LED distinguishes the two — see [Interface](display.md).
