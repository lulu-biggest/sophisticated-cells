---
navigation:
  title: Upgrades and fluids
  icon: sophisticatedbackpacks:tank_upgrade
  position: 40
---

# More items or more variety?

If cobblestone fills your chest too quickly, add a **Stack Upgrade**. If a handful of each part takes up every slot, choose a **container with more slots**.

<ItemGrid>
  <ItemIcon id="sophisticatedstorage:stack_upgrade_tier_2" />
  <ItemIcon id="sophisticatedbackpacks:tank_upgrade" />
  <ItemIcon id="sophisticatedstorage:infinity_upgrade" />
</ItemGrid>

## Stack Upgrades: more items per slot

Start with a chest that holds 64 cobblestone per slot. A 4x upgrade raises that to 256. Add a 2x upgrade and the multipliers combine to give 512 per slot. The number of slots stays the same.

Limited barrels have a built-in multiplier. Here is a wooden Limited Barrel IV with default settings:

| Setup | Per slot | All 4 slots |
| --- | --- | --- |
| Built-in 8x | 512 | 2,048 |
| Add a 4x upgrade | 2,048 | 8,192 |

Servers can change base capacities and upgrade limits. Compare the actual slot and capacity values in each container's tooltip.

## Tank Upgrade: store fluids in a backpack

Install a Tank Upgrade in a Sophisticated Backpack. Check that the tooltip now shows fluid slots and capacity. Put it back in the drive to access the fluid from your ME network. One bucket is 1,000 mB.

Only backpacks support fluid storage. If the backpack has a whitelist, remember to mark the fluid as well.

## Infinity Upgrade: withdraw items repeatedly

You can keep withdrawing items from infinite slots. Sending more of the same item to such a slot does not build up a separate stockpile. The Infinity Upgrade cannot be combined with other Sophisticated upgrades.

> **A Stack Upgrade Ω is not an Infinity Upgrade.** The former gives you a very large capacity, but taking items out still reduces the stored amount.

## Where to install upgrades

Use the container's own interface or the Cell Workbench. Chests and barrels take Sophisticated Storage upgrades; backpacks take Sophisticated Backpacks upgrades. If the workbench does not show all upgrade slots, use the container's own interface.

Only Stack, Tank and Infinity upgrades affect cell operation. To restrict what the network inserts, use a [partition in the Cell Workbench](partition.md) instead of relying on Filter or Void upgrades.

[Home](index.md) · Next: [Capacity and lights](capacity.md)
