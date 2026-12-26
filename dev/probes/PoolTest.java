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
public class PoolTest implements ClientModInitializer {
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
 if(tick==25){
 table=p.blockPosition().offset(1,1,0);l.setBlock(table,Decor.pool.defaultBlockState(),3,512);
 Decor.pool.setPlacedBy(l,table,Decor.pool.defaultBlockState(),p,ItemStack.EMPTY);System.out.println("POOL JOIN "+l.getBlockState(table.east()));p.setItemInHand(h,new ItemStack(Pool.cue));
 }
 var cb=UseBlockCallback.EVENT.invoker();var hit=new BlockHitResult(Vec3.atCenterOf(table.east()).add(.22,.32,.01),Direction.UP,table.east(),false);
 if(tick==25||tick==29)cb.interact(p,l,h,hit);
 if(tick==150){System.out.println("POOL CLEAN "+Pool.games.size()+" paired removed "+l.getBlockState(table.east()).isAir());done=true;return;}
 var g=Pool.games.get(new Pool.Key(l,table));
 if(tick==26){var b=table.above(2);l.setBlock(b,TavernBlocks.HOOKAH.defaultBlockState(),3,512);cb.interact(p,l,h,new BlockHitResult(Vec3.atCenterOf(b),Direction.UP,b,false));System.out.println("SMOKE START "+Ambience.smoke.size());} if(tick==92){System.out.println("SMOKE END "+Ambience.smoke.size()+" click "+g.clickAt+" rail "+g.railAt);Ambience.lamp(l,table,true);Ambience.lamp(l,table,false);}
 if(tick==106){System.out.println("POOL BREAK "+g.collisions+" left "+g.left()+" moving "+g.moving);p.setShiftKeyDown(true);cb.interact(p,l,h,hit);p.setShiftKeyDown(false);}
 if(tick==110){g.x[1]=0;g.z[1]=5.8;g.vz[1]=.55;g.shoot(p,-8,-6.4);}
 if(tick==145){System.out.println("POOL POCKET "+g.left()+" cue "+(g.ent[0]!=null));l.setBlock(table,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3,512);}
 if(tick>155)done=true;
 }catch(Throwable e){e.printStackTrace();done=true;}
 });
 }
}


