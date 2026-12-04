# Sophisticated-Cells

[简体中文](README.md) | **English**

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-green)](https://www.minecraft.net/)
[![NeoForge](https://img.shields.io/badge/NeoForge-21.1.229+-orange)](https://neoforged.net/)
[![License](https://img.shields.io/badge/License-MIT-blue)](LICENSE)

Lets **Sophisticated Storage** chests, barrels and **Sophisticated Backpacks** backpacks
work directly as **AE2 storage cells** inside an ME Drive.

No Storage Bus needed, no extra channel consumed, and capacity/upgrade behavior
follows the container itself.

> 📖 A full in-game guide is bundled: hover any container item and **hold G**,
> or run `/sccguide`.

---

## Features

| Feature | Description |
|---|---|
| **Container as cell** | Chests, barrels, limited barrels and backpacks go straight into an ME Drive |
| **Item storage** | Slots and capacity follow the container exactly |
| **Fluid storage** | Backpack + Tank Upgrade (chests/barrels have no tank upgrade) |
| **Partition list** | 63 filter slots in the Cell Workbench, **no upgrade card required** |
| **AE2 cards** | Fuzzy Card, Inverter Card, Overflow Destruction Card — one of each |
| **Sophisticated upgrades** | Stack, Tank and Infinity upgrades |
| **Tooltip** | Slots / capacity / remaining / fluid / partition state / AE2 cards |
| **Content preview** | Hold Left Shift to show stored item icons and counts |
| **LED status** | Green / blue / orange / red, matching native AE2 cells |

---

## Requirements

| Mod | Version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.229+ |
| [Applied Energistics 2](https://modrinth.com/mod/ae2) | 19.2.20+ |
| [Sophisticated Storage](https://modrinth.com/mod/sophisticated-storage) | 1.6.24+ |
| [Sophisticated Backpacks](https://modrinth.com/mod/sophisticated-backpacks) | 3.26.23+ |

> **Sophisticated Core** is a required dependency of Sophisticated Storage and
> Sophisticated Backpacks, and will be pulled in automatically.
> **GuideME** is AE2's guidebook framework and ships with AE2.

---

## Installation

1. Install NeoForge 21.1.229 or newer
2. Drop the mods above plus `sophisticated_cells-x.x.x.jar` into your `mods/` folder
3. Launch the game

---

## Usage

### As a storage cell

Drag a container into any empty slot of an **ME Drive**. Items already inside
the container are kept.

### Configuration

Put the container into an **AE2 Cell Workbench**:

- **Upgrade area**: Sophisticated upgrades (stack / tank / infinity) plus 3 AE2 card slots
- **Partition area**: 63 filter slots — click with an item in hand to mark it

Take it out and put it back into the drive for changes to take effect.

### Partition behavior

| State | Behavior |
|---|---|
| Nothing marked | Everything can be stored |
| Items marked | **Only marked items/fluids can be inserted** |

> The partition list **only restricts insertion**. Extracting existing contents
> and network visibility are unaffected — same semantics as native AE2 cells.

---

## Building from source

Requires **JDK 21**. Dependencies are fetched automatically from Maven Central
and Modrinth Maven — no manual downloads.

```bash
git clone https://github.com/lulu-biggest/sophisticated-cells.git
cd sophisticated-cells
./gradlew build          # Windows: gradlew.bat build
```

Output: `build/libs/sophisticated_cells-<version>.jar`

> Dependency versions are pinned in `build.gradle` using **Modrinth version IDs**
> (e.g. `maven.modrinth:sophisticated-core:rgBL8ySN`). To bump a dependency,
> look up the new `id` via the
> [Modrinth API](https://api.modrinth.com/v2/project/sophisticated-core/version?game_versions=%5B%221.21.1%22%5D)
> and replace it. AE2 comes from Maven Central and uses plain version numbers.

### Running a dev environment

```bash
./gradlew runClient      # dev client
./gradlew runServer      # dev server
```

---

## Project layout

```
src/main/java/com/sophisticatedcells/
├── SophisticatedCells.java          # mod entrypoint
├── SophisticatedCellHandler.java    # AE2 cell handler registration
├── CellSummaryTicker.java           # periodic tooltip summary refresh
├── cell/
│   └── SophisticatedStorageCell.java  # core cell logic (I/O, partition, cards, LED)
├── client/
│   ├── CellTooltipHandler.java      # tooltip lines
│   └── ClientRegistryAccess.java
├── guide/                            # guidebook command & opener
├── mixin/                            # 5 mixins
├── upgrade/
│   ├── SophisticatedCellWorkbenchItem.java  # workbench adapter
│   └── SophisticatedUpgradeInventory.java   # composite upgrade inventory
└── util/
    ├── CellWrapperHelper.java        # container → Sophisticated wrapper
    └── CellSummaryHelper.java        # summary read/write

src/main/resources/assets/sophisticated_cells/
├── guideme_guides/guide.json         # guide declaration
└── guides/sophisticated_cells/guide/*.md  # guide pages
```

### Implementation notes

Several quirks of Sophisticated and AE2 had to be worked around:

| Problem | Solution |
|---|---|
| AE2's `StorageCells` picks a cell handler without calling `isCell` | Self-check inside `getCellInventory` so other mods' cells aren't hijacked |
| Item-form `StackStorageWrapper` rejects non-shulker containers | Mixin on `isAllowedInStorage` |
| Wrapper's `getStorageType()` always returns `irrelevant`, breaking count limits | Resolve the real type from the block and validate counts manually |
| Limited barrel base stack multiplier is lost in item form | Read it from `IStorageBlock` |
| Workbench only accepts AE2 upgrade cards | Mixin on `Upgrades.isUpgradeCardItem` |
| `Upgrades.getMaxInstallable` returns 0 for unregistered pairs | Register "container × three cards" associations at startup |
| Tooltip can't read server-side container contents | Server writes a summary into `CUSTOM_DATA`, client reads it |
| Unpacked chests show no content preview | Mixin on `WoodStorageBlockItem` to drop the packed requirement |

---

## Known limitations

1. **Tank Upgrade is backpack-only** — chests/barrels have no such upgrade in Sophisticated, so they cannot store fluids
2. **Filter/Void and similar upgrades are inactive in cell mode** — intentional, to avoid items being silently destroyed on the AE network
3. **Infinity Upgrade is exclusive** — a Sophisticated rule; it cannot be installed while other upgrades are present
4. **AE2 cards are not drawn as icons in the content preview** — the preview only renders Sophisticated's own upgrades; AE2 cards are listed in the tooltip text
5. **The partition list is lost when the container goes through a block** — after marking a partition in the Cell Workbench, placing the container in the world and breaking it again clears the list. The partition lives in an AE2 item component, which Sophisticated's block place/break flow does not carry over. Fuzzy mode and AE2 cards are affected the same way. **Avoid placing a configured container back into the world for now**

---

## License

This project is licensed under the [MIT License](LICENSE).

This mod **does not bundle** any third-party mod code or assets; dependencies are
resolved from public Maven repositories at build time. Sophisticated Storage,
Sophisticated Backpacks, Applied Energistics 2 and GuideME remain the property
of their respective authors.

---

## Changelog

See [CHANGELOG.md](CHANGELOG.md) (bilingual).

## Release process

See [docs/release-process.md](docs/release-process.md).

---

## Credits

- **P3pp3rF1y** — Sophisticated Storage / Backpacks / Core
- **Applied Energistics 2 team** — AE2 and its storage cell API
- **GuideME** — in-game guidebook framework
