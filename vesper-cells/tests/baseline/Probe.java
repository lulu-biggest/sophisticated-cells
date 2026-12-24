package vesper.cells;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import appeng.api.stacks.*;
import appeng.api.config.Actionable;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.api.networking.security.IActionSource;

@EventBusSubscriber(modid="sophisticated_cells")
public class Probe {
 static volatile long sink;
 static void speed(){
    var box=stack("sophisticatedstorage:diamond_chest");
    var m=StorageCells.getCellInventory(box,null);
    var k=AEItemKey.of(Items.GOLD_INGOT);
    var alt=AEItemKey.of(Items.IRON_INGOT);
    var a=IActionSource.empty();
    m.insert(k,6912,Actionable.MODULATE,a);
    var bag=StorageCells.getCellInventory(stack("sophisticatedbackpacks:diamond_backpack"),null);
    for(int i=0;i<108;i++){
      var book=new ItemStack(Items.BOOK);
      book.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Book "+i));
      if(bag.insert(AEItemKey.of(book),1,Actionable.MODULATE,a)!=1) throw new AssertionError("bag "+i);
    }
    for(int test=0;test<8;test++){
      long[] times=new long[7];
      int loops=test==7?3000:test==6?25:test==5?5000:30000;
      for(int r=-3;r<7;r++){
       long total=0,start=System.nanoTime();
       for(int j=0;j<loops;j++){
        total+=switch(test){
        case 0->m.insert(alt,1,Actionable.SIMULATE,a);
        case 1->m.extract(alt,1,Actionable.SIMULATE,a);
        case 2->m.extract(k,6400,Actionable.SIMULATE,a);
        case 3->m.getStatus().ordinal();
        case 4->{var out=new KeyCounter();m.getAvailableStacks(out);yield out.get(k);}
        case 7->{var out=new KeyCounter();bag.getAvailableStacks(out);yield out.size();}
        case 6->m.extract(k,6400,Actionable.MODULATE,a)+m.insert(k,6400,Actionable.MODULATE,a);
        default->m.extract(k,1,Actionable.MODULATE,a)+m.insert(k,1,Actionable.MODULATE,a);
        };
       }
       long elapsed=System.nanoTime()-start;
       sink=total;
       if(r>=0)times[r]=elapsed/loops;
      }
      java.util.Arrays.sort(times);
      System.out.println("BENCH "+test+" ns="+times[3]+" sum="+sink+" samples="+java.util.Arrays.toString(times));
    }
 }
 static boolean started;
 static volatile boolean finished;
 static int ticks;
 @SubscribeEvent public static void cleanup(ClientTickEvent.Post event){
  var mc=Minecraft.getInstance();
  if(!finished || mc.player==null || mc.level==null || ++ticks<60)return;
  finished=false;
  mc.level.disconnect();
  mc.disconnect();
  mc.stop();
 }
 @SubscribeEvent public static void boot(ClientTickEvent.Post e){
  var mc=Minecraft.getInstance();
  if(!started && mc.getOverlay()==null && mc.screen!=null){
   started=true;
   System.out.println("PROBE START");
   mc.createWorldOpenFlows().createFreshLevel("Check"+System.currentTimeMillis(),
    new LevelSettings("Check",GameType.CREATIVE,false,Difficulty.PEACEFUL,true,new GameRules(),WorldDataConfiguration.DEFAULT),
    new WorldOptions(17,false,false),a->a.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET).get(WorldPresets.FLAT).createWorldDimensions(),mc.screen);
  }
 }
 static ItemStack stack(String id){return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));}
 @SubscribeEvent public static void run(ServerStartedEvent e) {
  speed();
  System.out.println("PROBE DONE");
  finished=true;
 }
}
