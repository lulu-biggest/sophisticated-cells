package com.sophisticatedcells.guide;

import guideme.Guide;
import guideme.PageAnchor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 隔离对 GuideME 内部 API 的调用。
 *
 * <p>GuideME 的公开 API（{@code guideme.Guide} / {@code guideme.Guides}）只提供
 * 指南的元数据，没有「打开界面」的入口；真正打开界面需要用到其内部类
 * {@code guideme.internal.GuideMEClient}。</p>
 *
 * <p>把这段调用单独放在一个类里，可以避免内部类被改动时波及主流程：
 * 调用方捕获异常后仍能给出替代方案。</p>
 */
@OnlyIn(Dist.CLIENT)
final class GuideOpener {

    private GuideOpener() {
    }

    static boolean open(Guide guide, PageAnchor anchor) {
        return guideme.internal.GuideMEClient.openGuideAtAnchor(guide, anchor);
    }
}