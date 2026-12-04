# 发布流程

本项目发布到三个平台，其中 **CurseForge 只接受英文**，Modrinth 与 GitHub 用中英双语。

---

## 一、更新日志的存放约定

| 文件 | 语言 | 用途 |
|---|---|---|
| `CHANGELOG.md` | **中英双语** | 仓库内的完整历史记录 |
| `changelogs/<version>.md` | **中英双语** | Modrinth 与 GitHub Release 的更新日志 |
| `changelogs/<version>-en.md` | **纯英文** | CurseForge 的更新日志 |

例如本次发布 `1.0.1`：

```
changelogs/1.0.1.md       ← 双语
changelogs/1.0.1-en.md     ← 纯英文
```

> **为什么拆成独立文件**：MC-Publish 只能指定一个 changelog 文件，无法按平台区分；
> 而自动从 `CHANGELOG.md` 里切分中英段落会因中英混排而解析出错。
> 每次发版手写这两份文件最可靠，顺带也保证了 CurseForge 的内容是纯英文。

---

## 二、发版步骤

### 1. 改版本号

`gradle.properties`：

```properties
mod_version=1.0.1
```

### 2. 更新 CHANGELOG.md

在文件顶部（`---` 之后、上一个版本之前）加一段，**中英双语**，格式参考已有条目：

```markdown
## [1.0.1] - 2026-12-04

### 修复 / Fixed

- **中文条目标题**
  中文正文……

  **English item title**
  English body……

### 变更 / Changed
### 已知限制 / Known Limitations
```

### 3. 写两份发布用更新日志

复制 `CHANGELOG.md` 里刚写的那段，分别存成：

- `changelogs/1.0.1.md` —— 完整双语
- `changelogs/1.0.1-en.md` —— 只保留英文，去掉所有中文条目

> 英文版不要留中文，CurseForge 会拒。

### 4. 本地构建验证

```powershell
gradlew build
```

产物：`build/libs/sophisticated_cells-<version>.jar`

### 5. 提交并打标签

```powershell
git add -A
git commit -m "release: 1.0.1"
git push origin main

git tag -a v1.0.1 -m "1.0.1"
git push origin v1.0.1
```

推送标签后，GitHub Actions 会自动：

1. 构建 jar
2. 发布到 **GitHub Release**（用 `changelogs/1.0.1.md`，双语）
3. 发布到 **Modrinth**（用 `changelogs/1.0.1.md`，双语）
4. 发布到 **CurseForge**（用 `changelogs/1.0.1-en.md`，纯英文）

### 6. 检查结果

打开 Actions 页面看两个发布步骤：

| 步骤 | 覆盖平台 |
|---|---|
| `Publish to GitHub & Modrinth` | GitHub Release、Modrinth |
| `Publish to CurseForge` | CurseForge |

两个步骤都是 `fail-mode: warn`，某个平台失败（例如项目还在审核）不会阻塞其他平台，
详细错误看该步骤日志。

---

## 三、平台 IDs

| 平台 | ID | 位置 |
|---|---|---|
| Modrinth | `oqdsPApp` | `.github/workflows/build.yml` |
| CurseForge | `1848957` | `.github/workflows/build.yml` |

依赖只声明 3 个直接依赖：AE2、精妙存储、精妙背包。
Sophisticated Core 与 GuideME 是传递依赖，会自动带入。

---

## 四、注意事项

1. **CurseForge 项目标题与描述必须英文** —— 上传时确保 `changelogs/<version>-en.md` 无中文
2. **Modrinth 描述要求英文或含英文翻译** —— 见 `docs/modrinth-release.md`
3. **标签格式必须是 `v*`** —— 否则不会触发发布
4. **版本号要与 `gradle.properties` 一致** —— 标签写 `v1.0.1`，`mod_version` 也要是 `1.0.1`
5. **两个平台的审核状态** —— 项目未通过审核时，对应平台的发布会被跳过（日志有 404/403）
