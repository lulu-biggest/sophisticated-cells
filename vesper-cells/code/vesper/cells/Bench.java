package vesper.cells;

import appeng.api.config.FuzzyMode;
import appeng.api.ids.AEComponents;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.items.contents.CellConfig;
import appeng.util.ConfigInventory;
import net.minecraft.world.item.ItemStack;

/** AE2 discovers the actual Item, including on automation paths. */
public interface Bench extends ICellWorkbenchItem {
    default ConfigInventory getConfigInventory(ItemStack host){return CellConfig.create(host);}
    default FuzzyMode getFuzzyMode(ItemStack host){
        return host.getOrDefault(AEComponents.STORAGE_CELL_FUZZY_MODE,FuzzyMode.IGNORE_ALL);
    }
    default void setFuzzyMode(ItemStack host,FuzzyMode mode){host.set(AEComponents.STORAGE_CELL_FUZZY_MODE,mode);}
    default IUpgradeInventory getUpgrades(ItemStack host){return new Rack(host);}
}
