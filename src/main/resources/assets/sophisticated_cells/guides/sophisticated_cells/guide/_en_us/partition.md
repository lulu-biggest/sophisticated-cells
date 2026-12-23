---
navigation:
  title: Partitions and cards
  icon: ae2:cell_workbench
  position: 30
---

# Make a barrel accept only iron ingots

You do not need a card. Mark iron ingots in the Cell Workbench to set up a whitelist.

1. Put the barrel in the cell slot of the **Cell Workbench**.
2. Pick up an iron ingot and click an empty partition slot. Its icon stays without consuming the ingot.
3. Check the partition and inclusion settings in the barrel's tooltip, then put it back in the drive.

> **What if the barrel already holds gold ingots?** They remain visible and can still be withdrawn. The barrel now rejects incoming gold, though other cells may accept it.

Each container has **63 partition slots** for item and fluid filters. Clear them all to remove the restriction. These slots store rules, not items.

## Add cards to change the rules

The Cell Workbench provides three AE2 card slots. You can combine cards, but only one of each type.

<ItemGrid>
  <ItemIcon id="ae2:inverter_card" />
  <ItemIcon id="ae2:fuzzy_card" />
  <ItemIcon id="ae2:void_card" />
</ItemGrid>

### Inverter Card: switch to a blacklist

With iron ingots still marked, the barrel accepts everything except iron ingots. With nothing marked, it still accepts all types.

### Fuzzy Card: sort tools by durability

To collect used iron pickaxes, mark a damaged iron pickaxe, install the card and select **Split Damaged Items**. You can also split tools at 25%, 50% or 75% durability.

### Overflow Destruction Card: discard the excess

The partition is checked first. Rejected items are not destroyed. For allowed items, the container stores what fits and destroys the rest.

* **Some room left:** A barrel with room for 10 more cobblestone receives 64. It stores 10 and destroys 54.
* **No empty slots:** Every slot holds cobblestone. Even if more cobblestone would fit, there is nowhere to put iron ingots. All incoming ingots allowed by the partition are destroyed.

> **With no partition, every item type is allowed.** The iron in this example is destroyed even if you never marked it. To discard only excess cobblestone, whitelist just cobblestone before adding the card. Destroyed items cannot be recovered.

[Home](index.md) · Next: [Upgrades and fluids](upgrades.md)
