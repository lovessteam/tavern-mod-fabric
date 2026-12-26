package ru.tavernmod;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
public final class ServiceBell extends HorizontalDirectionalBlock {
 static final BooleanProperty DOWN=BooleanProperty.create("pressed");
 static ServiceBell bell;
 public ServiceBell(Properties props){
  super(props);
  registerDefaultState(defaultBlockState().setValue(FACING,Direction.SOUTH).setValue(DOWN,false));
 }
 protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,DOWN);}
 protected boolean canSurvive(BlockState s,LevelReader l,BlockPos p){
  var below=l.getBlockState(p.below());
  return below.isFaceSturdy(l,p.below(),Direction.UP)||below.is(TavernBlocks.BAR_COUNTER)||below.is(Decor.corner)||below.is(TavernBlocks.TAVERN_TABLE);
 }
 public BlockState getStateForPlacement(BlockPlaceContext c){
  var s=defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());
  return canSurvive(s,c.getLevel(),c.getClickedPos())?s:null;
 }
 protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess a,BlockPos p,Direction d,BlockPos n,BlockState next,net.minecraft.util.RandomSource rnd){
  if(d==Direction.DOWN&&!canSurvive(s,l,p))return Blocks.AIR.defaultBlockState();
  return super.updateShape(s,l,a,p,d,n,next,rnd);
 }
 protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext ctx){
  return box(2,0,2,14,s.getValue(DOWN)?8:9.5,14);
 }
 protected void tick(BlockState s,net.minecraft.server.level.ServerLevel level,BlockPos p,net.minecraft.util.RandomSource r){
  if(s.getValue(DOWN))level.setBlock(p,s.setValue(DOWN,false),2,512);
 }
 static final java.util.Map<net.minecraft.world.entity.player.Player,Long> calls=new java.util.WeakHashMap<>();
 static void notifyHost(net.minecraft.server.level.ServerLevel level,net.minecraft.world.entity.player.Player p,BlockPos pos,ItemStack held){
  var data=held.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
  java.util.UUID id;
  try{id=java.util.UUID.fromString(data.getStringOr("tavern_owner",""));}
  catch(IllegalArgumentException ex){Sales.msg(p,"bell_bind");return;}
  if(id.equals(p.getUUID())){Sales.msg(p,"bell_self");return;}
  var host=level.getServer().getPlayerList().getPlayer(id);
  if(host==null||host.level()!=level||!host.isAlive()||host.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)>1024){
   Sales.msg(p,"bell_away");return;
  }
  if(calls.getOrDefault(host,0L)>level.getGameTime()){Sales.msg(p,"bell_wait");return;}
  calls.put(host,level.getGameTime()+100);
  Sales.msg(host,"bell_call",p.getName(),pos.getX(),pos.getY(),pos.getZ());
  Sales.msg(p,"bell_sent",host.getName());
 }
 public static class Init implements ModInitializer {
 public void onInitialize(){
  var id=Identifier.fromNamespaceAndPath("tavern","service_bell");
  var props=Properties.ofFullCopy(Blocks.GOLD_BLOCK).noOcclusion().strength(1.5f).pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE).setId(ResourceKey.create(Registries.BLOCK,id));
  bell=Registry.register(BuiltInRegistries.BLOCK,id,new ServiceBell(props));
  Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(bell,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix()));
  CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB,Identifier.fromNamespaceAndPath("tavern","tavern"))).register(out->out.accept(bell.asItem()));
  UseBlockCallback.EVENT.register((p,l,h,hit)->{
   if(h!=InteractionHand.MAIN_HAND||p.isSpectator()||p.isShiftKeyDown())return InteractionResult.PASS;
   var pos=hit.getBlockPos();var s=l.getBlockState(pos);
   if(!s.is(bell))return InteractionResult.PASS;


   var held=p.getMainHandItem();
   if(!held.isEmpty()&&!held.is(GuestMenu.book))return InteractionResult.PASS;
   if(l instanceof net.minecraft.server.level.ServerLevel level&&!s.getValue(DOWN)&&level.setBlock(pos,s.setValue(DOWN,true),2,512)){
    level.scheduleTick(pos,bell,20);
    Ambience.sound(l,pos,net.minecraft.sounds.SoundEvents.BELL_BLOCK,.6f,1.95f);
    level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,pos.getX()+.5,pos.getY()+.61,pos.getZ()+.5,4,.09,.04,.09,.012);
    if(held.is(GuestMenu.book))notifyHost(level,p,pos,held);
   }
   return InteractionResult.SUCCESS;
  });
 }
 }
}

