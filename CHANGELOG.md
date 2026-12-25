# 更新日志

本文件记录本模组的所有重要变更。

格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，
版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

---

## [1.0.5 · Forge 1.20.1] - 2026-12-25

- 适配 Minecraft 1.20.1、Forge 47.4.10 和 Java 17。保留精妙容器存取、工作台分区和升级、单件拆入、双箱配置、面板显示与游戏内指南。使用独立 NBT 标签保存 AE2 配置。
- Ported to Minecraft 1.20.1, Forge 47.4.10 and Java 17. Includes ME storage, partitioning, upgrades, single-container insertion, double-chest handling, drive panels and the in-game guide. AE2 settings use a dedicated NBT tag.

## [1.0.5 · NeoForge 1.21.1] - 2026-12-25

### 性能优化 / Performance

- **ME 网络读写算法优化**：精妙箱子、木桶和背包作为元件时，按物品种类记录所在槽位。网络查询库存、模拟存取或查找可合并的物品时，不再反复扫描整个普通物品库存。

  **ME network I/O:** Sophisticated chests, barrels and backpacks now track which slots hold each item type. Network queries, simulated transfers and stack merging no longer need to scan every slot repeatedly in standard inventories.

- **批量搬运**：一次存取涉及多个普通槽位时，合并写入并统一保存。ME IO 端口连续处理同一个箱子或木桶时，复用已打开的库存，减少重复加载。

  **Bulk transfers:** Changes to multiple standard slots are written and saved together. The ME IO Port reuses the open inventory while processing the same chest or barrel across ticks.

- **容量和状态灯**：只重新统计发生变化的物品槽位。悬浮提示和驱动器状态灯复用这些统计结果，保持原有刷新频率。

  **Capacity and status lights:** Only changed item slots are recounted. Tooltips and ME Drive status lights reuse these totals without reducing the refresh rate.

---

## [1.0.4] - 2026-12-23

### 变更 / Changed

- **指南优化**：重写中英文游戏指南，共 8 章。将鼠标移到精妙容器上，按住 **G** 就能从首页开始阅读。新增用箱子搭建第一套 ME 存储、迁移已有仓库、用 IO 端口卸货等实用示例，以及完整的面板图鉴。

  **Guide improvements:** The eight-chapter in-game guide has been rewritten in English and Chinese. Hover over a Sophisticated container and hold **G** to open the first page. Learn how to use a chest as your first storage cell, migrate an existing storage room, unload a backpack with an IO Port, and identify every panel.

- **材质更新**：ME 驱动器和 ME 箱子现在会显示 42 款精妙容器专属面板。看两侧包边辨认材质，看中间图案区分箱子、木桶和背包。限类木桶的刻度表示槽位数，左下角保留 AE2 状态灯。

  **Texture update:** ME Drives and ME Chests now display 42 distinct panels for Sophisticated containers. The trim shows the material tier, the center identifies the container, and the marks on limited barrels indicate their slot count. The AE2 status light remains visible at the lower left.

- **溢出销毁卡**：没有空物品槽时，即使未设置分区，送来的新种类物品也会被销毁。白名单或黑名单拒收的物品不会被销毁。**销毁后无法取回，建议更新前检查装有此卡的容器。**

  **Overflow Destruction Card:** When no item slots are free, incoming items of a new type are now destroyed even if the partition list is empty. Items rejected by a whitelist or blacklist are not destroyed. **Destruction is permanent. Check containers fitted with this card before updating.**

### 修复 / Fixed

- **ME 驱动器**：修复整叠箱子和木桶必须手动拆分才能放入的问题。左键、右键、数字键或 Shift 点击每次放入一个。Shift 点击会跳过已占用的槽位，驱动器满时物品留在原处。

  **ME Drive:** Stacked chests and barrels no longer need to be split by hand. Left-click, right-click, a hotbar key, or Shift-click to insert one at a time. Shift-click skips occupied slots and leaves the stack untouched if the drive is full.

