package vesper.cells;

import appeng.api.ids.AEComponents;
import appeng.core.definitions.AEItems;
import appeng.items.contents.CellConfig;
import com.mojang.brigadier.arguments.StringArgumentType;
import guideme.*;
import guideme.internal.GuideMEClient;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedstorage.item.StackStorageWrapper;

@EventBusSubscriber(modid="vespercells",value=Dist.CLIENT)
public final class Panel {
    @SubscribeEvent public static void help(RegisterClientCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("sccguide").executes(c->page("index"))
            .then(Commands.argument("page",StringArgumentType.word())
            .executes(c->page(StringArgumentType.getString(c,"page")))));
    }
    private static int page(String path) {
        var guide=Guides.getById(ResourceLocation.parse("vespercells:guide"));
        if(guide==null) return 0;
        var id=ResourceLocation.tryBuild("vespercells",path);
        if(id==null) return 0;
        GuideMEClient.openGuideAtAnchor(guide,new PageAnchor(id,null));
        return 1;
    }
    @SubscribeEvent public static void info(ItemTooltipEvent e) {
        var s=e.getItemStack();
        var level=Minecraft.getInstance().level;
        if(!Port.supports(s.getItem()) || level==null) return;
        var lines=e.getToolTip();
        boolean bag=s.getItem() instanceof BackpackItem;
        var tag=s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound("vespercells");
        if(tag.isEmpty() || bag) {
            var view=bag?Port.open(s,false):StackStorageWrapper.fromStack(level.registryAccess(),s.copy());
            var live=Snapshot.measure(s,view,null);
            if(tag.isEmpty() || live.getLong("items")>0 || live.getLong("mb")>0) tag=live;
        }
        lines.add(Component.translatable("vespercells.slots",tag.getInt("used"),tag.getInt("slots")).withStyle(ChatFormatting.GRAY));
        long total=tag.getLong("limit"),count=tag.getLong("items");
        lines.add(Component.translatable("vespercells.amount",count,total).withStyle(ChatFormatting.GRAY));
        long free=(long)(tag.getInt("slots")-tag.getInt("used"))*(total/Math.max(1,tag.getInt("slots")));
        lines.add(Component.translatable("vespercells.free",free).withStyle(ChatFormatting.DARK_GRAY));
        if(tag.getInt("tanks")>0) lines.add(Component.translatable("vespercells.fluid",tag.getInt("filled"),tag.getInt("tanks"),
            tag.getLong("mb"),tag.getLong("volume")).withStyle(ChatFormatting.AQUA));
        boolean invert=false, fuzzy=false;
        var cards=s.get(AEComponents.UPGRADES);
        if(cards!=null) for(var card:cards.nonEmptyItems()) {
            invert|=AEItems.INVERTER_CARD.is(card);
            fuzzy|=AEItems.FUZZY_CARD.is(card);
            lines.add(Component.literal("AE2 · ").append(card.getHoverName()).withStyle(ChatFormatting.GOLD));
        }
        if(!CellConfig.create(s).keySet().isEmpty())
            lines.add(Component.translatable(invert?"vespercells.exclude":"vespercells.include")
                .append(" · ").append(Component.translatable(fuzzy?"vespercells.fuzzy":"vespercells.exact")));
        if(!bag && !Screen.hasShiftDown()) lines.add(Component.translatable("vespercells.shift").withStyle(ChatFormatting.DARK_AQUA));
    }
}
