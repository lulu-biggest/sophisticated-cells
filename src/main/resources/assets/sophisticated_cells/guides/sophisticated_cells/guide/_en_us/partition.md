---
navigation:
  title: Partition List & AE2 Cards
  position: 40
---

# Partition list (marking items)

In the Cell Workbench, a container provides **63 partition slots**.

## Do I need an upgrade card?

**No.** All 63 slots are usable right away, with no upgrade installed.

## How to mark

* **Click a partition slot with an item in hand** to mark it
* One slot records one item type; quantities are not recorded

## What happens after marking

| State | Behavior |
|---|---|
| Nothing marked | Everything can be stored (same as no partition list) |
| Some items marked | **Only marked items and fluids can be inserted** |

## Important: the partition list only restricts insertion

The following are **not** affected by the partition list:

* **Extraction** — items already in the container can always be taken out, marked or not
* **Network visibility** — items already in the container still show up on the network

Example: you store some stone first, then mark "only iron ingots".
Result: iron ingots can still be inserted, stone can no longer be inserted, but **the existing stone
can still be extracted and is still visible on the network**.

This matches the partition semantics of native AE2 storage cells.

# AE2 upgrade cards

The workbench also provides **3 card slots** for AE2's three upgrade cards.

**Rule**: any card slot accepts any of the three cards, but **at most 1 of each type**.

<ItemGrid>
  <ItemIcon id="ae2:fuzzy_card" />
  <ItemIcon id="ae2:inverter_card" />
  <ItemIcon id="ae2:void_card" />
</ItemGrid>

## Fuzzy Card

Turns the partition list from "precise match" into "match by durability percentage".

With it installed, the workbench shows a **fuzzy mode** selector:

| Mode | Matching |
|---|---|
| Ignore | Precise match (default) |
| 99% / 75% / 50% / 25% | Match by remaining durability percentage |

### Scope

* Only makes a real difference for items **with durability** (tools, weapons, armor)
* For plain items (stone, iron ingots, etc.) fuzzy and precise give the same result
* **Fluids have no durability, so the Fuzzy Card does nothing for them**

## Inverter Card

Turns the partition list **into a blacklist**.

| Without Inverter Card | With Inverter Card |
|---|---|
| Only **marked** items are accepted | Only **unmarked** items are accepted |

### Note the empty-list case

**When the partition list is empty, both modes accept everything.**

So the Inverter Card only really does something **after you have marked items**:

* mark "stone" + Inverter Card -> stone is rejected, everything else is accepted

## Overflow Destruction Card

When an item **matches the partition list** but cannot be stored because capacity or types are
full, **the excess is destroyed outright**, and the network is told "fully stored".

### When it destroys

| Situation | Result |
|---|---|
| Item matches the partition list but the container is full | The part that does not fit is **destroyed** |
| Item does not match the partition list | **Rejected** by the partition list, not destroyed |
| Empty partition list + no free slot + new type | **Not destroyed**, returns "cannot store" normally |

### Please read before using

**This card really deletes items.**

If the container also has filter- or void-type configuration, a large amount of items could vanish.
Only use it when you genuinely want "discard once full".

# Side-by-side comparison

| Card | Affects insertion | Affects extraction | Destroys items |
|---|:---:|:---:|:---:|
| Fuzzy Card | ✅ changes match precision | ❌ | ❌ |
| Inverter Card | ✅ inverts the partition list | ❌ | ❌ |
| Overflow Destruction Card | ✅ destroys excess when full | ❌ | ⚠️ **yes** |
