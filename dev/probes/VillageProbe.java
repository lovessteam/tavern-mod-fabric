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
   if(snap<4 && tick>=new int[]{177,266,357,448}[snap]){snap++;net.minecraft.client.Screenshot.grab(c,false);}if(done){c.stop();return;}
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
  int i=0;
  for(var entry:Blueprints.plans.entrySet()){
   var plan=entry.getValue();if(!plan.id().equals("coach_house"))continue;
   var origin=table.offset(i==0?0:i==1?-18:16,0,0);
   p.teleportTo(l,origin.getX()+.5,origin.getY()+2,origin.getZ()+.5,java.util.Set.of(),180,10,false);
   for(int x=-plan.radius()-1;x<=plan.radius()+1;x++)for(int z=-1;z<=plan.depth();z++)
    l.setBlock(Blueprints.at(origin,Direction.NORTH,x,-1,z),net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(),2,512);
   var obstacle=origin.north().above();
   l.setBlock(obstacle,net.minecraft.world.level.block.Blocks.DIAMOND_BLOCK.defaultBlockState(),2,512);
   if(Blueprints.place(p,plan,origin,Direction.NORTH)||!l.getBlockState(obstacle).is(net.minecraft.world.level.block.Blocks.DIAMOND_BLOCK))throw new AssertionError("overlap");
   l.setBlock(obstacle,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),2,512);
   p.setItemInHand(h,new ItemStack(entry.getKey()));
   var hit=new BlockHitResult(Vec3.atCenterOf(origin),Direction.UP,origin,false);
   var cb=UseBlockCallback.EVENT.invoker();cb.interact(p,l,h,hit);
   if(!l.getBlockState(obstacle).isAir()||!Blueprints.pending.containsKey(p))throw new AssertionError("preview");
   p.setShiftKeyDown(true);System.out.println("VILLAGE shift "+p.isShiftKeyDown()+" dir "+p.getDirection());cb.interact(p,l,h,hit);p.setShiftKeyDown(false); if(l.getBlockState(obstacle).isAir()){System.out.println("VILLAGE blocked "+l.getEntitiesOfClass(net.minecraft.world.entity.Entity.class,new AABB(origin).inflate(16)));}
   for(var piece:plan.blocks()){
    var pos=Blueprints.at(origin,Direction.NORTH,piece.x(),piece.y(),piece.z());
    if(!l.getBlockState(pos).is(piece.state().getBlock()))throw new AssertionError("missing "+piece+" at "+pos);
   }
   System.out.println("VILLAGE OK "+plan.id()+" "+plan.blocks().size());i++;
  }
  p.setItemInHand(h,ItemStack.EMPTY);
 }
 if(tick==85)for(var plan:Blueprints.plans.values())if(plan.id().equals("coach_house"))for(var piece:plan.blocks()){
  var pos=Blueprints.at(table,Direction.NORTH,piece.x(),piece.y(),piece.z());
  if(!l.getBlockState(pos).is(piece.state().getBlock()))throw new AssertionError("lost "+piece);
 }
 if(tick==90){
  int checked=0;
  for(var plan:Blueprints.plans.values())if(plan.id().equals("coach_house"))for(var piece:plan.blocks()){
   if(!piece.state().is(net.minecraft.world.level.block.Blocks.CHEST))continue;
   var pos=Blueprints.at(table,Direction.NORTH,piece.x(),piece.y(),piece.z());
   var chest=(Container)l.getBlockEntity(pos);
   int stacks=0;
   for(int j=0;j<chest.getContainerSize();j++)if(!chest.getItem(j).isEmpty())stacks++;
   if(stacks<3||!l.isEmptyBlock(pos.above()))throw new AssertionError("bad loot "+pos);
   System.out.println("VILLAGE chest "+pos+" stacks "+stacks);checked++;
  }
  if(checked!=6)throw new AssertionError("chests "+checked);
 }
 if(tick==80)photo(p,3.2,7.05,-5,270,18);
 if(tick==192)p.openMenu((MenuProvider)l.getBlockEntity(Blueprints.at(table,Direction.NORTH,6,6,4)));
 if(tick==270)p.closeContainer();
 if(tick==280)photo(p,0,7.15,-3,180,7);
 if(tick==372)photo(p,3.2,7.25,-5,246,14);
 if(tick>470)done=true;
 }catch(Throwable e){e.printStackTrace();done=true;}
 });}
 void photo(net.minecraft.server.level.ServerPlayer p,double x,double y,double z,float yaw,float pitch){
  p.getAbilities().flying=true;p.onUpdateAbilities();
  p.teleportTo(p.level(),table.getX()+.5+x,table.getY()+y,table.getZ()+.5+z,java.util.Set.of(),yaw,pitch,false);
 }
}





