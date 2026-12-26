package ru.tavernmod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.client.gui.screens.TitleScreen;
public class GuestTest implements ClientModInitializer {
 BlockPos table; boolean started;volatile int tick;volatile boolean done;
 public void onInitializeClient(){
  ClientTickEvents.END_CLIENT_TICK.register(c->{
   if(tick==70||tick==105)net.minecraft.client.Screenshot.grab(c,false);if(done){c.stop();return;}
   if(!started&&c.gui.screen() instanceof TitleScreen&&c.gui.overlay()==null){
    started=true;System.out.println("PROBE START");
    c.createWorldOpenFlows().createFreshLevel("Test"+System.currentTimeMillis(),new LevelSettings("Test",GameType.SURVIVAL,new LevelSettings.DifficultySettings(Difficulty.PEACEFUL,false,false),true,WorldDataConfiguration.DEFAULT),new WorldOptions(21L,false,false),WorldPresets::createNormalWorldDimensions,c.gui.screen());
   }
  });
  ServerTickEvents.END_LEVEL_TICK.register(l->{
   if(done||l.players().isEmpty()||++tick<25)return;
 try{
 var p=l.players().getFirst();var h=InteractionHand.MAIN_HAND;
 if(tick==25){
 var b=p.blockPosition().offset(1,1,0);l.setBlock(b,Decor.till.defaultBlockState(),3,512);p.setItemInHand(h,ItemStack.EMPTY);
 UseBlockCallback.EVENT.invoker().interact(p,l,h,new BlockHitResult(Vec3.atCenterOf(b),Direction.UP,b,false));return;
 }
 if(tick<31)return; if(tick>31){if(tick==41){p.setItemInHand(h,new ItemStack(GuestMenu.book));net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.invoker().interact(p,l,h);return;} if(tick<42)return;var g=(GuestMenu)p.containerMenu;var click=net.minecraft.world.inventory.ContainerInput.PICKUP;if(tick==78){g.clicked(11,0,click,p);g.clicked(19,0,click,p);g.clicked(19,0,click,p);System.out.println("GUEST TEST bill "+g.bill);g.clicked(19,1,click,p);System.out.println("GUEST TEST minus "+g.bill);TavernEconomy.changePrice(p.getUUID(),"drink",1);}if(tick==115){System.out.println("GUEST TEST refresh "+g.bill+" hand "+p.getMainHandItem());g.clicked(46,0,click,p);System.out.println("GUEST TEST clear "+g.bill);g.clicked(12,0,click,p);g.clicked(52,0,click,p);done=true;}return;}
 var m=(TillMenu)p.containerMenu;
 var input=net.minecraft.world.inventory.ContainerInput.PICKUP;
 if(tick==31){
 p.getInventory().setItem(2,new ItemStack(ModItems.ALE));p.getInventory().setItem(3,new ItemStack(ModItems.MEAT_PIE));
 var c=Class.forName("ru.tavernmod.TavernVisitors$Visit").getDeclaredConstructor(java.util.UUID.class);c.setAccessible(true);
 for(int i=0;i<8;i++){
 var e=new net.minecraft.world.entity.npc.villager.Villager(net.minecraft.world.entity.EntityTypes.VILLAGER,l);e.setPos(p.getX()+3,p.getY(),p.getZ()+i);e.setNoAi(true);l.addFreshEntity(e);
 var v=c.newInstance(i==6?java.util.UUID.randomUUID():p.getUUID());
 Orders.fields.get("order").set(v,new Item[]{ModItems.ALE,ModItems.MEAT_PIE,ModItems.RED_WINE,ModItems.HONEY_BREAD,ModItems.ALE,ModItems.BERRY_TART,ModItems.ALE,ModItems.ALE}[i]);
 Orders.fields.get("age").setInt(v,300+i*1300);Orders.fields.get("seated").setBoolean(v,true);Orders.fields.get("served").setBoolean(v,i==7);
 var seat=v.getClass().getDeclaredField("seat");seat.setAccessible(true);seat.set(v,e.blockPosition());
 ((java.util.Map)Orders.visits).put(e.getUUID(),v);
 }
 m.clicked(7,0,input,p);
 System.out.println("QUEUE TEST "+Orders.list(p).size()+" first="+Orders.list(p).getFirst().seconds());
 m.clicked(42,0,input,p);System.out.println("QUEUE PAGE "+m.page+" rows="+java.util.Arrays.stream(m.shown).filter(java.util.Objects::nonNull).count());
 m.clicked(38,0,input,p);
 }
 if(tick==31){
 System.out.println("QUEUE BEFORE "+Orders.list(p).size());
 m.clicked(7,0,input,p);System.out.println("QUEUE MARK "+Orders.marks.size()+" closed="+(p.containerMenu!=m));
 Orders.visits.clear();
 }
 }catch(Throwable e){e.printStackTrace();done=true;}
 });
 }
}



