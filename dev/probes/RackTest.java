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
public class RackTest implements ClientModInitializer {
 BlockPos table; boolean started;volatile int tick;volatile boolean done;
 public void onInitializeClient(){
  ClientTickEvents.END_CLIENT_TICK.register(c->{
   if(tick==135||tick==185)net.minecraft.client.Screenshot.grab(c,false);if(done){c.stop();return;}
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
 for(int x:new int[]{-1,1})l.setBlock(table.offset(x,0,0),net.minecraft.world.level.block.Blocks.LANTERN.defaultBlockState(),3,512);
 l.setBlock(table,CueRack.rack.defaultBlockState(),3,512);
 p.teleportTo(l,table.getX()+.5,table.getY()-1,table.getZ()+1.47,java.util.Set.of(),180,5,false);
 p.setItemInHand(h,ItemStack.EMPTY);}
 var cb=UseBlockCallback.EVENT.invoker();var hit=new BlockHitResult(Vec3.atCenterOf(table),Direction.SOUTH,table,false);
 if(tick==90){
  for(int i=1;i<=5;i++){
   p.setItemInHand(h,new ItemStack(Pool.cue));cb.interact(p,l,h,hit);
   System.out.println("RACK insert "+i+" "+l.getBlockState(table)+" hand "+p.getMainHandItem());
  }
  p.setItemInHand(h,ItemStack.EMPTY);
 }
 if(tick==150){cb.interact(p,l,h,hit);System.out.println("RACK take "+l.getBlockState(table)+" hand "+p.getMainHandItem());}
 if(tick==200){  for(int i=0;i<=4;i++){
   var pos=table.offset(i-2,1,0);
   l.setBlock(pos,CueRack.rack.defaultBlockState().setValue(CueRack.COUNT,i),3,512);
   var drops=net.minecraft.world.level.block.Block.getDrops(l.getBlockState(pos),l,pos,null);
   System.out.println("RACK check "+i+" got "+drops.stream().filter(s->s.is(Pool.cue)).count());
  }
  l.destroyBlock(table.north(),false,p,512);
  System.out.println("RACK support "+l.getBlockState(table)+" drops "+l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(table).inflate(1)).stream().map(e->e.getItem().toString()).toList());done=true;}
 }catch(Throwable e){e.printStackTrace();done=true;}
 });}}

