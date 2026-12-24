# Vesper Cells 2.0.0

**灵感来自 Sophisticated-Cells，独立实现，非官方续作。**

Vesper Cells 让 ME 驱动器直接使用精妙存储的箱子、木桶、限类桶和精妙背包。它按物品及其组件建立索引，批量处理普通槽位的写入。容器内容继续由精妙系列保存，分区和卡片使用 AE2 数据组件。游戏内可输入 `/sccguide` 查看中英文指南。

## 安装与迁移

1. 关闭游戏和服务端，备份完整世界和配置。建议先在副本上核对重要库存。
2. 从两端 mods 目录移出原版 `sophisticated_cells-1.0.2.jar`，再放入 `VesperCells-2.0.0.jar`。两个适配器会处理同一种容器，请勿同时加载。
3. 保留 AE2、精妙核心、精妙存储、精妙背包、GuideME 和它们的依赖。检查整合包脚本是否硬编码旧 ID。本项目使用 `vespercells`，不提供旧 ID 的依赖替身。
4. 检查工作台分区、卡片和升级，核对容器的数量后再接入自动化。溢出销毁卡会永久删除符合条件的输入。回滚时恢复配套备份。

验证环境为 Minecraft 1.21.1、Java 21、NeoForge 21.1.265、AE2 19.2.20、Sophisticated Core 1.5.39.2489、Sophisticated Storage 1.6.20.2239、Sophisticated Backpacks 3.26.22.2257、GuideME 21.1.22、Curios 9.5.1。

## 功能边界

元件模式使用堆叠、无限和背包储罐升级。行为类升级留在容器内，按精妙系列原生规则使用。AE2 的模糊、反向、溢出销毁卡在工作台中单独管理。Ω 堆叠按单槽有符号整数上限处理，避免大额请求溢出。测试覆盖范围见验证记录。尚未验证完整整合包的长期运行和所有第三方组合。

## 发布声明

本项目参考了本地 Sophisticated-Cells 1.0.2 的运行行为、接口与反编译结果，重新编写库存索引、网络存取、工作台适配、提示和使用指南。开发过程中接触过原版实现，不宣称洁净室开发。名称、模组 ID、像素图标与原项目分开。图标由本项目的 Mark.java 绘制。开发与验证使用了 AI 编程辅助。

感谢 [Sophisticated-Cells](https://github.com/lulu-biggest/sophisticated-cells/tree/v1.0.2) 的作者 lulu-biggest。Vesper Cells 的代码、图标和文档以 MIT 许可发布。原项目完整版权行与 MIT 许可见 resources/NOTICE.txt。

本项目与 Sophisticated-Cells、Sophisticated 系列、Applied Energistics 2、NeoForge、GuideME 和 Minecraft 的作者及发行方没有官方隶属或背书关系。项目名称仅用于说明兼容性。请从各自项目获取依赖，本包不分发它们的实现、贴图、图标或指南。
