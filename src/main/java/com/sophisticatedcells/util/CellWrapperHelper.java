package com.sophisticatedcells.util;

import appeng.api.upgrades.IUpgradeInventory;
import com.sophisticatedcells.upgrade.SophisticatedUpgradeInventory;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.p3pp3rf1y.sophisticatedbackpacks.api.CapabilityBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageStackData;
import net.p3pp3rf1y.sophisticatedcore.util.NBTHelper;
import net.p3pp3rf1y.sophisticatedstorage.block.BarrelBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.IStorageBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.LimitedBarrelBlock;
import net.p3pp3rf1y.sophisticatedstorage.item.BarrelBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.CapabilityStorageWrapper;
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

    /** 精妙存储的箱桶与精妙背包由不同的 Forge 能力提供库存。 */
    public static boolean isStorageBlock(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof ChestBlockItem || item instanceof BarrelBlockItem;
    }

    public static UUID storageId(ItemStack stack) {
        String key = stack.getItem() instanceof BackpackItem ? BackpackWrapper.CONTENTS_UUID_TAG : "uuid";
        return NBTHelper.getUniqueId(stack, key).orElse(null);
    }

    public static boolean isLinked(ItemStack stack) {
        return LinkedStorageStackData.getEndpoint(stack) != null;
    }

    /** 未初始化的空箱不能为了预览或网络模拟获得 UUID。 */
    public static boolean isUninitializedStorage(ItemStack stack) {
        return isStorageBlock(stack) && storageId(stack) == null && stack.getTagElement("BlockEntityTag") == null
                && !isLinked(stack) && !WoodStorageBlockItem.isPacked(stack);
    }

    public static int getEmptyStorageSlots(ItemStack stack) {
        return StorageBlockItem.getNumberOfInventorySlots(stack.copy());
    }

    /** Forge 由物品的能力提供者维护包装器，IO 端口跨 tick 仍然获得同一实例。 */
    private static IStorageWrapper live(ItemStack stack) {
        if (stack.getItem() instanceof BackpackItem) {
            return stack.getCapability(CapabilityBackpackWrapper.getCapabilityInstance())
                    .orElseThrow(() -> new IllegalStateException("背包缺少库存能力"));
        }
        return stack.getCapability(CapabilityStorageWrapper.getCapabilityInstance())
                .orElseThrow(() -> new IllegalStateException("精妙箱桶缺少库存能力"));
    }

    public static IStorageWrapper getWrapper(ItemStack stack) {
        boolean creating = isUninitializedStorage(stack);
        var wrapper = live(stack);
        var server = ServerLifecycleHooks.getCurrentServer();
        if (creating && server != null && server.isSameThread() && wrapper instanceof StackStorageWrapper storage) {
            storage.ensureContentsUuid();
            storage.onInit(server.overworld());
            CellSummaryHelper.markCreated(stack);
        }
        return wrapper;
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

    public static IStorageWrapper getWrapperForRead(ItemStack stack) {
        if (!isUninitializedStorage(stack)) return live(stack);
        // Forge 版本的精妙预览工厂为包私有；临时数据绝不接入 ItemContentsStorage。
        return new StackStorageWrapper(stack.copy()) {
            private final CompoundTag preview = new CompoundTag();

            @Override
            protected CompoundTag getContentsNbt() {
                return preview;
            }
        };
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