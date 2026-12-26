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
public class ShelfProbe implements ClientModInitializer {
 BlockPos table; boolean started;volatile int tick;volatile boolean done;
 public void onInitializeClient(){
  ClientTickEvents.END_CLIENT_TICK.register(c->{
   if(tick==100)net.minecraft.client.Screenshot.grab(c,false);if(done){c.stop();return;}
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
 for(int x:new int[]{-1,1})l.setBlock(table.offset(x,0,0),WallLamp.lamp.defaultBlockState(),3,512);
 l.setBlock(table,DishShelf.rack.defaultBlockState(),3,512);
 p.teleportTo(l,table.getX()+.5,table.getY()-1,table.getZ()+1.75,java.util.Set.of(),180,5,false);
 p.setItemInHand(h,ItemStack.EMPTY);}
 var cb=UseBlockCallback.EVENT.invoker();var hit=new BlockHitResult(Vec3.atCenterOf(table),Direction.SOUTH,table,false);
 if(tick==50){
  p.setItemInHand(h,new ItemStack(Items.BOWL,9));
  for(int i=0;i<9;i++){
   var drops=net.minecraft.world.level.block.Block.getDrops(l.getBlockState(table),l,table,null);
   check(drops.stream().filter(s->s.is(Items.BOWL)).mapToInt(ItemStack::getCount).sum()==i,"drops "+i);
   cb.interact(p,l,h,hit);
  }
  check(p.getMainHandItem().getCount()==1,"full");
  p.setItemInHand(h,ItemStack.EMPTY);
 }
 if(tick==135){
  cb.interact(p,l,h,hit);check(p.getMainHandItem().is(Items.BOWL),"take");
  var oven=table.east();l.setBlock(oven,Kitchen.oven.defaultBlockState(),3,512);
  for(int i=0;i<3;i++){
   p.getInventory().clearContent();
   p.setItemInHand(h,new ItemStack(Items.BEEF));
   if(i>0){
    p.getInventory().setItem(9,new ItemStack(Items.CARROT));
    p.getInventory().setItem(10,new ItemStack(Items.POTATO));
   }
   if(i==2)p.getInventory().setItem(11,new ItemStack(Items.BOWL));
   cb.interact(p,l,h,new BlockHitResult(Vec3.atCenterOf(oven),Direction.SOUTH,oven,false));
   var menu=(Kitchen.Menu)p.containerMenu;
   menu.clicked(8,0,net.minecraft.world.inventory.ContainerInput.PICKUP,p);
   check(l.getBlockState(table).getValue(DishShelf.COUNT)==(i==0?7:6),"stock "+i);
   check(l.getBlockState(oven).getValue(Kitchen.BATCH)==(i==0?0:1),"cook "+i);
   if(i==0)p.closeContainer();
   l.setBlock(oven,Kitchen.oven.defaultBlockState(),3,512);
  }
  l.destroyBlock(table.north(),false,p,512);
  check(l.getBlockState(table).isAir(),"support");
  System.out.println("SHELF PASS");done=true;
 }
 }catch(Throwable e){e.printStackTrace();done=true;}
 });}
 static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);System.out.println("SHELF "+what);}
}
