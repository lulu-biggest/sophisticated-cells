<img align="right" src="docs/sophisticated-cells-512.png" width="128" alt="精妙元件">

# 精妙元件 · Sophisticated-Cells

**Minecraft 1.20.1 · Forge · Java 17**

**简体中文** · [English](README_en.md)

[下载模组](https://github.com/lulu-biggest/sophisticated-cells/releases) · [更新日志](CHANGELOG.md) · [反馈问题](https://github.com/lulu-biggest/sophisticated-cells/issues)

**把精妙背包、箱子或木桶直接插进 ME 驱动器，当作 AE2 存储元件使用。** 不用接存储总线，也不用为每个容器额外占用频道。

挖矿回来，背包里装满了矿石和工具。想直接在终端里用这些材料，还是想腾空背包再下矿？

| 你想做什么 | 怎么做 |
| --- | --- |
| 直接从终端存取 | 把背包放进 **ME 驱动器**。物品仍存在背包里，取出背包就能带走剩下的物品。 |
| 把背包腾空 | 将 **ME IO 端口** 设为从元件导入网络，再放入背包。网络有足够的可用空间时，物品就会转入其他存储。 |

## 哪些容器能用？

- **精妙存储**：箱子、木桶、限类木桶。限类木桶适合集中存放圆石、铁锭等数量多、种类少的材料。
- **精妙背包**：各等级背包。装上**储罐升级**后，还能通过 ME 网络存取流体。

同一台驱动器可以混用这些容器和 AE2 原生元件。每个容器能装多少，取决于它自己的槽位、堆叠上限和升级。潜影盒和储罐方块不能作为元件使用。

> 鼠标悬停在容器物品上即可查看已用槽位、剩余容量和流体量。按住 **左 Shift** 预览物品和数量，按住 **G** 打开游戏内指南，也可以输入 `/sccguide`。

## 给容器分配用途

把容器放进 **AE2 元件工作台**，就能使用 63 个分区标记槽，不用先装升级卡。

例如，想让一个木桶专收铁锭，只需在分区栏里标记铁锭。桶里原有的金锭仍能在终端看到、取出，但网络不会再往这个桶里放金锭。**白名单只限制存入**，留空时不限制种类。

| 需要的效果 | 使用的升级 |
| --- | --- |
| 让每个槽位装得更多 | 精妙堆叠升级 |
| 按耐久度匹配工具或装备 | AE2 模糊卡 |
| 拒收标记的物品，接受其他物品 | AE2 反向卡 |
| 容器满后丢弃符合分区规则的溢出物品 | AE2 溢出销毁卡。**被销毁的物品无法取回。** |

三种 AE2 卡各限一张。容器作为元件时，精妙系列只有堆叠、储罐和无限升级生效。无限升级不能与其他精妙升级共用，过滤器、虚空等升级不参与网络存取。

## 使用细节

- **从整叠中放入单件**：ME 驱动器、元件工作台、ME 箱子和 ME IO 端口每次只接收一个容器，无需手动拆分。Shift 点击只填入第一个空的元件输入槽。
- **辨认面板**：ME 驱动器和 ME 箱子的面板会显示容器类型和材质等级。游戏内指南收录了全部 42 款面板。
- **放置再挖回**：箱子、木桶和限类木桶会保留白名单、模糊模式和 AE2 升级卡。
- **合并双箱**：只有一侧带配置时可以合并，拆开后配置仍跟着原来的箱子。两侧都有配置时不会自动合并。

## 安装

本分支仅适用于 **Minecraft 1.20.1 + Forge 47.4.10 或更高的 47.x 版本**。请使用 Java 17，勿与 NeoForge 1.21.1 版混装。

| 必需模组 | 测试版本 |
| --- | --- |
| [应用能源 2（AE2）](https://modrinth.com/mod/ae2) | 15.4.12 |
| [精妙存储（Sophisticated Storage）](https://modrinth.com/mod/sophisticated-storage) | 1.5.32.2285 |
| [精妙背包（Sophisticated Backpacks）](https://modrinth.com/mod/sophisticated-backpacks) | 3.26.27.2293 |
| [精妙核心（Sophisticated Core）](https://modrinth.com/mod/sophisticated-core) | 1.5.50.2543 |
| [GuideME](https://modrinth.com/mod/guideme) | 20.1.15 |

将精妙元件的 JAR 文件和上表中的模组放入游戏实例的 `mods/` 目录。多人游戏需要在客户端和服务端都安装。

<details>
<summary>从源码构建</summary>

安装 JDK 17 和 JDK 21。使用 JDK 21 启动 Gradle，游戏及模组使用 Java 17。在项目根目录运行 `./gradlew build`（Windows PowerShell：`.\gradlew.bat build`）。生成的 JAR 位于 `build/libs/`。运行 `runClient` 或 `runServer` 任务可启动开发环境。

独立回归测试（不进入正式 JAR）:

```sh
./gradlew -I gametest/check.gradle runScCheck
./gradlew -I gametest/client.gradle runScClient
```

</details>

## 许可与致谢

本项目采用 [MIT 许可证](LICENSE)。感谢 P3pp3rF1y 开发的精妙系列模组、应用能源 2 团队提供的存储元件 API，以及 GuideME 提供的游戏内指南框架。