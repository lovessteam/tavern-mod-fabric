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
public class VillageProbe implements ClientModInitializer {
 BlockPos table; boolean started;int snap;volatile int tick;volatile boolean done;
 public void onInitializeClient(){
  ClientTickEvents.END_CLIENT_TICK.register(c->{
   if(snap<4 && tick>=new int[]{357,446,537,628}[snap]){snap++;net.minecraft.client.Screenshot.grab(c,false);}if(done){c.stop();return;}
   if(!started&&c.gui.screen() instanceof TitleScreen&&c.gui.overlay()==null){
    started=true;System.out.println("PROBE START");
    c.createWorldOpenFlows().createFreshLevel("Test"+System.currentTimeMillis(),new LevelSettings("Test",GameType.CREATIVE,new LevelSettings.DifficultySettings(Difficulty.PEACEFUL,false,false),true,WorldDataConfiguration.DEFAULT),new WorldOptions(21L,false,false),reg->reg.lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),c.gui.screen());
   }
  });
  ServerTickEvents.END_LEVEL_TICK.register(l->{
   if(done||l.players().isEmpty()||++tick<25)return;
 try{
 var p=l.players().getFirst();var h=InteractionHand.MAIN_HAND;
 if(tick==25){
  table=p.blockPosition().above(60); for(int xx=-28;xx<=26;xx++)for(int zz=-21;zz<=18;zz++)l.setBlock(table.offset(xx,0,zz),net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(),2,512);
  p.getAbilities().flying=true;p.onUpdateAbilities();
  p.teleportTo(l,table.getX()+.5,table.getY()+3,table.getZ()+.5,java.util.Set.of(),180,5,false);
 }
 if(tick==65){
  p.teleportTo(l,table.getX()+.5,table.getY()+1,table.getZ()+2.5,java.util.Set.of(),180,5,false);
  p.setGameMode(GameType.SURVIVAL);
  l.setBlock(table.above(),Decor.till.defaultBlockState(),2,512);
  openBuild(p);
  for(int j=1;j<=6;j++){
   click(p,j);
   if(((TillMenu)p.containerMenu).choice!=j-1)throw new AssertionError("selection");
  }
  click(p,1);click(p,38);openBuild(p);click(p,2);click(p,42);click(p,1);click(p,42);
  if(p.containerMenu instanceof TillMenu==false||!l.isEmptyBlock(table.above().north(2)))throw new AssertionError("free build");
  for(int j=0;j<6;j++)p.getInventory().setItem(9+j,new ItemStack(TillMenu.materials[j],TillMenu.prices[0][j]));
  p.getInventory().setItem(9,new ItemStack(Items.SPRUCE_LOG,31));
  p.getInventory().setItem(20,new ItemStack(Items.SPRUCE_LOG,35));
  l.setBlock(table.above().north(2),net.minecraft.world.level.block.Blocks.DIAMOND_BLOCK.defaultBlockState(),2,512);
  click(p,42);
  if(p.getInventory().getItem(9).getCount()!=31||!l.getBlockState(table.above().north(2)).is(net.minecraft.world.level.block.Blocks.DIAMOND_BLOCK))throw new AssertionError("blocked");
  l.setBlock(table.above().north(2),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),2,512);
  openBuild(p);click(p,38);openBuild(p);
  System.out.println("VILLAGE no free build, blocked site safe");
 }
 if(tick==310){p.closeContainer();openBuild(p);} if(tick==372){if(!(p.containerMenu instanceof TillMenu))openBuild(p);click(p,38);}
 if(tick==460){
  openBuild(p);click(p,42);
  for(int i=9;i<=14;i++)if(!p.getInventory().getItem(i).isEmpty())throw new AssertionError("payment "+i);
  if(p.getInventory().getItem(20).getCount()!=2)throw new AssertionError("change");
  for(var plan:Blueprints.plans.values())if(plan.id().equals("roadside_inn"))for(var piece:plan.blocks()){
   var pos=Blueprints.at(table.north(),Direction.NORTH,piece.x(),piece.y(),piece.z());
   if(!l.getBlockState(pos).is(piece.state().getBlock()))throw new AssertionError("lost "+piece);
  }
  System.out.println("VILLAGE survival build and split payment OK");
  for(int i=1;i<6;i++){
   var t=table.east(20).above(18*i);
   for(int x=-9;x<=9;x++)for(int d=0;d<=17;d++)l.setBlock(t.offset(x,0,-d),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),2,512);
   l.setBlock(t.above(),Decor.till.defaultBlockState(),2,512);
   p.teleportTo(l,t.getX()+.5,t.getY()+1,t.getZ()+.5,java.util.Set.of(),180,5,false);
   for(int j=0;j<6;j++){
    int n=TillMenu.prices[i][j];
    p.getInventory().setItem(9+j,new ItemStack(TillMenu.materials[j],Math.min(64,n)));
    p.getInventory().setItem(21+j,new ItemStack(TillMenu.materials[j],Math.max(0,n-64)));
   }
   TillMenu.open(p,t.above());click(p,8);click(p,i+1);click(p,38);
   TillMenu.open(p,t.above());click(p,8);
   var m=(TillMenu)p.containerMenu;
   if(m.choice!=i)throw new AssertionError("wrong site");
   var a=m.plan();click(p,42);
   for(var q:a.blocks())if(!l.getBlockState(Blueprints.at(t.north(),Direction.NORTH,q.x(),q.y(),q.z())).is(q.state().getBlock()))throw new AssertionError("missing "+a.id()+" "+q);
   System.out.println("VILLAGE OK "+a.id());
  }
  p.setGameMode(GameType.CREATIVE);
  photo(p,5,6,12,165,8);
 }
 if(tick==552)photo(p,0,2,-4,180,4);
 if(tick>650)done=true;
 }catch(Throwable e){e.printStackTrace();done=true;}
 });}
 void openBuild(net.minecraft.server.level.ServerPlayer p){
  TillMenu.open(p,table.above());click(p,8);
 }
 void click(net.minecraft.server.level.ServerPlayer p,int slot){
  ((TillMenu)p.containerMenu).clicked(slot,0,net.minecraft.world.inventory.ContainerInput.PICKUP,p);
 }
 void photo(net.minecraft.server.level.ServerPlayer p,double x,double y,double z,float yaw,float pitch){
  p.getAbilities().flying=true;p.onUpdateAbilities();
  p.teleportTo(p.level(),table.getX()+.5+x,table.getY()+y,table.getZ()+.5+z,java.util.Set.of(),yaw,pitch,false);
 }
}







