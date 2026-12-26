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
public class CheckoutTest implements ClientModInitializer {
 BlockPos table; boolean started;int tick;volatile boolean done;
 public void onInitializeClient(){
  ClientTickEvents.END_CLIENT_TICK.register(c->{
   if(done){c.stop();return;}
   if(!started&&c.gui.screen() instanceof TitleScreen&&c.gui.overlay()==null){
    started=true;System.out.println("PROBE START");
    c.createWorldOpenFlows().createFreshLevel("Test"+System.currentTimeMillis(),new LevelSettings("Test",GameType.SURVIVAL,new LevelSettings.DifficultySettings(Difficulty.PEACEFUL,false,false),true,WorldDataConfiguration.DEFAULT),new WorldOptions(21L,false,false),WorldPresets::createNormalWorldDimensions,c.gui.screen());
   }
  });
  ServerTickEvents.END_LEVEL_TICK.register(l->{
   if(done||l.players().isEmpty()||++tick<25)return;
 try{
 var p=l.players().getFirst();var h=InteractionHand.MAIN_HAND;
 var q=new net.minecraft.server.level.ServerPlayer(l.getServer(),l,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"Buyer"),net.minecraft.server.level.ClientInformation.createDefault()){
 @Override public void sendSystemMessage(net.minecraft.network.chat.Component m){System.out.println("BUYER "+m.getString());}
 };
 q.setPos(p.position());var b=p.blockPosition().offset(1,1,0);
 l.setBlock(b,Decor.till.defaultBlockState(),3,512);
 var g=new GuestMenu(70,p.getInventory(),p,q.getUUID());g.qty[11]=1;g.qty[28]=2;g.draw();
 var a=p.getInventory();var d=q.getInventory();var coin=ModItems.TAVERN_COIN;
 d.setItem(1,new ItemStack(g.goods[11]));for(int i=2;i<=3;i++)d.setItem(i,new ItemStack(g.goods[28]));
 Checkout.request(g,q);var o=Checkout.queue.get(p.getUUID());int t=o.total;
 a.setItem(0,new ItemStack(coin,t-1));o.action(q,b);o.action(p,b);
 System.out.println("CART SHORT "+a.getItem(0)+" due "+t+" ready "+o.ready());
 a.setItem(0,new ItemStack(coin,t+9));o.action(p,b);o.action(p,b);
 System.out.println("CART FINAL "+a.getItem(0)+" "+a.getItem(1)+" "+a.getItem(2)+" "+a.getItem(3)+" seller "+d.getItem(0)+" queue "+Checkout.queue.size());
 }catch(Throwable e){e.printStackTrace();}finally{done=true;}
 });}}
