package com.sophisticatedcells.mixin;

import com.sophisticatedcells.util.CellSummaryHelper;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.client.render.ClientStorageContentsTooltipBase;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.UUID;

/** 精妙按 UUID 缓存 Shift 预览。同一 UUID 刚完成 IO 时，提前请求精妙自己的最新快照。 */
@Mixin(value = ClientStorageContentsTooltipBase.class, remap = false)
public abstract class CellPreviewMixin {
    @Shadow protected abstract void setLastRequestTime(long time);
    @Shadow protected abstract void setShouldRefreshContents(boolean refresh);
    @Shadow private static List<ItemStack> sortedContents;

    @Unique private static UUID sophisticatedCells$previousId;
    @Unique private static CellSummaryHelper.Summary sophisticatedCells$previous;
    @Unique private static long sophisticatedCells$nextRequest;
    @Unique private static boolean sophisticatedCells$requestPending;
    @Unique private boolean sophisticatedCells$empty;

    @Inject(method = "initContents", at = @At("HEAD"))
    private void sophisticatedCells$refreshPreview(LocalPlayer player, IStorageWrapper wrapper, CallbackInfo ci) {
        sophisticatedCells$empty = false;
        ItemStack stack;
        if (this instanceof BackpackPreviewAccessor bag) stack = bag.sophisticatedCells$backpack();
        else if (this instanceof StoragePreviewAccessor box) stack = box.sophisticatedCells$storageItem();
        else return;

        var id = stack.get(ModCoreDataComponents.STORAGE_UUID);
        if (id == null) return;
        var summary = CellSummaryHelper.snapshot(stack);
        if (summary == null) return;
        sophisticatedCells$empty = summary.usedSlots() == 0;
        long now = player.level().getGameTime();
        if (!id.equals(sophisticatedCells$previousId) || !summary.equals(sophisticatedCells$previous)) {
            // 在响应到达前也要停止显示已经清空的物品。连续传输时最多每四刻提前请求一次。
            setShouldRefreshContents(true);
            if (!id.equals(sophisticatedCells$previousId)) sophisticatedCells$nextRequest = now;
            sophisticatedCells$requestPending = true;
            sophisticatedCells$previousId = id;
            sophisticatedCells$previous = summary;
        }
        if (sophisticatedCells$requestPending && (now >= sophisticatedCells$nextRequest
                || sophisticatedCells$nextRequest - now > 4)) {
            sophisticatedCells$requestPending = false;
            sophisticatedCells$nextRequest = now + 4;
            setLastRequestTime(now - 21);
        }
    }

    /** 只丢弃过期的渲染列表，不动背包真实库存、升级图标或流体信息。 */
    @Inject(method = "refreshContents(Lnet/p3pp3rf1y/sophisticatedcore/api/IStorageWrapper;)V",
            at = @At(value = "FIELD", target = "Lnet/p3pp3rf1y/sophisticatedcore/client/render/ClientStorageContentsTooltipBase;sortedContents:Ljava/util/List;",
                    opcode = org.objectweb.asm.Opcodes.PUTSTATIC, shift = At.Shift.AFTER))
    private void sophisticatedCells$hideStaleItems(IStorageWrapper wrapper, CallbackInfo ci) {
        if (sophisticatedCells$empty) sortedContents.clear();
    }
}