---

## [1.0.3] - 2026-12-17

### 修复 / Fixed

- 修复堆叠容器在元件工作台中复制升级卡的问题。只有单件容器可以编辑配置、装卸升级或作为元件读写。

  Fixed an upgrade duplication bug in the Cell Workbench. Only a single container can be configured, upgraded, or used as a storage cell.

- 精妙箱子、木桶和限类木桶放置后再挖回，会保留 AE2 分区、模糊模式和升级卡。

  Sophisticated chests, barrels, and limited barrels now retain their AE2 partition, fuzzy mode, and upgrade cards when placed and broken.

- 修复查看提示、模拟存入或放入工作台后普通空箱桶无法堆叠的问题。新版本中作为元件使用的普通箱桶清空后，可再次与同配置的空箱桶堆叠。不会清除背包、打包箱、双箱、链接存储或带升级及特殊设置的库存身份。

  Viewing a tooltip, simulating an insertion, or using the workbench no longer prevents empty chests and barrels from stacking. Plain containers initialized as cells in this release can stack with matching empty ones again after being emptied. Backpacks, packed or double chests, linked storage, and containers with upgrades or special settings retain their storage identity.

- 修复 IO 端口连续转移后，背包和箱桶提示仍显示旧数量的问题。已用槽位、物品数量和流体量以服务端最终库存为准，清空后不再显示上一次 Shift 预览的物品。

  Fixed stale backpack, chest, and barrel tooltips after IO Port transfers. Used slots, item counts, and fluid amounts now reflect the final server inventory. Shift previews no longer show old items after the container is emptied.

### 变更 / Changed

- 元件工作台、ME 箱子和 IO 端口支持从整叠容器中用左键、右键、数字键或 Shift 点击放入一件。每次 Shift 点击只填入第一个空的元件输入槽，满槽时不移动；不改变普通物品的堆叠上限。

  Left-click, right-click, a hotbar key, or Shift-click to insert one container from a stack into the Cell Workbench, ME Chest, or IO Port. Each Shift-click fills only the first free cell input. If all inputs are occupied, nothing moves. Normal stack limits are unchanged.

- 双箱允许仅一侧带 AE2 配置。拆开时配置跟随原箱，整箱打包时只保留一份。两侧都已有配置时不会合并。

  Two chests can merge if at most one has AE2 settings. When split, the settings stay with the original chest. Packing the pair preserves a single copy. Two configured chests stay separate.

- “剩余可存”现在按总容量减去已存数量计算，包含未满槽位的剩余空间。

  Remaining capacity now includes space in partially filled slots: total capacity minus items stored.

---

## [1.0.2] - 2026-12-04

### 修复 / Fixed

- **下界合金背包只能装一张 AE2 升级卡 / Netherite backpack could only take one AE2 card**
  AE2 的元件工作台硬编码只显示 8 个升级槽位。原先精妙升级槽排在前面，下界合金背包的
  7 个精妙槽会把 3 个 AE2 卡槽挤到 7/8/9 号，只有第 7 号可见，结果只能装 1 张卡。
  现已把 AE2 卡槽前置，3 张卡始终可见。

  AE2's Cell Workbench hard-codes only 8 upgrade slots. With Sophisticated slots first, a
  netherite backpack's 7 native slots pushed the 3 AE2 card slots to indices 7/8/9, so only the
  first was visible and just one card could be installed. The AE2 card slots are now placed first,
  keeping all three visible on every container.

### 新增 / Added

- **悬浮提示支持英文 / Tooltip localization**
  槽位、容量、剩余可存、流体槽位、流体容量这几行原先硬编码中文，
  现改为语言键，跟随游戏语言自动切换中英文。

  The slots, capacity, remaining, fluid slots and fluid amount lines used to be hardcoded
  Chinese; they now use language keys and follow the game language automatically.

