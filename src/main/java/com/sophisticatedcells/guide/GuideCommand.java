package com.sophisticatedcells.guide;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.sophisticatedcells.SophisticatedCells;
import guideme.Guide;
import guideme.PageAnchor;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/**
 * 提供 {@code /sccguide} 客户端命令，用于直接打开本模组的指南书。
 *
 * <p>用法：</p>
 * <pre>
 *   /sccguide            打开首页
 *   /sccguide capacity   打开指定页面
 * </pre>
 *
 * <p>GuideME 的公开 API 没有「打开界面」的方法，因此这里使用了其内部类
 * {@code GuideMEClient}。若将来 GuideME 改动了内部结构，本命令会打印友好提示
 * 而不是崩溃（此时可改用 GuideME 自带的 {@code /guidemec} 命令）。</p>
 */
@EventBusSubscriber(modid = SophisticatedCells.MODID, value = Dist.CLIENT)
public final class GuideCommand {

    private GuideCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterClientCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("sccguide")
                .executes(ctx -> open(ctx.getSource(), null))
                .then(Commands.argument("page", StringArgumentType.word())
                        .executes(ctx -> open(ctx.getSource(),
                                StringArgumentType.getString(ctx, "page")))));
    }

    private static int open(CommandSourceStack source, String page) {
        Guide guide = ModGuide.getGuide();
        if (guide == null) {
            source.sendFailure(Component.literal("[Sophisticated-Cells] 指南尚未加载完成，请稍后重试。"));
            return 0;
        }

        ResourceLocation pageId = page == null
                ? guide.getStartPage()
                : ResourceLocation.fromNamespaceAndPath(SophisticatedCells.MODID, page);
        PageAnchor anchor = new PageAnchor(pageId, null);

        try {
            GuideOpener.open(guide, anchor);
            return 1;
        } catch (Throwable t) {
            // GuideME 内部 API 变动时给出可操作提示，而不是崩溃
            SophisticatedCells.LOGGER.error("[Sophisticated-Cells] failed to open guide", t);
            source.sendFailure(Component.literal(
                    "[Sophisticated-Cells] 无法打开指南，可改用命令：/guidemec guide sophisticated_cells:guide open"));
            return 0;
        }
    }
}
