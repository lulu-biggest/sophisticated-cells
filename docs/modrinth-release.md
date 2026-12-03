# Modrinth 发布材料

本文件汇总上传 Modrinth 时需要的全部信息，直接复制粘贴即可。

---

## 一、Project 创建（Create a project）

| 字段 | 填写内容 |
|---|---|
| **Name** | `Sophisticated-Cells` |
| **Summary**（≤256 字） | `Use Sophisticated Storage chests, barrels and backpacks directly as AE2 storage cells inside ME Drives — no Storage Bus needed.` |
| **Project type** | `Mod` |
| **Published** | `2026-12-03` |
| **License** | `MIT` |
| **Client side** | `required` |
| **Server side** | `required` |
| **Slug**（URL） | `sophisticated-cells` |

### Categories（最多 3 个）

```
storage
technology
utility
```

### Loaders

```
NeoForge
```

### Game versions

```
1.21.1
```

### Environment

| 项 | 值 |
|---|---|
| Client | required |
| Server | required |

> 说明：模组在两端都会注册元件处理器，服务端必须有；客户端还需要 tooltip 与指南书，所以两端都是 required。

---

## 二、Description（Markdown 正文）

直接粘贴以下内容（Modrinth 支持 Markdown）：

```markdown
# Sophisticated-Cells

让 **精妙存储**（Sophisticated Storage）与 **精妙背包**（Sophisticated Backpacks）的箱子、木桶和背包，
直接作为 **AE2 存储元件** 插进 ME 驱动器使用。

Lets Sophisticated Storage chests, barrels and backpacks work directly as AE2 storage cells inside ME Drives.

> 📖 游戏内自带完整指南：悬停任意容器物品 **按住 G** 打开，或运行 `/sccguide`
> In-game guide bundled: **hold G** while hovering a container, or run `/sccguide`

---

## ✨ 特性 Features

| 功能 | 说明 |
|---|---|
| **容器即元件** | 箱子、木桶、限类木桶、背包直接放进 ME 驱动器 |
| **物品存储** | 槽位与容量完全跟随容器本体 |
| **流体存储** | 背包 + 储罐升级 |
| **白名单** | 元件工作台内 63 个标记槽位，**无需升级卡** |
| **AE2 升级卡** | 模糊卡、反向卡、溢出销毁卡 |
| **精妙升级** | 堆叠升级、储罐升级、无限升级 |
| **悬浮提示** | 槽位 / 容量 / 剩余可存 / 流体 / 分区状态 |
| **内容预览** | 按住左 Shift 显示物品图标与数量 |
| **指示灯** | 与 AE2 原生元件一致的绿/蓝/橙/红四色 |

- ✅ **No Storage Bus needed** — 不占用额外频道
- ✅ **Keeps container contents** — 放进驱动器不会清空容器
- ✅ **Native AE2 semantics** — 分区只限制存入，符合同类元件行为
- ✅ **Full in-game guide** — 8 页指南，支持按 G 打开

---

## 📦 环境要求 Requirements

| 项目 | 版本 |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.267+ |
| [Applied Energistics 2](https://modrinth.com/mod/ae2) | 19.2.20+ |
| [Sophisticated Storage](https://modrinth.com/mod/sophisticated-storage) | 1.6.24+ |
| [Sophisticated Backpacks](https://modrinth.com/mod/sophisticated-backpacks) | 3.26.23+ |

> **Sophisticated Core** 与 **GuideME** 会随上述模组自动安装。

---

## 🚀 使用 Usage

1. 把容器拖进 **ME 驱动器**的任意空槽
2. 需要配置白名单或升级时，把容器放进 **AE2 元件工作台**
3. 配置完成后取出，放回驱动器生效

### 白名单行为

| 状态 | 行为 |
|---|---|
| 未标记 | 全部可存 |
| 已标记 | **只接受被标记的物品/流体存入** |

> 白名单**只限制存入**，不影响已存物品的取出与网络显示。

---

## ⚠️ 已知限制 Known Limitations

1. **储罐升级仅背包可用** —— 精妙本体中箱子/木桶没有该升级，故不能存流体
2. **过滤器/虚空等升级在元件模式下不生效** —— 有意设计，避免 AE 网络中物品被静默销毁
3. **无限升级是独占的** —— 精妙本体规则，容器内有其它升级时无法装入
4. **不支持 JEI 拖入标记** —— 目前只能手持物品点击白名单槽
5. **AE2 卡在内容预览中不显示为图标** —— 改在悬浮提示文本中列出

---

## 🔧 技术说明 Technical

- 依赖在构建时从 Maven 获取，**不包含任何第三方 jar**
- 5 个 Mixin 用于桥接精妙与 AE2 的接口差异
- 白名单分区列表、无限槽位判定均有缓存，汇总写入按 tick 节流

---

## 📄 许可证 License

[MIT](https://github.com/lulu-biggest/sophisticated-cells/blob/main/LICENSE)

Sophisticated Storage / Backpacks / Core、Applied Energistics 2、GuideME
的版权归各自作者所有。

---

## 🙏 致谢 Credits

- **P3pp3rF1y** — Sophisticated Storage / Backpacks / Core
- **Applied Energistics 2 team** — AE2 及其存储元件 API
- **GuideME** — 游戏内指南书框架

---

## 🔗 链接 Links

- [源代码 Source](https://github.com/lulu-biggest/sophisticated-cells)
- [问题反馈 Issues](https://github.com/lulu-biggest/sophisticated-cells/issues)
- [更新日志 Changelog](https://github.com/lulu-biggest/sophisticated-cells/blob/main/CHANGELOG.md)
```

