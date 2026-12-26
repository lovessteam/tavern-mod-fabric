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
public class BellProbe implements ClientModInitializer {
 BlockPos table; boolean started;volatile int tick;volatile boolean done;
 public void onInitializeClient(){
  ClientTickEvents.END_CLIENT_TICK.register(c->{
   if(tick==80||tick==104)net.minecraft.client.Screenshot.grab(c,false);if(done){c.stop();return;}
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
 var B=net.minecraft.world.level.block.Blocks.DARK_OAK_PLANKS;
 table=p.blockPosition().above(1);
 for(int x=-3;x<=3;x++)for(int y=-2;y<=3;y++)for(int z=-1;z<=4;z++){
 var block=z==-1?(Math.abs(x)==1?net.minecraft.world.level.block.Blocks.STRIPPED_SPRUCE_LOG:B):y==-2?B:net.minecraft.world.level.block.Blocks.AIR;
 l.setBlock(table.offset(x,y,z),block.defaultBlockState(),3,512);}
 for(int x=-2;x<=2;x++)l.setBlock(table.offset(x,-1,0),TavernBlocks.BAR_COUNTER.defaultBlockState(),3,512);
 for(int x:new int[]{-1,1})l.setBlock(table.offset(x,0,0),WallLamp.lamp.defaultBlockState(),3,512);
 l.setBlock(table,ServiceBell.bell.defaultBlockState(),3,512);
 p.teleportTo(l,table.getX()+.5,table.getY()-1,table.getZ()+1.86,java.util.Set.of(),180,15,false);}
 if(tick>=45)p.setItemInHand(h,ItemStack.EMPTY);
 if(tick==95||tick==110||tick==130){
  if(tick==130)p.setItemInHand(h,new ItemStack(GuestMenu.book));
  UseBlockCallback.EVENT.invoker().interact(p,l,h,new BlockHitResult(Vec3.atCenterOf(table),Direction.SOUTH,table,false));
 }
 if(tick==75||tick==96||tick==120||tick==131||tick==160)System.out.println("BELL "+tick+" "+l.getBlockState(table));
 if(tick==165){l.destroyBlock(table.below(),false,p,512);System.out.println("BELL support "+l.getBlockState(table));done=true;}
 }catch(Throwable e){e.printStackTrace();done=true;}
 });}}


