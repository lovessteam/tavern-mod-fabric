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
public class KitchenProbe implements ClientModInitializer {
 BlockPos table; boolean started;volatile int tick;volatile boolean done;
 public void onInitializeClient(){
  ClientTickEvents.END_CLIENT_TICK.register(c->{
   if(tick==209||tick==277||tick==330)net.minecraft.client.Screenshot.grab(c,false);if(done){c.stop();return;}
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
  for(int x=-4;x<=4;x++)for(int y=-2;y<=4;y++)for(int z=-1;z<=5;z++){
   var b=z==-1?(Math.abs(x)==2?net.minecraft.world.level.block.Blocks.STRIPPED_SPRUCE_LOG:B):y==-1?B:net.minecraft.world.level.block.Blocks.AIR;
   l.setBlock(table.offset(x,y,z),b.defaultBlockState(),3,512);
  }
  for(int x=-3;x<=3;x++)l.setBlock(table.offset(x,-1,0),TavernBlocks.BAR_COUNTER.defaultBlockState(),3,512);
  for(int x:new int[]{-1,2})l.setBlock(table.offset(x,1,0),WallLamp.lamp.defaultBlockState(),3,512);
  l.setBlock(table,Kitchen.oven.defaultBlockState(),3,512);
  l.setBlock(table.east(),Kitchen.tray.defaultBlockState(),3,512);
  l.setBlock(table.west(),ServiceBell.bell.defaultBlockState(),3,512);
  p.teleportTo(l,table.getX()+1,table.getY(),table.getZ()+2.85,java.util.Set.of(),180,28,false);
 }
 var tray=table.east();
 var inv=p.getInventory();
 var cb=UseBlockCallback.EVENT.invoker();
 var hit=new BlockHitResult(Vec3.atCenterOf(table),Direction.SOUTH,table,false);
 if(tick==34){
  inv.clearContent();cb.interact(p,l,h,hit);
  var menu=(Kitchen.Menu)p.containerMenu;
  menu.clicked(8,0,net.minecraft.world.inventory.ContainerInput.PICKUP,p);
  check(l.getBlockState(table).getValue(Kitchen.BATCH)==0,"missing ingredients");
  p.closeContainer();
  int n=9;
  for(var recipe:Kitchen.recipes)for(Item item:recipe.ingredients())inv.setItem(n++,new ItemStack(item));
  cb.interact(p,l,h,hit);
 }
 if(tick==90){
  var m=(Kitchen.Menu)p.containerMenu;m.clicked(8,0,net.minecraft.world.inventory.ContainerInput.PICKUP,p);
  check(l.getBlockState(table).getValue(Kitchen.BATCH)==1,"stew started");
  m.clicked(8,0,net.minecraft.world.inventory.ContainerInput.PICKUP,p);
  check(Checkout.take(Checkout.copy(p),Items.BEEF,1),"stale menu ignored");
  for(int i=1;i<4;i++){p.setItemInHand(h,new ItemStack(Kitchen.recipes[i].meal()));cb.interact(p,l,h,new BlockHitResult(Vec3.atCenterOf(tray),Direction.UP,tray,false));}
  check(l.getBlockState(tray).getValue(Kitchen.PLATES)==14,"three plated dishes");
  for(int i=0;i<4;i++){
   for(int phase=1;phase<=5;phase++){
    var s=Kitchen.oven.defaultBlockState().setValue(Kitchen.BATCH,i*5+phase);
    var drops=net.minecraft.world.level.block.Block.getDrops(s,l,table,null);
    check(drops.size()==1+(phase==5?1:Kitchen.recipes[i].ingredients().length),"drops "+i+"/"+phase);
   }
  }
 }
 if(tick==262){
  check(l.getBlockState(tray).getValue(Kitchen.PLATES)==15,"automatic plating");
  check(l.getBlockState(table).getValue(Kitchen.BATCH)==0,"oven returned to idle");
  p.teleportTo(l,table.getX()+1.5,table.getY(),table.getZ()+2.1,java.util.Set.of(),180,53,false);
 }
 if(tick==292){
  p.setItemInHand(h,new ItemStack(ModItems.MEAT_PIE));
  cb.interact(p,l,h,new BlockHitResult(Vec3.atCenterOf(tray),Direction.UP,tray,false));
  check(p.getMainHandItem().is(ModItems.MEAT_PIE),"duplicate refused");
  p.setItemInHand(h,ItemStack.EMPTY);
  for(int i=0;i<4;i++){
   var at=new Vec3(tray.getX()+.25+.5*(i%2),tray.getY()+.25,tray.getZ()+.25+.5*(i/2));
   cb.interact(p,l,h,new BlockHitResult(at,Direction.UP,tray,false));
   check(l.getBlockState(tray).getValue(Kitchen.PLATES)==(15&~((1<<(i+1))-1)),"picked quadrant "+i);
   check(p.getMainHandItem().is(Kitchen.recipes[i].meal()),"selected "+i);
   p.setItemInHand(h,ItemStack.EMPTY);
  }
  l.setBlock(tray,Kitchen.tray.defaultBlockState().setValue(Kitchen.PLATES,15),3,512);
  var baking=Kitchen.oven.defaultBlockState().setValue(Kitchen.BATCH,9);
  l.setBlock(table,baking,3,512);
  Kitchen.oven.tick(baking,l,table,l.getRandom());
  check(l.getBlockState(table).getValue(Kitchen.BATCH)==10,"occupied tray holds pie in oven");
  p.teleportTo(l,table.getX()+1,table.getY(),table.getZ()+2.85,java.util.Set.of(),180,28,false);
 }
 if(tick==344){
  cb.interact(p,l,h,hit);
  check(p.getMainHandItem().is(ModItems.MEAT_PIE),"manual collection");
  l.destroyBlock(tray.below(),false,p,512);
  check(l.getBlockState(tray).isAir(),"support removed");
  for(int i=1;i<4;i++){
   cb.interact(p,l,h,hit);
   ((Kitchen.Menu)p.containerMenu).clicked(9*i,0,net.minecraft.world.inventory.ContainerInput.PICKUP,p);
   check(l.getBlockState(table).getValue(Kitchen.BATCH)==5*i+1,"recipe "+i);
   l.setBlock(table,Kitchen.oven.defaultBlockState(),3,512);
  }
  System.out.println("KITCHEN PASS");done=true;
 }
 }catch(Throwable e){e.printStackTrace();done=true;}
 });}
 static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);System.out.println("KITCHEN "+name);}
}


