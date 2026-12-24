package vesper.cells.hooks;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedstorage.item.*;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.*;
import appeng.api.upgrades.Upgrades;
import vesper.cells.*;

@Mixin(value={BackpackItem.class,ChestBlockItem.class,BarrelBlockItem.class},remap=false)
abstract class Bridge implements Bench {}

@Mixin(value=StackStorageWrapper.class,remap=false)
abstract class AcceptWood {
    @Shadow private ItemStack storageStack;
    @Inject(method="isAllowedInStorage",at=@At("RETURN"),cancellable=true)
    private void vesper$wood(ItemStack input,CallbackInfoReturnable<Boolean> answer) {
        if(storageStack!=null && Port.supports(storageStack.getItem())) answer.setReturnValue(true);
    }
}

@Mixin(value=Upgrades.class,remap=false)
abstract class Modules {
    @Inject(method="isUpgradeCardItem(Lnet/minecraft/world/item/ItemStack;)Z",at=@At("RETURN"),cancellable=true)
    private static void vesper$module(ItemStack s,CallbackInfoReturnable<Boolean> answer){
        if(s.getItem() instanceof IUpgradeItem) answer.setReturnValue(true);
    }
}
