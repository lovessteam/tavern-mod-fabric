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
public class UpgradeTest implements ClientModInitializer {
 BlockPos table; boolean started;volatile int tick;volatile boolean done;
 public void onInitializeClient(){
  ClientTickEvents.END_CLIENT_TICK.register(c->{
   if(tick==50)net.minecraft.client.Screenshot.grab(c,false);if(done){c.stop();return;}
   if(!started&&c.gui.screen() instanceof TitleScreen&&c.gui.overlay()==null){
    started=true;System.out.println("PROBE START");
    c.createWorldOpenFlows().createFreshLevel("Test"+System.currentTimeMillis(),new LevelSettings("Test",GameType.SURVIVAL,new LevelSettings.DifficultySettings(Difficulty.PEACEFUL,false,false),true,WorldDataConfiguration.DEFAULT),new WorldOptions(21L,false,false),WorldPresets::createNormalWorldDimensions,c.gui.screen());
   }
  });
  ServerTickEvents.END_LEVEL_TICK.register(l->{
   if(done||l.players().isEmpty()||++tick<25)return;
 try{
 var p=l.players().getFirst();var u=p.getUUID();var h=InteractionHand.MAIN_HAND;
 if(tick==25){
 TavernEconomy.give(u,500);TavernEconomy.addReputation(u,26);
 var b=p.blockPosition().offset(1,1,0);l.setBlock(b,Decor.till.defaultBlockState(),3,512);p.setItemInHand(h,ItemStack.EMPTY);
 UseBlockCallback.EVENT.invoker().interact(p,l,h,new BlockHitResult(Vec3.atCenterOf(b),Direction.UP,b,false));return;
 }
 if(tick<30)return;
 var m=(TillMenu)p.containerMenu;
 var input=net.minecraft.world.inventory.ContainerInput.PICKUP;
 if(tick==30){m.clicked(37,0,input,p);System.out.println("CHECK RANK "+m.getContainer().getItem(28).getHoverName().getString()+" initial "+TavernEconomy.balance(u));}
 if(tick==70){
 m.clicked(42,0,input,p);m.clicked(43,0,input,p);
 System.out.println("CHECK CANCEL "+TavernEconomy.balance(u));
 for(int i=0;i<4;i++){m.clicked(37+i,0,input,p);m.clicked(43,0,input,p);m.clicked(43,0,input,p);System.out.println("CHECK PURCHASE "+TillMenu.types[i]+" lv "+TavernEconomy.upgradeLevel(u,TillMenu.types[i])+" balance "+TavernEconomy.balance(u));}
 m.clicked(40,0,input,p);m.clicked(43,0,input,p);
 System.out.println("CHECK LOW "+TavernEconomy.balance(u)+" expenses "+TavernEconomy.totalExpenses(u));
 p.closeContainer();done=true;
 }
 }catch(Throwable e){e.printStackTrace();done=true;}
 });
 }
}
