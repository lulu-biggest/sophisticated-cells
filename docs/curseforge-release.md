# CurseForge 发布材料

本文件汇总上架 CurseForge 所需的全部信息，直接复制粘贴即可。

> ⚠️ **CurseForge 强制要求项目标题与描述使用英文**，不接受纯中文内容。
> 项目上传后由人工审核，语言不合规会被拒。

---

## 一、创建项目

打开 **https://authors.curseforge.com/#/projects/create/choose-game**

### 第一步：选择游戏与类型

| 字段 | 选 |
|---|---|
| **Game** | `Minecraft` |
| **Project type** | `Mods` |

### 第二步：填写基本信息

| 字段 | 填写内容 | 说明 |
|---|---|---|
| **Name** | `Sophisticated-Cells` | ⚠️ 必须全局唯一，被占用需改名 |
| **Summary** | `Use Sophisticated Storage chests, barrels and backpacks directly as AE2 storage cells inside ME Drives — no Storage Bus needed.` | 英文，一句话说明 |
| **Game Version** | `1.21.1` | |
| **Mod Loader** | `NeoForge` | |
| **Category** | `Storage`（主要）、`Technology` | 最多可选多个 |
| **License** | `MIT License` | 与仓库 LICENSE 一致 |

> **如果 `Sophisticated-Cells` 名称被占用**，可用备选：
> - `Sophisticated-Cells (AE2)`
> - `Sophisticated Cells for AE2`

### 第三步：Description（正文）

CurseForge 的编辑器支持 Markdown（有工具栏）。粘贴以下**纯英文**内容：

```markdown
# Sophisticated-Cells

**Use Sophisticated Storage chests and barrels, plus backpacks from Sophisticated Backpacks, directly as AE2 storage cells inside ME Drives.**

No Storage Bus needed, no extra channel consumed, and capacity follows the container itself.

A full in-game guide is bundled — hover any container item and **hold G**, or run `/sccguide`.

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

- **No Storage Bus needed** — no extra channel consumed
- **Keeps container contents** — inserting into a drive never clears the container
- **Native AE2 semantics** — the partition list only restricts insertion
- **Full in-game guide** — 8 pages, openable with G

---

## Requirements

| Mod | Version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.229+ |
| Applied Energistics 2 | 19.2.20+ |
| Sophisticated Storage | 1.6.24+ |
| Sophisticated Backpacks | 3.26.23+ |

Sophisticated Core and GuideME are pulled in automatically by the mods above.

---

## Usage

1. Drag a container into any empty slot of an **ME Drive**
2. To configure a partition list or upgrades, put the container into an **AE2 Cell Workbench**
3. Take it out and put it back into the drive for changes to take effect

### Partition behavior

| State | Behavior |
|---|---|
| Nothing marked | Everything can be stored |
| Items marked | **Only marked items/fluids can be inserted** |

The partition list **only restricts insertion**. Extracting existing contents and network visibility are unaffected.

---

## Known Limitations

1. **Tank Upgrade is backpack-only** — chests/barrels have no such upgrade in Sophisticated, so they cannot store fluids
2. **Filter/Void and similar upgrades are inactive in cell mode** — intentional, to avoid items being silently destroyed on the AE network
3. **Infinity Upgrade is exclusive** — a Sophisticated rule; it cannot be installed while other upgrades are present
4. **AE2 cards are not drawn as icons in the content preview** — they are listed in the tooltip text instead
5. **The partition list is lost when the container goes through a block** — placing a configured container in the world and breaking it again clears the list. The partition lives in an AE2 item component that Sophisticated's block place/break flow does not carry over; fuzzy mode and AE2 cards are affected too

---

## Technical

- Dependencies are resolved from Maven at build time — no third-party jars are bundled
- 5 mixins bridge the API gaps between Sophisticated and AE2
- Partition lists and infinity-slot checks are cached; summary writes are throttled per tick

---

## License

MIT License. See the source repository for the full text.

Sophisticated Storage / Backpacks / Core, Applied Energistics 2 and GuideME remain the property of their respective authors.

---

## Credits

- **P3pp3rF1y** — Sophisticated Storage / Backpacks / Core
- **Applied Energistics 2 team** — AE2 and its storage cell API
- **GuideME** — in-game guidebook framework

---

## Links

- Source: https://github.com/lulu-biggest/sophisticated-cells
- Issues: https://github.com/lulu-biggest/sophisticated-cells/issues
- Changelog: https://github.com/lulu-biggest/sophisticated-cells/blob/main/CHANGELOG.md
```

