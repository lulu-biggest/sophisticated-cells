---
navigation:
  title: Capacity and lights
  icon: sophisticatedstorage:limited_barrel_1
  position: 50
---

# Why won't it fit if there is space left?

Put 64 iron ingots into a basic Limited Barrel I. The tooltip says 1,984 more items can fit. Why won't it take even one gold ingot?

<ItemGrid>
  <ItemIcon id="sophisticatedstorage:limited_barrel_1" />
  <ItemIcon id="minecraft:iron_ingot" />
  <ItemIcon id="minecraft:gold_ingot" />
</ItemGrid>

* Slots: 1/1
* Capacity: 64/2048
* Remaining: 1984

**The only slot already holds iron.** The remaining room is in that same slot, so it can only take more iron. To store gold, free up a whole slot or choose a barrel with at least two slots.

**Slots** counts occupied slots; **Capacity** counts individual items. One item type can occupy several slots. **Remaining** adds up unused space across all slots, not how many items of any particular type will fit.

## Read the light at the lower left of the panel

* **Green:** Empty. Containers with an Infinity Upgrade also show green even when holding items.
* **Blue:** In use, with a free item slot or room in a backpack tank.
* **Orange:** No empty slots, but some stacks can still grow. The iron barrel above shows orange.
* **Red:** Full. Take some items out or increase capacity.

A backpack can show blue with no free item slots if there is room in a tank. Fluid space cannot hold items. If an empty item slot is available, check the [partition and Inverter Card](partition.md).

[Home](index.md) · Next: [Panel guide](display.md)
