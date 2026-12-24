package vesper.cells.hooks;

import java.util.Optional;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedstorage.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vesper.cells.Port;

@Mixin(value=WoodStorageBlockItem.class,remap=false)
abstract class Preview {
    @Inject(method="getTooltipImage",at=@At("RETURN"),cancellable=true)
    private void vesper$image(ItemStack stack,CallbackInfoReturnable<Optional<TooltipComponent>> result) {
        if(Port.supports(stack.getItem()) && result.getReturnValue().isEmpty())
            result.setReturnValue(Optional.ofNullable(StorageItemClient.getTooltipImage(stack)));
    }
}
