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
public final class WallLamp extends HorizontalDirectionalBlock {
 static final BooleanProperty LIT=BooleanProperty.create("lit");
 static WallLamp lamp;
 public WallLamp(Properties props){
  super(props);
  registerDefaultState(defaultBlockState().setValue(FACING,Direction.SOUTH).setValue(LIT,true));
 }
 protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,LIT);}
 protected boolean canSurvive(BlockState s,LevelReader l,BlockPos p){
  Direction d=s.getValue(FACING);BlockPos back=p.relative(d.getOpposite());
  return l.getBlockState(back).isFaceSturdy(l,back,d);
 }
 public BlockState getStateForPlacement(BlockPlaceContext c){
  Direction d=c.getClickedFace();
  if(d.getAxis()==Direction.Axis.Y)return null;
  var s=defaultBlockState().setValue(FACING,d);
  return canSurvive(s,c.getLevel(),c.getClickedPos())?s:null;
 }
 protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess a,BlockPos p,Direction d,BlockPos n,BlockState next,net.minecraft.util.RandomSource rnd){
  if(d==s.getValue(FACING).getOpposite()&&!canSurvive(s,l,p))return Blocks.AIR.defaultBlockState();
  return super.updateShape(s,l,a,p,d,n,next,rnd);
 }
 protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext ctx){
  return switch(s.getValue(FACING)){
   case SOUTH->box(4,1,0,12,16,11);
   case NORTH->box(4,1,5,12,16,16);
   case EAST->box(0,1,4,11,16,12);
   default->box(5,1,4,16,16,12);
  };
 }
 public static class Init implements ModInitializer {
 public void onInitialize(){
  var id=Identifier.fromNamespaceAndPath("tavern","wall_lamp");
  var props=Properties.ofFullCopy(Blocks.LANTERN).noOcclusion().lightLevel(s->s.getValue(LIT)?15:0).strength(1.5f).pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE).setId(ResourceKey.create(Registries.BLOCK,id));
  lamp=Registry.register(BuiltInRegistries.BLOCK,id,new WallLamp(props));
  Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(lamp,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix()));
  CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB,Identifier.fromNamespaceAndPath("tavern","tavern"))).register(out->out.accept(lamp.asItem()));
  UseBlockCallback.EVENT.register((p,l,h,hit)->{
   if(h!=InteractionHand.MAIN_HAND||p.isSpectator()||!p.mayBuild()||p.isShiftKeyDown())return InteractionResult.PASS;
   var pos=hit.getBlockPos();var s=l.getBlockState(pos);
   if(!s.is(lamp))return InteractionResult.PASS;

   if(!p.getMainHandItem().isEmpty())return InteractionResult.PASS;
   if(l instanceof net.minecraft.server.level.ServerLevel level){

    if(level.setBlock(pos,s.cycle(LIT),3,512)){
     boolean off=s.getValue(LIT);
     var d=s.getValue(FACING);
     Ambience.sound(l,pos,off?net.minecraft.sounds.SoundEvents.CANDLE_EXTINGUISH:net.minecraft.sounds.SoundEvents.COPPER_BULB_TURN_ON,.48f,1.15f);
     level.sendParticles(off?net.minecraft.core.particles.ParticleTypes.SMOKE:net.minecraft.core.particles.ParticleTypes.FLAME,
      pos.getX()+.5+d.getStepX()*.19,pos.getY()+.65,pos.getZ()+.5+d.getStepZ()*.19,5,.05,.04,.05,.01);
    }
   }
   return InteractionResult.SUCCESS;
  });
 }
 }
}
