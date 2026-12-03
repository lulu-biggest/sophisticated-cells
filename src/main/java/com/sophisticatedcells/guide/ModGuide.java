package com.sophisticatedcells.guide;

import com.sophisticatedcells.SophisticatedCells;
import guideme.Guide;
import guideme.Guides;
import net.minecraft.resources.ResourceLocation;

/**
 * 本模组 GuideME 指南书的访问入口。
 *
 * <p>指南通过<b>数据驱动</b>方式注册，不需要代码参与：
 * <ul>
 *   <li>{@code assets/sophisticated_cells/guideme_guides/guide.json} — 指南声明（ID 取自该文件名）</li>
 *   <li>{@code assets/sophisticated_cells/guides/sophisticated_cells/guide/*.md} — 页面内容</li>
 * </ul>
 * 「悬停物品按 G 打开」的索引来自各页面 frontmatter 里的 {@code item_ids}。</p>
 */
public final class ModGuide {

    /** 指南 ID（对应 guideme_guides/guide.json） */
    public static final ResourceLocation GUIDE_ID =
            ResourceLocation.fromNamespaceAndPath(SophisticatedCells.MODID, "guide");

    private ModGuide() {
    }

    /** 取已加载的指南；资源未加载完成或查询失败时返回 null。 */
    public static Guide getGuide() {
        try {
            return Guides.getById(GUIDE_ID);
        } catch (Exception e) {
            // 页面尚未加载完成时 GuideME 可能抛异常，此时视为「暂不可用」
            return null;
        }
    }
}
