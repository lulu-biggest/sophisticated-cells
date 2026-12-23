---
item_ids:
  - sophisticatedstorage:chest
  - sophisticatedstorage:copper_chest
  - sophisticatedstorage:iron_chest
  - sophisticatedstorage:gold_chest
  - sophisticatedstorage:diamond_chest
  - sophisticatedstorage:netherite_chest
  - sophisticatedstorage:barrel
  - sophisticatedstorage:copper_barrel
  - sophisticatedstorage:iron_barrel
  - sophisticatedstorage:gold_barrel
  - sophisticatedstorage:diamond_barrel
  - sophisticatedstorage:netherite_barrel
  - sophisticatedstorage:limited_barrel_1
  - sophisticatedstorage:limited_barrel_2
  - sophisticatedstorage:limited_barrel_3
  - sophisticatedstorage:limited_barrel_4
  - sophisticatedstorage:limited_copper_barrel_1
  - sophisticatedstorage:limited_copper_barrel_2
  - sophisticatedstorage:limited_copper_barrel_3
  - sophisticatedstorage:limited_copper_barrel_4
  - sophisticatedstorage:limited_iron_barrel_1
  - sophisticatedstorage:limited_iron_barrel_2
  - sophisticatedstorage:limited_iron_barrel_3
  - sophisticatedstorage:limited_iron_barrel_4
  - sophisticatedstorage:limited_gold_barrel_1
  - sophisticatedstorage:limited_gold_barrel_2
  - sophisticatedstorage:limited_gold_barrel_3
  - sophisticatedstorage:limited_gold_barrel_4
  - sophisticatedstorage:limited_diamond_barrel_1
  - sophisticatedstorage:limited_diamond_barrel_2
  - sophisticatedstorage:limited_diamond_barrel_3
  - sophisticatedstorage:limited_diamond_barrel_4
  - sophisticatedstorage:limited_netherite_barrel_1
  - sophisticatedstorage:limited_netherite_barrel_2
  - sophisticatedstorage:limited_netherite_barrel_3
  - sophisticatedstorage:limited_netherite_barrel_4
  - sophisticatedbackpacks:backpack
  - sophisticatedbackpacks:copper_backpack
  - sophisticatedbackpacks:iron_backpack
  - sophisticatedbackpacks:gold_backpack
  - sophisticatedbackpacks:diamond_backpack
  - sophisticatedbackpacks:netherite_backpack
navigation:
  title: 第一次接入
  icon: ae2:drive
  position: 0
---

# 第一枚存储元件，就用手头的箱子

刚搭好 ME 网络，材料还不够做 AE2 存储元件？把精妙箱子放进 **ME 驱动器** 的空槽，就能从 ME 终端存取物品。

<ItemGrid>
  <ItemIcon id="sophisticatedstorage:chest" />
  <ItemIcon id="ae2:drive" />
  <ItemIcon id="ae2:terminal" />
</ItemGrid>

## 比外接存储总线方便在哪？

假设你有 6 个独立的箱子。逐箱外接需要 6 条存储总线，还得把线缆接到每个箱子旁。用精妙元件，6 个箱子只占同一台驱动器的 6 个槽位，共用驱动器的一个频道。

## 已有的仓库怎么接入 AE2？

前期已经用精妙存储攒了好几箱材料？用 **打包带** 把装着物品的箱子或木桶打包，再挖下来，不用一组组搬。

* **先用终端管理**：把打包好的容器放进驱动器。物品还在原来的箱子和木桶里，打开终端就能统一查找和取用。
* **以后再腾空箱子**：等网络里有了足够的存储空间，把容器放进 [ME IO 端口](getting-started.md)，选择「从元件导入网络」，就能把物品转到其他元件里。

## 试一试：一包粗铁，两种用法

刚从矿洞回来，精妙背包里有 64 个粗铁。你想先拿 8 个去烧，还是把整包矿石都卸在基地？

* 想带走剩下的粗铁：放进 **ME 驱动器**，按下面的步骤操作。
* 想带走空背包：放进 [ME IO 端口](getting-started.md)。

## 用终端取出 8 个粗铁

1. 打开已联网的 **ME 驱动器**，把背包放进任意一个空元件槽。
2. 打开 **ME 终端**，搜索「粗铁」，取出 8 个。
3. 回到驱动器，取下背包。把鼠标移到背包上，按住 **左 Shift** 查看里面的物品。

> **背包里还剩 56 个粗铁。** 它们一直存在背包里。取下背包后，终端就不再显示这部分库存。

这个例子里，只有背包存着粗铁。如果其他元件也有粗铁，终端会合并显示，取出的 8 个不一定来自背包。

## 没有驱动器，能用 ME 箱子吗？

把背包放进 **ME 箱子的元件槽**，就能从箱子的界面直接存取。精妙箱子、木桶和限类木桶也能这样用。

## 指南目录

* [腾空与装货](getting-started.md)
* [容器选择](containers.md)
* [分区与升级卡](partition.md)
* [扩容与流体](upgrades.md)
* [容量与指示灯](capacity.md)
* [面板图鉴](display.md)
* [搬家与双箱](faq.md)
