# Checking the mounted inventory index

Run from the repository root with JDK 21. This check uses only in-memory slots.

```sh
javac --release 21 -encoding UTF-8 -d build/index-check src/main/java/com/sophisticatedcells/cell/SlotIndex.java checks/SlotIndexCheck.java
java -cp build/index-check com.sophisticatedcells.cell.SlotIndexCheck
```

The test compares 200,000 operations with a linear reference implementation. It verifies simulation, extraction, insertion, external writes, full invalidation, key totals, empty slots, partially filled stacks, requests larger than a signed integer and fallback for custom inventory parts.

The server-thread index is disposable. The inventory remains authoritative. Each mount tracks its own slot changes through a weak listener. A handler, size or base limit change rebuilds the index. The transfer path tries existing stacks first, then vacant slots. Large committed transfers across several ordinary slots use the handler's bulk API. Other inventory parts, infinite slots and previews keep the existing transfer path.

## In-game validation still needed

- Mount and unmount chests, double chests, limited barrels and backpacks. Verify partitions, the IO Port, drive LEDs and tooltip summaries after saving and reloading.
- Compare ordinary, named and enchanted items. Verify another view sees single and bulk writes. Repeat after a capacity upgrade or a change to an infinite or custom slot.
- Check backpack fluids and filters with and without an overflow card using disposable items.
- Profile iteration and single-item automation separately. The index consumes memory per mount and adds maintenance work on writes.

The separate Vesper Cells implementation, including its own build, tests, workbench integration, UI, resources and original icon, is in `vesper-cells/`. It is outside the upstream source sets. Do not install both adapters together.
