package com.sophisticatedcells;

import appeng.api.client.StorageCellModels;
import com.sophisticatedcells.guide.ModGuide;
import com.sophisticatedcells.util.CellWrapperHelper;
import guideme.indices.ItemIndex;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SophisticatedCells.MODID, value = Dist.CLIENT)
public class CheckClient {
    private static boolean complete;
    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        var mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || complete || mc.getOverlay() != null || mc.screen == null) return;
        complete = true;
        try {
            Class.forName("appeng.client.gui.AEBaseScreen");
            Class.forName("net.p3pp3rf1y.sophisticatedbackpacks.client.render.ClientBackpackContentsTooltip");
            Class.forName("net.p3pp3rf1y.sophisticatedstorage.client.render.ClientStorageContentsTooltip");
            var guide = ModGuide.getGuide();
            if (guide == null) throw new AssertionError("没有加载指南");
            System.out.println("SC_CLIENT guide: " + guide.getStartPage() + ", pages: " + guide.getPages().size());
            for (var page : guide.getPages()) if (guide.getPage(page.getId()) == null) throw new AssertionError(page.getId());
            // 主菜单没有世界，精妙限类木桶的原版提示需要服务端默认倍率。
            net.minecraftforge.fml.config.ConfigTracker.INSTANCE.loadDefaultServerConfigs();
            var models = mc.getModelManager();
            int n = 0;
            for (var item : BuiltInRegistries.ITEM) {
                var key = BuiltInRegistries.ITEM.getKey(item);
                if (!key.getNamespace().startsWith("sophisticated") || !CellWrapperHelper.isContainer(new ItemStack(item))) continue;
                var model = StorageCellModels.model(item);
                if (model == null || models.getModel(model) == models.getMissingModel()) throw new AssertionError("模型缺失: " + key + " " + model);
                if (guide.getIndex(ItemIndex.class).get(key) == null) throw new AssertionError("按键索引缺失: " + key);
                var stack = new ItemStack(item);
                var copy = stack.copy();
                var lines = stack.getTooltipLines(null, TooltipFlag.Default.NORMAL);
                if (lines.stream().noneMatch(c -> c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                        && t.getKey().equals("sophisticated_cells.tooltip.slots"))) throw new AssertionError("没有容量提示: " + key);
                if (CellWrapperHelper.isStorageBlock(stack) && !ItemStack.matches(stack, copy)) throw new AssertionError("悬浮修改了物品: " + key);
                n++;
            }
            if (n != 42 || guide.getPages().size() != 8) throw new AssertionError("数量错误 " + n);
            if (!guideme.internal.GuideMEClient.openGuideAtAnchor(guide, guideme.PageAnchor.page(guide.getStartPage()))) throw new AssertionError("无法打开指南");
            java.nio.file.Files.writeString(java.nio.file.Path.of("check-passed"), "OK");
            System.out.println("SC_CLIENT PASS: " + n + " panels, tooltips, GuideME index and 8 pages");
        } catch (Throwable e) {
            System.err.println("SC_CLIENT ERROR " + e);
            e.printStackTrace();
        } finally {
            mc.stop();
        }
    }
}