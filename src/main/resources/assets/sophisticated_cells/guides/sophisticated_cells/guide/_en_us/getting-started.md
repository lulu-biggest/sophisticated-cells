---
navigation:
  title: Loading and unloading
  icon: ae2:io_port
  position: 10
---

# Leave the ore, take the backpack

To leave the ore at your base, make sure other cells on the network can accept it. Then open the **ME IO Port**.

<ItemGrid>
  <ItemIcon id="sophisticatedbackpacks:backpack" />
  <ItemIcon id="ae2:io_port" />
  <ItemIcon id="ae2:drive" />
</ItemGrid>

## Unload at home

1. Set the direction to **Transfer data to Network**.
2. Select **Move to output when empty**.
3. Put the backpack in an input slot. When it reaches the output side, take the empty backpack.

> **Keeping your pickaxe? Take it out first.** The port tries to move everything, including tools and fluids in tanks. A whitelist only restricts insertion, so it will not keep your pickaxe in the backpack.

## Load up before leaving

Building a road? Mark cobblestone on an empty chest in the [Cell Workbench](partition.md). Set the port to **Transfer data to Storage Cell** and insert the chest. The network will fill it with cobblestone.

If you only want a few stacks, take that amount from the terminal. A partition selects types, not quantities.

## Backpack stuck in the input slot?

Check the tooltip. If items remain, make sure another cell can accept them. If the item slots are empty, check for fluid left in the tanks. Also make sure there is a free output slot.

[Home](index.md) · Next: [Choosing a container](containers.md)
