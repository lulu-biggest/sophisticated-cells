# Sophisticated-Cells

**简体中文** | [English](README_en.md)

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-green)](https://www.minecraft.net/)
[![NeoForge](https://img.shields.io/badge/NeoForge-21.1.229+-orange)](https://neoforged.net/)
[![License](https://img.shields.io/badge/License-MIT-blue)](LICENSE)

让 **精妙存储**（Sophisticated Storage）与 **精妙背包**（Sophisticated Backpacks）的箱子、木桶和背包，
直接作为 **AE2 存储元件** 插进 ME 驱动器使用。

不需要存储总线，不占用额外频道，容量与升级行为跟随容器本身。

> 📖 游戏内自带完整指南：悬停任意容器物品 **按住 G** 打开，或使用命令 `/sccguide`。

---

## 功能概览

| 功能 | 说明 |
|---|---|
| **容器即元件** | 箱子、木桶、限类木桶、背包直接放进 ME 驱动器 |
| **物品存储** | 槽位与容量完全跟随容器本体 |
| **流体存储** | 背包 + 储罐升级（箱子/木桶本体无储罐升级） |
| **白名单** | 元件工作台内 63 个标记槽位，**无需升级卡** |
| **AE2 升级卡** | 模糊卡、反向卡、溢出销毁卡，各限 1 张 |
| **精妙升级** | 堆叠升级、储罐升级、无限升级 |
| **悬浮提示** | 槽位 / 容量 / 剩余可存 / 流体 / 分区状态 / AE2 卡 |
| **内容预览** | 按住左 Shift 显示已存物品图标与数量 |
| **指示灯** | 与 AE2 原生元件一致的绿/蓝/橙/红四色状态 |

---

## 环境要求

| 项目 | 版本 |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.229+ |
| [应用能源2 (AE2)](https://modrinth.com/mod/ae2) | 19.2.20+ |
| [精妙存储 (Sophisticated Storage)](https://modrinth.com/mod/sophisticated-storage) | 1.6.24+ |
| [精妙背包 (Sophisticated Backpacks)](https://modrinth.com/mod/sophisticated-backpacks) | 3.26.23+ |

> **精妙核心 (Sophisticated Core)** 是「精妙存储」与「精妙背包」的必需前置，安装上述两者时会自动带入。
> **GuideME** 是 AE2 的指南书框架，同样会随 AE2 一起安装。

---

## 安装

1. 安装 NeoForge 21.1.229 或更高版本
2. 把上述前置模组与 `sophisticated_cells-x.x.x.jar` 一起放入 `mods/` 目录
3. 启动游戏

---

## 使用

### 作为存储元件

把容器物品拖进 **ME 驱动器** 的任意空槽即可，容器内原有物品会保留。

### 配置

把容器放进 **AE2 元件工作台**：

- **升级区**：安装精妙升级（堆叠/储罐/无限）+ 3 个 AE2 卡槽
- **白名单区**：63 个标记槽，手持物品点击即可标记

配置完成后取出，放回驱动器生效。

### 白名单行为

| 状态 | 行为 |
|---|---|
| 未标记 | 全部可存 |
| 已标记 | **只接受被标记的物品/流体存入** |

> 白名单**只限制存入**，不影响已存物品的取出与网络显示——与 AE2 原生分区语义一致。

---

## 从源码构建

需要 **JDK 21**。依赖自动从 Maven Central 与 Modrinth Maven 拉取，无需手动下载。

```bash
git clone https://github.com/lulu-biggest/sophisticated-cells.git
cd sophisticated-cells
./gradlew build          # Windows: gradlew.bat build
```

产物：`build/libs/sophisticated_cells-<version>.jar`

> 依赖版本在 `build.gradle` 中以 **Modrinth 版本 ID** 固定（如 `maven.modrinth:sophisticated-core:rgBL8ySN`）。
> 升级依赖时，可到 [Modrinth API](https://api.modrinth.com/v2/project/sophisticated-core/version?game_versions=%5B%221.21.1%22%5D)
> 查询新版 `id` 后替换。AE2 走 Maven Central，直接用版本号。

### 开发环境运行

```bash
./gradlew runClient      # 启动开发客户端
./gradlew runServer      # 启动开发服务端
```

---

## 项目结构

```
src/main/java/com/sophisticatedcells/
├── SophisticatedCells.java          # 模组入口
├── SophisticatedCellHandler.java    # AE2 元件注册
├── CellSummaryTicker.java           # 悬浮汇总定时刷新
├── cell/
│   └── SophisticatedStorageCell.java  # 元件核心实现（存取/白名单/卡/状态灯）
├── client/
│   ├── CellTooltipHandler.java      # 悬浮提示
│   └── ClientRegistryAccess.java
├── guide/                            # 指南书命令与打开逻辑
├── mixin/                            # 5 个 Mixin
├── upgrade/
│   ├── SophisticatedCellWorkbenchItem.java  # 工作台适配
│   └── SophisticatedUpgradeInventory.java   # 复合升级仓库
└── util/
    ├── CellWrapperHelper.java        # 容器 → 精妙包装器
    └── CellSummaryHelper.java        # 内容汇总读写

src/main/resources/assets/sophisticated_cells/
├── guideme_guides/guide.json         # 指南声明
└── guides/sophisticated_cells/guide/*.md  # 指南页面
```

### 实现要点

本模组需要绕过精妙与 AE2 的若干限制，关键点：

| 问题 | 解法 |
|---|---|
| AE2 的 `StorageCells` 不调用 `isCell` 就直接取库存 | `getCellInventory` 内自查，避免抢占其它模组元件 |
| 物品态 `StackStorageWrapper` 拒绝非潜影盒容器 | Mixin `isAllowedInStorage` |
| 包装器 `getStorageType()` 恒返回 `irrelevant`，数量限制失效 | 按方块还原真实类型并自行校验 |
| 限类木桶基础堆叠倍率在物品态丢失 | 从 `IStorageBlock` 读取 |
| 工作台只认 AE2 升级卡 | Mixin `Upgrades.isUpgradeCardItem` |
| `Upgrades.getMaxInstallable` 对未注册组合返回 0 | 启动时注册「容器 × 三张卡」关联 |
| 悬浮提示读不到服务端容器内容 | 服务端写入 `CUSTOM_DATA` 汇总，客户端读取 |
| 未打包箱子不显示内容预览 | Mixin `WoodStorageBlockItem` 去掉 packed 限制 |

---

## 已知限制

1. **储罐升级仅背包可用** —— 精妙本体中箱子/木桶没有该升级，故不能存流体
2. **过滤器/虚空等升级在元件模式下不生效** —— 有意设计，避免 AE 网络中物品被静默销毁
3. **无限升级是独占的** —— 精妙本体规则，容器内有其它升级时无法装入
4. **AE2 卡在内容预览中不显示为图标** —— 精妙的内容预览只绘制自己的升级，AE2 卡在悬浮提示文本中列出
5. **白名单在方块往返后丢失** —— 在元件工作台标记白名单后，把容器放到世界中再破坏拾取，白名单会丢失。
   原因是白名单存放在 AE2 的物品组件里，而精妙的方块放置/破坏流程不搬运该组件。
   模糊模式与 AE2 升级卡存在同样问题。**目前请避免在配置好白名单后把容器放回世界**

---

## 许可证

本项目采用 [MIT 许可证](LICENSE)。

本模组**不包含**任何第三方模组的代码或资源，构建时通过 Maven 从公开仓库获取依赖。
「Sophisticated Storage」「Sophisticated Backpacks」「Applied Energistics 2」「GuideME」
的版权归各自作者所有。

---

## 更新日志

见 [CHANGELOG.md](CHANGELOG.md)（中英双语）。

## 发布流程

见 [docs/release-process.md](docs/release-process.md)。

---

## 致谢

- **P3pp3rF1y** —— Sophisticated Storage / Backpacks / Core
- **Applied Energistics 2 团队** —— AE2 及其存储元件 API
- **GuideME** —— 游戏内指南书框架
