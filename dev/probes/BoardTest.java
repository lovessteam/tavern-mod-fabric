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
public class BoardTest implements ClientModInitializer {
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
 table=p.blockPosition().offset(0,3,2);
 l.setBlock(table,Decor.sign.defaultBlockState(),3,512);
 p.setItemInHand(h,ItemStack.EMPTY);
 UseBlockCallback.EVENT.invoker().interact(p,l,h,new BlockHitResult(Vec3.atCenterOf(table),Direction.NORTH,table,false));
 System.out.println("SIGN TEST "+l.getBlockState(table).getValue(Decor.ACTIVE));
 l.setBlock(table,Decor.board.defaultBlockState(),3,512);
 for(int j=1;j<=3;j++)l.setBlock(table.offset(0,0,-j),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3,512);
 }
 if(tick==26||tick==32||tick==38){
 var arrow=new net.minecraft.world.entity.projectile.arrow.Arrow(l,table.getX()+.5,table.getY()+.5,table.getZ()-1.5,new ItemStack(Items.ARROW),null);
 arrow.setOwner(p);arrow.setNoGravity(true);arrow.setDeltaMovement(0,0,2.4);l.addFreshEntity(arrow);
 }
 if(tick==30||tick==36||tick==43){
 System.out.println("BOARD TEST "+java.util.Arrays.toString(Decor.rounds.get(p)));
 if(tick==43){System.out.println("SECTORS "+Decor.points(0,.24)+" "+Decor.points(0,.4)+" "+Decor.points(0,0)+" "+Decor.points(.46,0));done=true;}
 }
 }catch(Throwable e){e.printStackTrace();done=true;}
 });
 }
}