---

## 二、上传文件

项目创建后进入 **Files → Upload File**。

| 字段 | 填写内容 |
|---|---|
| **File** | `sophisticated_cells-1.0.0.jar`（175 KB） |
| **Display Name** | `Sophisticated-Cells 1.0.0` |
| **Release Type** | `Release` |
| **Game Version** | `1.21.1` |
| **Mod Loader** | `NeoForge` |

### Changelog（英文）

```markdown
First stable release.

### Added
- Sophisticated Storage chests, barrels and limited barrels, plus Sophisticated Backpacks backpacks, can be placed directly into an ME Drive as storage cells
- Container contents are preserved — no need to empty them first
- Slot count and capacity follow the container exactly, including limited barrel base stack multipliers and stack upgrade multipliers
- Item and fluid storage (fluids require a backpack with a Tank Upgrade)

### Partition list
- 63 filter slots in the Cell Workbench, **no upgrade card required**
- Mark by clicking with an item in hand
- Semantics match native AE2 cells: insertion only

### AE2 cards
- **Fuzzy Card** — matches by durability percentage (99% / 75% / 50% / 25%)
- **Inverter Card** — flips the partition list into a blacklist
- **Overflow Destruction Card** — voids the excess when full

### Sophisticated upgrades
- **Stack Upgrade**, **Tank Upgrade**, **Infinity Upgrade**
- Installation limits match Sophisticated exactly

### Interface
- Tooltip: slots / capacity / remaining / fluid / partition state / AE2 cards
- Content preview: hold Left Shift to show item icons and counts
- Drive LED: green / blue / orange / red; always green with an Infinity Upgrade

### Guide
- 8-page GuideME guide bundled, openable with G or `/sccguide`

### Known limitations
- Tank Upgrade is backpack-only
- Filter/Void and similar upgrades are inactive in cell mode (intentional)
- Infinity Upgrade is exclusive
- AE2 cards are not drawn as icons in the content preview
```

### 文件从哪来

三个来源内容一致：

1. **GitHub Release 下载**（推荐）
   https://github.com/lulu-biggest/sophisticated-cells/releases/tag/v1.0.0

2. **本地构建产物**
   `build/libs/sophisticated_cells-1.0.0.jar`

3. **本地游戏目录**
   `D:\pcl\.minecraft\versions\1.21.1-NeoForge_21.1.267\mods\sophisticated_cells-1.0.0.jar`

---

## 三、依赖关系（Relations）

在文件上传页下方找 **Relations** 区块，点击添加。

只填 **3 个**（与 Modrinth 一致）：

| 模组 | 关系类型 |
|---|---|
| Applied Energistics 2 | **Required Dependency** |
| Sophisticated Storage | **Required Dependency** |
| Sophisticated Backpacks | **Required Dependency** |

### 为什么不填 Sophisticated Core 和 GuideME

这两个是**传递依赖**，会被自动带入：

| 模组 | 谁声明它为必需 |
|---|---|
| Sophisticated Core | 精妙存储 + 精妙背包都声明 |
| GuideME | AE2 声明 |

本模组的 `neoforge.mods.toml` 也只声明了上面 3 个，保持一致。

### 怎么查依赖的数字 ID

