package com.sophisticatedcells.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;

/**
 * 客户端注册表访问辅助。工具提示事件在客户端触发，这里从当前客户端关卡拿注册表访问。
 */
final class ClientRegistryAccess {

    private ClientRegistryAccess() {
    }

    /** 返回注册表访问；关卡尚未加载时返回 null。 */
    static HolderLookup.Provider registries() {
        var level = Minecraft.getInstance().level;
        return level != null ? level.registryAccess() : null;
    }
}