---

## 三、Version 上传（Create a version）

| 字段 | 填写内容 |
|---|---|
| **Name** | `v1.0.0` |
| **Version number** | `1.0.0` |
| **Release channel** | `Release` |
| **Loaders** | `NeoForge` |
| **Game versions** | `1.21.1` |
| **File** | `sophisticated_cells-1.0.0.jar`（175 KB） |

### 上传文件从哪来

三种方式任选其一，产物完全相同：

1. **GitHub Release 下载**（推荐）
   https://github.com/lulu-biggest/sophisticated-cells/releases/tag/v1.0.0
   → 下载 `sophisticated_cells-1.0.0.jar`

2. **本地构建产物**
   `D:\DeepSeek work 杂务\sophisticated-cells\build\libs\sophisticated_cells-1.0.0.jar`

3. **本地游戏目录**
   `D:\pcl\.minecraft\versions\1.21.1-NeoForge_21.1.267\mods\sophisticated_cells-1.0.0.jar`

> 三者内容一致，均是带图标的版本。

### Changelog（直接粘贴）

```markdown
首个正式版本。

### 新增
- 精妙存储的**箱子**、**木桶**、**限类木桶**、**精妙背包**可直接放进 ME 驱动器作为存储元件
- 容器原有物品完整保留，无需清空
- 容量与槽位完全跟随容器本体（含限类木桶基础堆叠倍率、堆叠升级倍率）
- 支持物品与流体双存储（流体需背包 + 储罐升级）

### 白名单
- 元件工作台内 **63 个白名单槽位**，**无需升级卡**
- 手持物品点击标记
- 语义与 AE2 原生分区一致：只限制存入

### AE2 升级卡
- **模糊卡**：按耐久百分比匹配（99% / 75% / 50% / 25%）
- **反向卡**：白名单反转为黑名单
- **溢出销毁卡**：装不下时销毁多余部分

### 精妙升级
- **堆叠升级**、**储罐升级**、**无限升级**
- 数量限制与精妙本体一致

### 界面
- 悬浮提示：槽位 / 容量 / 剩余可存 / 流体 / 分区状态 / AE2 卡
- 内容预览：按住左 Shift 显示图标与数量
- 驱动器指示灯：绿 / 蓝 / 橙 / 红；装无限升级时恒绿

### 指南书
- 内置 8 页 GuideME 指南，支持按 G 打开或 `/sccguide`

### 已知限制
- 储罐升级仅背包可用
- 过滤器/虚空等升级在元件模式下不生效（刻意设计）
- 无限升级是独占的
- 不支持 JEI 拖入标记
```

### Dependencies（依赖）

| 关系 | 项目 | ID |
|---|---|---|
| **Required** | Applied Energistics 2 | `XxWD5pD3` |
| **Required** | Sophisticated Storage | `hMlaZH8f` |
| **Required** | Sophisticated Backpacks | `TyCTlI4b` |
| **Required** | Sophisticated Core | `nmoqTijg` |
| **Required** | GuideME | `Ck4E7v7R` |

> 虽然本模组的 jar 只声明了 AE2 / 精妙存储 / 精妙背包，但 Modrinth 会提示用户一并安装
> Sophisticated Core 与 GuideME，建议全部标为 Required，避免用户漏装。

---

## 四、Icon 图标 ✅ 已就绪

上传时选择项目根目录下的这个文件：

```
docs/icon-512.png        （400×400 PNG，326 KB）
```

| 要求 | 实际情况 |
|---|---|
| 格式 | PNG，正方形 |
| 尺寸 | 400×400（Modrinth 要求 ≥64×64，满足） |
| 内容 | AE2 风格机械外壳 + 紫色 ME 网络纹路，中央为精妙背包与橡木箱子 |

### 图标相关文件

| 文件 | 用途 |
|---|---|
| `docs/icon-original.png` | 原始图（400×400，无损保留） |
| `docs/icon-512.png` | 与原始图相同，Modrinth 上传用 |
| `src/main/resources/icon.png` | 256×256，打包进 jar，游戏内模组列表显示 |

> 游戏内图标通过 `META-INF/neoforge.mods.toml` 的 `logoFile="icon.png"` 引用，已生效。

---

## 五、上传后检查清单

- [ ] 项目 slug 为 `sophisticated-cells`
- [ ] 图标已上传（`docs/icon-512.png`）
- [ ] 版本 `1.0.0` 已上传，loader 选 NeoForge，game version 选 1.21.1
- [ ] 依赖已配置（5 个 Required）
- [ ] 描述正文中的链接可点
- [ ] 分类为 storage / technology / utility
- [ ] 环境标记为 client required + server required
- [ ] 从 GitHub Release 下载的 jar 与本地构建一致
