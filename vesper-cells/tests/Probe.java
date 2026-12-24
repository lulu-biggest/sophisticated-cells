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

@EventBusSubscriber(modid="vespercells")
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
  for(String id:new String[]{"sophisticatedstorage:chest","sophisticatedstorage:diamond_chest","sophisticatedstorage:barrel","sophisticatedstorage:limited_barrel_1","sophisticatedstorage:limited_diamond_barrel_4","sophisticatedbackpacks:backpack","sophisticatedbackpacks:diamond_backpack"}) {
   for(boolean upgrade:new boolean[]{false,true}) try{
    var s=stack(id);
    if(s.isEmpty()){System.out.println("PROBE unknown "+id);continue;}
    var work=(ICellWorkbenchItem)s.getItem();
    var rack=work.getUpgrades(s);
    if(upgrade) {
     var up=stack(id.split(":")[0]+":stack_upgrade_tier_1");
     if(up.isEmpty()||!rack.insertItem(3,up,false).isEmpty()) throw new AssertionError("upgrade "+up);
    }
    var m=StorageCells.getCellInventory(s,null);
    var k=AEItemKey.of(Items.COBBLESTONE);
    var a=IActionSource.empty();
    long expected=m.insert(k,Long.MAX_VALUE,Actionable.SIMULATE,a);
    long actual=m.insert(k,Long.MAX_VALUE,Actionable.MODULATE,a);
    m.persist();
    var c=StorageCells.getCellInventory(s.copy(),null);
    long reload=c.extract(k,Long.MAX_VALUE,Actionable.SIMULATE,a);
    long taken=c.extract(k,Long.MAX_VALUE,Actionable.MODULATE,a);
    System.out.println("PROBE "+id+" upgrade="+upgrade+" capacity="+expected+" actual="+actual+" reload="+reload+" taken="+taken+" end="+c.getStatus());
    if(expected==0||actual!=expected||reload!=actual||taken!=reload) throw new AssertionError("loss");
   }catch(Throwable t){System.out.println("PROBE ERROR "+id+" "+upgrade+" "+t);t.printStackTrace();}
  }
  for(String module:new String[]{"tank_upgrade","stack_upgrade_omega_tier","survival_infinity_upgrade","infinity_upgrade","stack_upgrade_tier_4","stack_upgrade_tier_2","stack_upgrade_tier_3","stack_upgrade_starter_tier","stack_upgrade_tier_1_plus","stack_upgrade_tier_5"}) {
   for(String ns:new String[]{"sophisticatedbackpacks","sophisticatedstorage"}) try {
    var host=stack(ns+(ns.endsWith("packs")?":diamond_backpack":":diamond_chest"));
    var u=stack(ns+":"+module);
    if(u.isEmpty())continue;
    var r=((ICellWorkbenchItem)host.getItem()).getUpgrades(host);
    if(!r.insertItem(3,u,false).isEmpty())throw new AssertionError("cannot install "+u+" size="+r.size());
    var m=StorageCells.getCellInventory(host,null);
    AEKey key=module.equals("tank_upgrade")?AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER):AEItemKey.of(Items.IRON_INGOT);
    var a=IActionSource.empty();
    long req=module.contains("infinity")?1:Long.MAX_VALUE;
    long sim=m.insert(key,req,Actionable.SIMULATE,a);
    long put=m.insert(key,req,Actionable.MODULATE,a);
    m.persist();
    var copy=StorageCells.getCellInventory(host.copy(),null);
    long get=copy.extract(key,Long.MAX_VALUE,Actionable.MODULATE,a);
    System.out.println("PROBE EXTRA "+ns+" "+module+" sim="+sim+" put="+put+" got="+get+" state="+copy.getStatus());
   }catch(Throwable t){System.out.println("PROBE ERROR "+ns+" "+module+" "+t);t.printStackTrace();}
  }
  try {
   var host=stack("sophisticatedstorage:diamond_chest");
   var bench=(ICellWorkbenchItem)host.getItem();
   var r=bench.getUpgrades(host);
   var k=AEItemKey.of(Items.GOLD_INGOT);
   var other=AEItemKey.of(Items.IRON_INGOT);
   var a=IActionSource.empty();
   bench.getConfigInventory(host).setStack(0,new GenericStack(k,1));
   for(int n=0;n<4;n++){
    if(n>0) {
     var card=switch(n){case 1->appeng.core.definitions.AEItems.FUZZY_CARD.stack();case 2->appeng.core.definitions.AEItems.INVERTER_CARD.stack();default->appeng.core.definitions.AEItems.VOID_CARD.stack();};
     if(!r.insertItem(n-1,card,false).isEmpty())throw new AssertionError(card);
    }
    var m=StorageCells.getCellInventory(host,null);
    System.out.println("PROBE CARDS "+n+" gold="+m.insert(k,20000,Actionable.SIMULATE,a)+" iron="+m.insert(other,20000,Actionable.SIMULATE,a));
   }
  }catch(Throwable t){System.out.println("PROBE ERROR cards "+t);t.printStackTrace();}
  for(var item:BuiltInRegistries.ITEM) {
   if(!(item instanceof net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem ||
        item instanceof net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem ||
        item instanceof net.p3pp3rf1y.sophisticatedstorage.item.BarrelBlockItem))continue;
   try{
    var host=new ItemStack(item);
    var a=IActionSource.empty();
    var m=StorageCells.getCellInventory(host,null);
    var named=new ItemStack(Items.BOOK);
    named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("A"));
    var k=AEItemKey.of(named);
    var other=AEItemKey.of(Items.BOOK);
    long n=m.insert(k,340,Actionable.MODULATE,a);
    long b=m.insert(other,180,Actionable.MODULATE,a);
    m.persist();
    var regs=e.getServer().registryAccess();
    var saved=ItemStack.parse(regs,host.save(regs)).orElseThrow();
    var copy=StorageCells.getCellInventory(saved,null);
    var out=new KeyCounter();copy.getAvailableStacks(out);
    if(n==0 || out.get(k)!=n || out.get(other)!=b || copy.extract(k,999,Actionable.MODULATE,a)!=n ||
       copy.extract(other,999,Actionable.MODULATE,a)!=b) throw new AssertionError("mismatch "+n+" "+b+" "+out);
    System.out.println("ROUNDTRIP "+BuiltInRegistries.ITEM.getKey(item)+" "+n+" "+b);
   }catch(Throwable t){System.out.println("PROBE ERROR "+item+" "+t);t.printStackTrace();}
  }
  speed();
  System.out.println("PROBE DONE");
  finished=true;
 }
}