- **指南书支持英文 / Guide localization**
  新增 8 页英文指南（`_en_us`），包含简介、可用容器、快速上手、存储能力、升级系统、
  白名单与 AE2 卡、界面说明、常见问题。切换游戏语言时指南内容随之切换。

  Added an 8-page English guide (`_en_us`) covering overview, available containers, getting
  started, capacity, upgrades, partition list & AE2 cards, interface and FAQ. The guide follows
  the game language.

- **指南名与命令提示本地化 / Localized guide name and command messages**
  指南的显示名、说明文字，以及 `/sccguide` 的两条错误提示都改为语言键。

  The guide's display name, tooltip text and the two `/sccguide` error messages now use
  language keys.

### 指南 / Guide

- 常见问题新增一条：「把容器放到世界里再破坏，配置会丢吗」
  与原有的「容器拿出来后配置会丢吗」并列，说明「驱动器出入」与「方块往返」的区别。

  Added an FAQ entry: "Is configuration lost if I place the container in the world and break it
  again?", placed next to the existing "Will configuration be lost when I take the container out?"
  to explain the difference between drive round-trips and block round-trips.

---

## [1.0.1] - 2026-12-04

### 修复 / Fixed

- **Omega 堆叠升级导致物品丢失**
  装 Omega 后经 IO 端口存入时，每种物品只存入 1 个，其余被吞掉。原因是判断「无限升级」时
  用了「槽位上限 ≥ Integer.MAX_VALUE」，而 Omega 的倍率本身就是 `2147483647`，被误判成
  无限升级。现改为检查升级仓库里是否真的装了无限升级物品。该修复同时覆盖箱子、木桶与背包，
  并顺带修正了装 Omega 时指示灯恒为绿色的问题。

  **Omega stack upgrade caused item loss**
  With Omega installed, inserting via an IO Port stored only 1 of each item type and silently
  dropped the rest. The "infinite upgrade" check relied on "slot limit >= Integer.MAX_VALUE",
  but Omega's multiplier is `2147483647` itself, so it was mistaken for an infinity upgrade.
  The check now inspects the upgrade inventory for an actual infinity upgrade item. The fix
  covers chests, barrels and backpacks, and also corrects the LED staying green with Omega.

- **指南书「已分区」文案与实际不符 / Guide "partitioned" text did not match the game**
  AE2 中文本地化实际为「白名单匹配 / 黑名单模式 / 模糊匹配 / 精确匹配」，指南里误写成
  「包含 / 排除 / 精确 / 模糊」。

  AE2's actual strings are "whitelist match / blacklist mode / fuzzy match / precise match",
  while the guide incorrectly used "included / excluded / precise / fuzzy".

### 变更 / Changed

- **放宽依赖版本要求，兼容更多整合包 / Relaxed dependency versions for modpack compatibility**
  - Applied Energistics 2 `19.2.18+`（原 19.2.20+ / was 19.2.20+）
  - Sophisticated Storage `1.6.16+`（原 1.6.24+ / was 1.6.24+）
  - Sophisticated Backpacks `3.26.20+`（原 3.26.23+ / was 3.26.23+）

- 精妙存储 1.6.16 缺少 `StackStorageWrapper.fromStackForPreview`，改用反射探测并回退到
  `fromStack`，避免旧版本上抛 `NoSuchMethodError`。

  Sophisticated Storage 1.6.16 lacks `StackStorageWrapper.fromStackForPreview`; the mod now
  probes it reflectively and falls back to `fromStack`, avoiding `NoSuchMethodError` on older builds.

### 已知限制 / Known Limitations

- 储罐升级仅背包可用（精妙本体中箱子/木桶没有该升级）
  Tank Upgrade is backpack-only (chests/barrels have no such upgrade in Sophisticated)
- 过滤器、虚空、压缩等升级在元件模式下不生效（刻意设计，避免 AE 网络中物品被静默销毁）
  Filter/Void/Compacting and similar upgrades are inactive in cell mode (intentional)
- 无限升级是独占的（精妙本体规则）
  Infinity Upgrade is exclusive (a Sophisticated rule)
