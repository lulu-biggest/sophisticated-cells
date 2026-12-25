package com.sophisticatedcells;

import com.electronwill.nightconfig.core.CommentedConfig;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ConfigTracker;

@Mod.EventBusSubscriber(modid = SophisticatedCells.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class GuideDevConfig {
    // GuideME 首次读取资源早于 Forge 加载配置；开发环境需要先挂上默认配置。
    @SubscribeEvent
    public static void onLoad(RegisterClientReloadListenersEvent event) {
        var config = ConfigTracker.INSTANCE.fileMap().get("guideme.toml");
        if (config != null && config.getSpec() instanceof ForgeConfigSpec spec && !spec.isLoaded()) {
            spec.acceptConfig(CommentedConfig.inMemory());
        }
    }
}