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
public class DuelTest implements ClientModInitializer {
 net.minecraft.server.level.ServerPlayer q; BlockPos table; boolean started;int tick;volatile boolean done;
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
 if(tick==25){
 q=new net.minecraft.server.level.ServerPlayer(l.getServer(),l,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"Guest"),net.minecraft.server.level.ClientInformation.createDefault()){
 @Override public void sendSystemMessage(net.minecraft.network.chat.Component m){System.out.println("GUEST "+m.getString());}
 };
 q.setPos(p.position());table=p.blockPosition().offset(1,1,0);l.setBlock(table,Decor.pool.defaultBlockState(),3,512);
 Decor.pool.setPlacedBy(l,table,Decor.pool.defaultBlockState(),p,ItemStack.EMPTY);
 }
 var cb=UseBlockCallback.EVENT.invoker();var hit=new BlockHitResult(Vec3.atCenterOf(table).add(0,.32,.2),Direction.UP,table,false);
 var key=new Pool.Key(l,table);
 if(tick==25){
 for(var player:java.util.List.of(p,q)){
 player.setItemInHand(h,ItemStack.EMPTY);player.setShiftKeyDown(true);cb.interact(player,l,h,hit);
 player.setShiftKeyDown(false);player.setItemInHand(h,new ItemStack(Pool.cue));
 }
 var g=Pool.games.get(key);cb.interact(q,l,h,hit);System.out.println("DUEL joined="+g.duel()+" blocked="+(g.shots==0));
 cb.interact(p,l,h,hit);
 }
 var g=Pool.games.get(key);
 if(tick==85){
 System.out.println("DUEL passed="+(g.turn()==q)+" shots="+g.shots);
 g.x[1]=0;g.z[1]=6;g.vz[1]=.55;g.x[0]=-8;g.z[0]=0;
 cb.interact(q,l,h,hit);
 }
 if(tick==145){
 System.out.println("DUEL retained="+(g.turn()==q)+" score="+g.first+"-"+g.second);
 for(int i=2;i<7;i++){g.ent[i].discard();g.ent[i]=null;}
 g.before=5;g.settle(false);System.out.println("DUEL ended="+(!g.duel()));
 done=true;
 }
 }catch(Throwable e){e.printStackTrace();done=true;}
 });
 }
}
