---
navigation:
  title: Interface
  position: 50
---

# Tooltip

Hovering over a container item shows these lines (listed in display order):

| Example line | Meaning |
|---|---|
| Slots: 3/27 | Used slots / total slots |
| Capacity: 130/1728 | Items stored / maximum items |
| Remaining: 1598 | Total capacity minus items stored, including space in partially filled slots |
| Fluid Slots: 1/1 | Used tanks / total tanks (only shown when a backpack has a Tank Upgrade) |
| Fluid: 5000/16000 mB | Stored fluid / total fluid capacity (in mB) |
| Partitioned - Included Precise | Partition list and match mode (only when configured) |
| AE2 Fuzzy Card, Inverter Card, Overflow Destruction Card | Installed AE2 cards (only when present) |

> The value before the slash is the current amount; after the slash is the maximum.

## Line by line

| Line | Meaning |
|---|---|
| **Slots** | Used slots / total slots |
| **Capacity** | Items stored / maximum items |
| **Remaining** | Total capacity minus items stored, including space in partially filled slots |
| **Fluid Slots** | Used tanks / total tanks (only shown when a backpack has a Tank Upgrade) |
| **Fluid** | Stored fluid / total fluid capacity (in mB) |
| **Partitioned** | Only shown when a partition list is configured |
| **AE2 cards** | Only shown when AE2 upgrade cards are installed |

## The four partition states

| Display | Meaning |
|---|---|
| Partitioned - Included Precise | Partition list + precise match |
| Partitioned - Included Fuzzy | Partition list + Fuzzy Card |
| Partitioned - Excluded Precise | Inverter Card + precise match |
| Partitioned - Excluded Fuzzy | Inverter Card + Fuzzy Card |

# Content preview

**Hold Left Shift** while hovering a container to expand the content preview:

* shows an **icon** for each stored item type
* the **count** is drawn in the bottom-right corner of each icon
* at most 20 types are shown

Without Shift, a gray line "**Press <Left Shift> for contents**" appears in the tooltip.

> Backpacks already supported this; this mod gives chests and barrels the same behavior.

# LED

When a container is inserted into a drive, a status LED lights up next to its slot.

| Container state | LED color |
|---|---|
| Completely empty | 🟢 Green |
| **Infinity Upgrade installed** (regardless of contents) | 🟢 **Always green** |
| Has items and free slots | 🔵 Blue |
| All slots used, but per-slot limits not reached | 🟠 Orange |
| Completely full, no room at all | 🔴 Red |

## What the colors mean

* **Green**: empty container, or an Infinity Upgrade is installed (unlimited storage)
* **Blue**: running normally, new types can still be added
* **Orange**: **types are full** — no new types, but existing types keep stacking
* **Red**: **completely full** — nothing can be stored at all

> The orange/red distinction is useful:
> with orange you can still push more into existing stacks; with red nothing goes in.

## How fast the LED updates

The LED updates as soon as the container's contents change — no need to remove and reinsert it.
