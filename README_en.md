<img align="right" src="docs/sophisticated-cells-512.png" width="128" alt="Sophisticated-Cells">

# Sophisticated-Cells

**Minecraft 1.20.1 · Forge · Java 17**

[简体中文](README.md) · **English**

[Download](https://github.com/lulu-biggest/sophisticated-cells/releases) · [Changelog](CHANGELOG.md) · [Report an issue](https://github.com/lulu-biggest/sophisticated-cells/issues)

**Use Sophisticated backpacks, chests, and barrels as AE2 storage cells in an ME Drive.** You don't need a Storage Bus or a separate channel for each container.

Back from a mining trip with a backpack full of ore and tools? You can keep the backpack on the network or empty it for your next trip.

| Goal | What to do |
| --- | --- |
| Access the backpack from an ME Terminal | Put it in an **ME Drive**. Items stay in the backpack. When you take it out, the remaining contents go with it. |
| Empty the backpack | Set an **ME IO Port** to transfer from cells to the network, then insert the backpack. The items move into other network storage as space allows. |

## Supported containers

- **Sophisticated Storage**: Chests, barrels, and limited barrels. Limited barrels are a good fit for bulk materials like cobblestone and iron ingots.
- **Sophisticated Backpacks**: Backpacks of all tiers. Add a **Tank Upgrade** to store and retrieve fluids through the ME network.

You can mix these containers with regular AE2 cells in the same drive. Each container keeps its own slot count, stack limits, and upgrades. Shulker boxes and standalone tanks cannot be used as cells.

> Hover over a container to check occupied slots, remaining capacity, and fluid levels. Hold **Left Shift** to preview items and counts. Hold **G** or run `/sccguide` to open the in-game guide.

## Configuring a container

Put the container in an **AE2 Cell Workbench** to access all 63 partition slots. No upgrade card is required.

For example, mark only iron ingots to dedicate a barrel to iron. Any gold ingots already inside will still appear in the terminal, and you can take them out. The network just won't put more gold in that barrel. **Partitions only restrict insertion.** Leave the list empty to accept all types.

| Goal | Upgrade |
| --- | --- |
| Store more items per slot | Sophisticated Stack Upgrade |
| Match tools or armor by durability | AE2 Fuzzy Card |
| Reject the listed items and accept everything else | AE2 Inverter Card |
| Discard matching items that won't fit | AE2 Overflow Destruction Card. **Destroyed items cannot be recovered.** |

You can install one of each AE2 card. In cell mode, only Stack, Tank, and Infinity Upgrades from the Sophisticated mods take effect. Infinity cannot be combined with other Sophisticated upgrades. Filter and Void Upgrades do not affect network transfers.

## Handling containers

- **Stacked containers:** The ME Drive, Cell Workbench, ME Chest, and ME IO Port accept one container at a time. Each Shift-click fills only the first empty cell input slot.
- **Panel guide:** ME Drives and ME Chests show the container type and material tier on each panel. The in-game guide illustrates all 42 designs.
- **Placing and breaking:** Chests, barrels, and limited barrels retain their partition, fuzzy mode, and AE2 cards.
- **Double chests:** A configured chest can merge with an unconfigured one. When you split the pair, the settings stay with the original chest. Two configured chests won't merge automatically.

## Installation

This branch targets **Minecraft 1.20.1 with Forge 47.4.10 or a newer 47.x build**. Use Java 17. Do not mix it with the NeoForge 1.21.1 build.

| Required mod | Tested version |
| --- | --- |
| [Applied Energistics 2 (AE2)](https://modrinth.com/mod/ae2) | 15.4.12 |
| [Sophisticated Storage](https://modrinth.com/mod/sophisticated-storage) | 1.5.32.2285 |
| [Sophisticated Backpacks](https://modrinth.com/mod/sophisticated-backpacks) | 3.26.27.2293 |
| [Sophisticated Core](https://modrinth.com/mod/sophisticated-core) | 1.5.50.2543 |
| [GuideME](https://modrinth.com/mod/guideme) | 20.1.15 |

Place the Sophisticated-Cells JAR and the mods above in your instance's `mods/` folder. For multiplayer, install the mods on both the client and the server.

<details>
<summary>Building from source</summary>

Install JDK 17 and JDK 21. Use JDK 21 for Gradle and Java 17 for Minecraft and the mod. Run `./gradlew build` from the project root (Windows PowerShell: `.\gradlew.bat build`). The JAR is written to `build/libs/`. Use the `runClient` or `runServer` task to launch a development instance.

Isolated checks (not packaged in the mod JAR):

```sh
./gradlew -I gametest/check.gradle runScCheck
./gradlew -I gametest/client.gradle runScClient
```

</details>

## License and credits

Licensed under the [MIT License](LICENSE). Thanks to P3pp3rF1y for the Sophisticated mods, the Applied Energistics 2 team for the storage cell API, and GuideME for the in-game guide framework.