- AE2 卡在内容预览中不显示为图标，改在悬浮提示文本中列出
  AE2 cards are not drawn as icons in the content preview; they are listed in the tooltip text
- **白名单（分区）在方块往返后丢失**
  在元件工作台标记白名单后，把容器放到世界里再破坏拾取，白名单会丢失。原因是白名单存放在
  AE2 的物品组件中，而精妙的方块放置/破坏流程不搬运该组件。模糊模式与 AE2 升级卡存在同样
  问题。计划在后续版本修复。

  **The partition list is lost when the container goes through a block**
  After marking a partition in the Cell Workbench, placing the container in the world and breaking
  it again clears the list. The partition lives in an AE2 item component, which Sophisticated's
  block place/break flow does not carry over. Fuzzy mode and AE2 cards are affected the same way.
  Planned for a future release.

---

## [1.0.0] - 2026-12-03

首个正式版本。

### 新增

#### 存储元件
- 精妙存储的**箱子**、**木桶**、**限类木桶**、**精妙背包** 可直接放进 ME 驱动器作为存储元件使用
- 容器原有物品完整保留，无需清空
- 容量与槽位完全跟随容器本体（含限类木桶的基础堆叠倍率、堆叠升级倍率）
- 支持物品与流体双存储（流体需背包 + 储罐升级）

#### 白名单
- 元件工作台内提供 **63 个白名单槽位**，**无需安装任何升级卡**
- 支持手持物品点击标记
- 语义与 AE2 原生分区一致：**只限制存入**，不影响取出与网络可见性

#### AE2 升级卡
- **模糊卡**：白名单从精确匹配变为按耐久百分比匹配（99% / 75% / 50% / 25%）
- **反向卡**：白名单反转为黑名单
- **溢出销毁卡**：符合白名单但装不下时销毁多余部分
- 3 个卡槽，任意槽可装任意卡，同种卡限 1 张

#### 精妙升级
- **堆叠升级**：提升单槽位上限，扩大总容量
- **储罐升级**：让背包获得流体存储能力
- **无限升级**：容器内物品数量变为无限
- 数量限制与精妙本体完全一致；箱子与背包的升级严格区分

#### 界面
- **悬浮提示**：槽位 / 容量 / 剩余可存 / 流体槽位 / 流体容量 / 分区状态 / 已装 AE2 卡
- **内容预览**：按住左 Shift 显示已存物品图标与数量（最多 20 种）
- **驱动器指示灯**：与 AE2 原生元件一致的绿 / 蓝 / 橙 / 红四色状态；装无限升级时恒绿

#### 指南书
- 内置 8 页 GuideME 指南：简介、可用容器、快速上手、存储能力、升级系统、白名单与升级卡、界面说明、常见问题
- 悬停任意容器物品 **按住 G** 打开
- 命令 `/sccguide` 可直接打开，支持指定页面

### 已知限制

- 储罐升级仅背包可用（精妙本体中箱子/木桶没有该升级）
- 过滤器、虚空、压缩等升级在元件模式下不生效（刻意设计，避免 AE 网络中物品被静默销毁）
- 无限升级是独占的（精妙本体规则）
- AE2 卡在内容预览中不显示为图标，改在悬浮提示文本中列出

### 技术说明

- 依赖通过 Maven Central 与 Modrinth Maven 获取，仓库不包含任何第三方 jar
- 兼容 Minecraft 1.21.1 / NeoForge 21.1.229+

---

[1.0.5]: https://github.com/lulu-biggest/sophisticated-cells/releases/tag/v1.0.5
[1.0.4]: https://github.com/lulu-biggest/sophisticated-cells/releases/tag/v1.0.4
[1.0.3]: https://github.com/lulu-biggest/sophisticated-cells/releases/tag/v1.0.3
[1.0.0]: https://github.com/lulu-biggest/sophisticated-cells/releases/tag/v1.0.0