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
public class PriceTest implements ClientModInitializer {
 BlockPos table; boolean started;volatile int tick;volatile boolean done;
 public void onInitializeClient(){
  ClientTickEvents.END_CLIENT_TICK.register(c->{
   if(tick==45)net.minecraft.client.Screenshot.grab(c,false);if(done){c.stop();return;}
   if(!started&&c.gui.screen() instanceof TitleScreen&&c.gui.overlay()==null){
    started=true;System.out.println("PROBE START");
    c.createWorldOpenFlows().createFreshLevel("Test"+System.currentTimeMillis(),new LevelSettings("Test",GameType.SURVIVAL,new LevelSettings.DifficultySettings(Difficulty.PEACEFUL,false,false),true,WorldDataConfiguration.DEFAULT),new WorldOptions(21L,false,false),WorldPresets::createNormalWorldDimensions,c.gui.screen());
   }
  });
  ServerTickEvents.END_LEVEL_TICK.register(l->{
   if(done||l.players().isEmpty()||++tick<25)return;
 try{
 var p=l.players().getFirst();var h=InteractionHand.MAIN_HAND;
 var b=p.blockPosition().offset(1,1,0);var cb=UseBlockCallback.EVENT.invoker();var hit=new BlockHitResult(Vec3.atCenterOf(b),Direction.UP,b,false);if(tick==25){l.setBlock(b,Decor.till.defaultBlockState(),3,512);p.setItemInHand(h,ItemStack.EMPTY);cb.interact(p,l,h,hit);return;}if(tick<65)return;var m=(TillMenu)p.containerMenu;m.clicked(14,0,net.minecraft.world.inventory.ContainerInput.PICKUP,p);m.clicked(6,0,net.minecraft.world.inventory.ContainerInput.PICKUP,p);m.clicked(13,0,net.minecraft.world.inventory.ContainerInput.QUICK_MOVE,p);System.out.println("PRICE TEST "+TavernEconomy.drinkPrice(p.getUUID())+" "+TavernEconomy.foodPrice(p.getUUID())+" empty "+p.getMainHandItem().isEmpty());p.closeContainer();var q=new net.minecraft.server.level.ServerPlayer(l.getServer(),l,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"Buyer"),net.minecraft.server.level.ClientInformation.createDefault()){
 @Override public void sendSystemMessage(net.minecraft.network.chat.Component m){System.out.println("BUYER "+m.getString());}
 };
 q.setPos(p.position());
 l.setBlock(b,Decor.till.defaultBlockState(),3,512);

 p.setItemInHand(h,new ItemStack(ModItems.ALE));q.setItemInHand(h,new ItemStack(ModItems.TAVERN_COIN,5));
 cb.interact(p,l,h,hit);cb.interact(q,l,h,hit);
 TavernEconomy.changePrice(p.getUUID(),"drink",1);cb.interact(q,l,h,hit);System.out.println("QUOTE TEST "+q.getMainHandItem()+" "+p.getMainHandItem());
 cb.interact(q,l,h,hit);
 System.out.println("TRADE TEST "+q.getMainHandItem()+" "+p.getMainHandItem());
 p.setShiftKeyDown(true);
 net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(p,l,h,q,null);
 System.out.println("TIP TEST "+p.getMainHandItem()+" "+q.getInventory().getItem(1));
 p.setShiftKeyDown(false);p.setItemInHand(h,new ItemStack(ModItems.BERRY_TART));cb.interact(p,l,h,hit);cb.interact(p,l,h,hit);
 System.out.println("CANCEL TEST "+Sales.offers.size());
 }catch(Throwable e){e.printStackTrace();}finally{if(tick>=65)done=true;}
 });
 }
}

