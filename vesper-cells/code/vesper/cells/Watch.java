package vesper.cells.hooks;

import java.util.BitSet;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vesper.cells.Changes;

@Mixin(value=InventoryHandler.class,remap=false)
abstract class Watch implements Changes {
    @Unique private java.util.ArrayList<java.lang.ref.WeakReference<BitSet>> vesper$marks;
    public void vesper$watch(BitSet marks) {
        if(vesper$marks==null) vesper$marks=new java.util.ArrayList<>();
        vesper$marks.removeIf(r->r.get()==null);
        vesper$marks.add(new java.lang.ref.WeakReference<>(marks));
    }
    @Inject(method={"onContentsChanged(I)V","triggerOnChangeListeners(I)V"},at=@At("HEAD"))
    private void vesper$changed(int slot,CallbackInfo ci) {
        if(vesper$marks==null || slot<0) return;
        for(int n=vesper$marks.size()-1;n>=0;n--) {
            BitSet b=vesper$marks.get(n).get();
            if(b!=null) b.set(slot); else vesper$marks.remove(n);
        }
    }
}
