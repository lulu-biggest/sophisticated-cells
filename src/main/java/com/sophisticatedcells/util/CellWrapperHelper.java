package com.sophisticatedcells.util;

import appeng.api.upgrades.IUpgradeInventory;
import com.sophisticatedcells.upgrade.SophisticatedUpgradeInventory;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedstorage.block.BarrelBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.IStorageBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.LimitedBarrelBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.item.BarrelBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.StackStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.item.StorageBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.WoodStorageBlockItem;

/**
 * 容器物品 → 精妙存储包装器的统一入口，供元件、工作台、提示共用。
 */
public final class CellWrapperHelper {

    private CellWrapperHelper() {
    }

    /** 判断物品栈是否为受支持的容器（箱子/木桶/背包）。 */
    public static boolean isContainer(ItemStack stack) {
        return isStorageBlock(stack) || stack.getItem() instanceof BackpackItem;
    }

    /** 箱桶内容保存在服务端，背包则可以直接读取物品组件。 */
    public static boolean isStorageBlock(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof ChestBlockItem || item instanceof BarrelBlockItem;
    }

    /**
     * 只检查已有组件，不能先打开库存来判断是否为空：普通包装器首次读取也会分配 UUID。
     * 有存储身份的空箱仍可能保存设置，和打包、链接、旧版容器一样保留真实存储路径。
     */
    public static boolean isUninitializedStorage(ItemStack stack) {
        if (!isStorageBlock(stack)
                || stack.has(ModCoreDataComponents.STORAGE_UUID)
                || stack.has(DataComponents.BLOCK_ENTITY_DATA)
                || StorageBlockEntity.hasLinkedStorageEndpoint(stack)) {
            return false;
        }
        var custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom != null && (custom.contains("uuid") || custom.contains("BlockEntityTag"))) {
            return false;
        }
        return !WoodStorageBlockItem.isPacked(stack);
    }

    /** 精妙的 getNumberOfInventorySlots 会回写组件，这里只读默认值和已保存的扩容值。 */
    public static int getEmptyStorageSlots(ItemStack stack) {
        return Math.max(StorageBlockItem.getDefaultNumberOfInventorySlots(stack),
                stack.getOrDefault(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS, 0));
    }

    /** 从物品栈创建（或缓存）精妙存储包装器。 */
    public static IStorageWrapper getWrapper(ItemStack stack) {
        if (stack.getItem() instanceof BackpackItem) {
            return BackpackWrapper.fromStack(stack);
        }
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            boolean creating = server.isSameThread() && isUninitializedStorage(stack);
            IStorageWrapper wrapper = StackStorageWrapper.fromStack(server.registryAccess(), stack);
            // 箱子/木桶需要 onInit 来初始化堆叠倍率与物品处理，否则槽位上限为 0、无法存入物品
            wrapper.onInit(server.overworld());
            if (creating) CellSummaryHelper.markCreated(stack);
            return wrapper;
        }
        return new StackStorageWrapper(stack);
    }

    /**
     * 取容器对应的精妙存储类型字符串（与精妙本体一致）。
     *
     * <p>物品态的 {@code StackStorageWrapper.getStorageType()} 恒为 "irrelevant"，
     * 会导致精妙的数量限制失效，因此这里按方块类型还原真实类型。</p>
     */
    public static String getStorageType(ItemStack stack) {
        if (stack.getItem() instanceof BackpackItem) {
            return "backpack";
        }
        if (stack.getItem() instanceof BlockItem blockItem) {
            var block = blockItem.getBlock();
            if (block instanceof LimitedBarrelBlock) {
                return "limited_barrel";
            }
            if (block instanceof BarrelBlock) {
                return "barrel";
            }
            if (block instanceof ChestBlock) {
                return "chest";
            }
        }
        return "irrelevant";
    }

    /**
     * 取容器的基础堆叠倍率（限类木桶自带 > 1）。
     *
     * <p>物品态包装器的 {@code getBaseStackSizeMultiplier()} 恒为 1，
     * 会低估限类木桶的容量，因此这里直接读方块。</p>
     */
    public static int getBaseStackSizeMultiplier(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof IStorageBlock storageBlock) {
            return Math.max(1, storageBlock.getBaseStackSizeMultiplier());
        }
        return 1;
    }

    /**
     * 读取已存在的库存；未初始化的箱桶只返回临时预览，调用方必须在真实写入前切换包装器。
     *
     * <p>{@code onInit} 会把共享缓存实例的 slotTracker 重置为 Noop，若在定时任务里反复调用，
     * 会拖慢同一容器在驱动器里的写入。只读内容（槽数/物品）并不需要它。</p>
     */
    public static IStorageWrapper getWrapperForRead(ItemStack stack) {
        if (stack.getItem() instanceof BackpackItem) {
            return BackpackWrapper.fromStack(stack);
        }
        var server = ServerLifecycleHooks.getCurrentServer();
        if (isUninitializedStorage(stack)) {
            // 无存储身份时，精妙的预览模式在副本上工作，不需要服务端注册表。
            try {
                return StackStorageWrapper.fromStackForPreview(server == null ? null : server.registryAccess(), stack);
            } catch (NoSuchMethodError ignored) {
                // 精妙 1.6.16 没有预览入口，隔离原物品及持久化库存。
                return new StackStorageWrapper(stack.copy()) {
                    private final CompoundTag contents = new CompoundTag();

                    @Override
                    protected CompoundTag getContentsNbt() {
                        return contents;
                    }
                };
            }
        }
        if (server != null) {
            return StackStorageWrapper.fromStack(server.registryAccess(), stack);
        }
        return new StackStorageWrapper(stack);
    }

    /** 从物品栈创建 AE2 升级仓库适配器（用于元件工作台）。 */
    public static IUpgradeInventory getUpgradeInventory(ItemStack stack) {
        // 箱子和背包的升级不同：各自用专属升级标签区分
        TagKey<Item> upgradeTag = stack.getItem() instanceof BackpackItem
                ? net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems.BACKPACK_UPGRADE_TAG
                : net.p3pp3rf1y.sophisticatedstorage.init.ModItems.STORAGE_UPGRADE_TAG;
        return new SophisticatedUpgradeInventory(stack, upgradeTag, getStorageType(stack));
    }
}
