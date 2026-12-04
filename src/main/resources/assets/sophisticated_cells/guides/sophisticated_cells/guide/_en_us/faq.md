---
navigation:
  title: FAQ
  position: 60
---

# Will I lose the items already in the container?

**No.** Container contents always live in the container itself, regardless of whether it is used as
a cell. Put it in a drive, take it out, put it back — the items are still there.

# Why can't a chest take a Tank Upgrade?

In Sophisticated itself, **the Tank Upgrade is a backpack-only** upgrade item.
Chests and barrels have no equivalent, so they cannot store fluids.

If you want fluid storage, use a **backpack**.

# Why can't I install the Infinity Upgrade?

**The Infinity Upgrade is exclusive.**

If the container already has any other upgrade (stack, tank, etc.), the Infinity Upgrade cannot be
installed. The game reports "any upgrade already exists" or "no upgrade can be added".

Fix: remove the other upgrades from the container first.

# I marked items in the partition list, why do other items still show on the network?

**The partition list only restricts insertion; it does not restrict extraction or visibility.**

Items that were stored before you marked the list, even if they are not on it:

* still show up on the ME network
* can still be extracted normally
* simply cannot be **inserted** any more

This matches the partition behavior of native AE2 storage cells.

# The Fuzzy Card seems to do nothing

Fuzzy matching works **by durability percentage**:

* for items **without durability** (stone, iron ingots, etc.) fuzzy and precise give identical results
* it only makes a difference for items **with durability** (tools, weapons, armor)
* **fluids are completely unaffected by the Fuzzy Card**

If everything you marked is a plain item, the Fuzzy Card genuinely makes no visible difference.
That is expected.

# Why don't Filter/Void upgrades work while it's a cell?

This is **intentional**.

Cell mode keeps only the "capacity" and "fluid" effects. Upgrades like Filter and Void change where
items go; if they silently took effect on an AE network, items would easily be destroyed or vanish
without warning.

> These upgrades are not broken. When you place the container **back in the world as a block** and
> open its interface, Filter, Void and the rest still work normally.

# The LED is blue — is that normal?

**Yes.**

AE2's native color convention is:

* green = empty container
* blue = has contents but not full
* orange = types are full
* red = completely full

Blue means healthy and running, not an error.

# With the Infinity Upgrade installed, why is the LED always green?

The Infinity Upgrade makes storage unlimited, so the container is never truly "full".
The LED stays green by design.

# Can I use several containers at once?

Yes.

* one drive can hold multiple containers
* they can be mixed with native AE2 cells
* each container's capacity, partition list and upgrades are independent

# Is this better than a Storage Bus?

Yes, mainly in two ways:

1. **Fewer devices**: no Storage Bus, and no extra channel
2. **Better performance**: a Storage Bus calls the container's full logic slot by slot on every
   transfer (including all upgrade checks), while as a cell it only does basic slot reads and writes

The more upgrades the container has, the bigger the performance gap.

# Will configuration be lost when I take the container out?

**No.**

* upgrades, partition list and AE2 cards are stored on the container item itself
* move it to another drive, put it in a backpack, put it back — configuration is still there

# Is configuration lost if I place the container in the world and break it again?

**Yes — this is a known issue at the moment.**

The partition list, fuzzy mode and AE2 upgrade cards all live in **the item's components**,
and Sophisticated's block place/break flow does not carry those components over. So the two
cases behave completely differently:

| Action | Configuration |
|---|---|
| Take it out of a drive, put it in a backpack, switch drives | ✅ stays intact |
| **Place it in the world as a block, then break and pick it up** | ❌ partition list, fuzzy mode and AE2 cards are **all lost** |

> **Advice**: once you have configured a partition list, avoid placing the container in the world
> as a block again.
> This is planned to be fixed in a future release.

# Can shulker boxes and tank blocks be used?

**No.**

This mod only handles four container types: Sophisticated Storage chests, barrels, limited barrels,
and Sophisticated Backpacks.
