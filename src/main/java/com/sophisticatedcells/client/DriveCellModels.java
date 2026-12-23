package com.sophisticatedcells.client;

import appeng.api.client.StorageCellModels;
import com.sophisticatedcells.SophisticatedCells;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

import java.util.List;

/** ME 驱动器和 ME 箱子共用的元件面板。只按物品 ID 匹配，不创建物品栈或打开库存。 */
@EventBusSubscriber(modid = SophisticatedCells.MODID, value = Dist.CLIENT)
public final class DriveCellModels {
    private static final List<String> TIERS = List.of("", "copper_", "iron_", "gold_", "diamond_", "netherite_");

    private DriveCellModels() {
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        for (String tier : TIERS) {
            register(event, "sophisticatedstorage", tier + "chest");
            register(event, "sophisticatedstorage", tier + "barrel");
            register(event, "sophisticatedbackpacks", tier + "backpack");
            for (int types = 1; types <= 4; types++) {
                register(event, "sophisticatedstorage", "limited_" + tier + "barrel_" + types);
            }
        }
    }

    private static void register(ModelEvent.RegisterAdditional event, String namespace, String path) {
        BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(namespace, path)).ifPresent(item -> {
            var model = ResourceLocation.fromNamespaceAndPath(SophisticatedCells.MODID, "block/drive/" + path);
            // 资源重载会重建模型，但 AE2 的物品映射不会重置，也不允许重复注册。
            var existing = StorageCellModels.model(item);
            if (existing == null) {
                StorageCellModels.registerModel(item, model);
            } else if (!existing.equals(model)) {
                return;
            }
            event.register(ModelResourceLocation.standalone(model));
        });
    }
}