CurseForge 的依赖需要填**数字项目 ID**。获取方式：

1. 在 CurseForge 搜索目标模组，进入项目页
2. 看页面右侧信息栏的 **「Project ID」**
3. 或从 URL 反查：项目页的 `files/` 后面的数字是文件 ID，`Project ID` 需看侧栏

**参考值**（请自行核对，可能有误）：

| 模组 | 可能 ID |
|---|---|
| Applied Energistics 2 | `223794` |
| Sophisticated Storage | `1312375` |
| Sophisticated Backpacks | `1071148` |

> 在 Relations 里直接**搜索模组名**通常更简单，会自动填入 ID。

---

## 四、获取 API Token（自动发布用）

若想让 GitHub Actions 自动发 CurseForge，需要 API Token。

1. 打开 **https://console.curseforge.com/**
2. 用 CurseForge 账号登录
3. 进入 **API Keys** → **Create API Key**
4. 复制生成的 key（格式类似 `$2a$10$...`）

> 注意：CurseForge 的 API Key 有**审批流程**，不是立即下发的。
> 如果只是手动上传模组，**不需要**这个 token。

### 配置到 GitHub

仓库 → **Settings → Secrets and variables → Actions → New repository secret**

| Name | Value |
|---|---|
| `CURSEFORGE_TOKEN` | 上一步复制的 API Key |

同时还需要 `MODRINTH_TOKEN`（用于自动发 Modrinth）。

---

## 五、启用自动发布

项目已创建，**CurseForge 项目 ID：`1848957`**

`.github/workflows/build.yml` 中的 CurseForge 部分已配置完成：

```yaml
          curseforge-id: 1848957
          curseforge-token: ${{ secrets.CURSEFORGE_TOKEN }}
```

之后每次推送 `v*` 标签，会同时发布到：

| 平台 | 项目 ID |
|---|---|
| GitHub Release | 仓库本身 |
| Modrinth | `oqdsPApp` |
| CurseForge | `1848957` |

### 依赖只写 3 个

workflow 的 `dependencies` 只列 3 个直接依赖（AE2、精妙存储、精妙背包），并且只指定 Modrinth ID：

```yaml
          dependencies: |
            ae2(required){modrinth:XxWD5pD3}
            sophisticated-storage(required){modrinth:hMlaZH8f}
            sophisticated-backpacks(required){modrinth:TyCTlI4b}
```

**CurseForge 的关系不在这里指定**，因为项目后台的 **Default Relations** 已经配好 3 个 Required，
上传新文件时会自动应用，重复指定反而可能造成冲突。

---

## 六、上传后检查清单

- [ ] 项目标题为英文且唯一
- [ ] Summary 为英文
- [ ] Description 为英文（无中文段落）
- [ ] Game Version = 1.21.1
- [ ] Mod Loader = NeoForge
- [ ] License = MIT
- [ ] 分类含 Storage / Technology
- [ ] 图标已上传（`docs/icon-512.png`）
- [ ] 文件已上传（`sophisticated_cells-1.0.0.jar`）
- [ ] Release Type = Release
- [ ] Changelog 为英文
- [ ] 依赖关系填了 3 个 Required
- [ ] 提交审核

---

## 与 Modrinth 的差异对照

| 项目 | Modrinth | CurseForge |
|---|---|---|
| 语言要求 | 英文或含英文翻译 | **仅英文**（标题 + 描述） |
| 项目 ID | 字符串 `oqdsPApp` | **数字**，如 `123456` |
| 名称唯一性 | slug 区分即可 | **全局唯一，重名被拒** |
| 依赖填写 | 搜索选择 | 搜索或填数字 ID |
| 描述编辑器 | 纯 Markdown | 富文本工具栏 + Markdown |
| 审核 | 自动 + 人工，较快 | 人工审核，较慢 |
| API Token | PAT，即时生成 | 需申请审批 |
