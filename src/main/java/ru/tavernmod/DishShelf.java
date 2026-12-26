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
public final class DishShelf extends HorizontalDirectionalBlock {
 static final IntegerProperty COUNT=IntegerProperty.create("bowls",0,8);
 static DishShelf rack;
 public DishShelf(Properties props){
  super(props);
  registerDefaultState(defaultBlockState().setValue(FACING,Direction.SOUTH).setValue(COUNT,0));
 }
 protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,COUNT);}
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
   case SOUTH->box(0,0,0,16,16,8);
   case NORTH->box(0,0,8,16,16,16);
   case EAST->box(0,0,0,8,16,16);
   default->box(8,0,0,16,16,16);
  };
 }
 @Override protected java.util.List<ItemStack> getDrops(BlockState state,net.minecraft.world.level.storage.loot.LootParams.Builder params){
  var drops=new java.util.ArrayList<>(super.getDrops(state,params));
  if(state.getValue(COUNT)>0)drops.add(new ItemStack(Items.BOWL,state.getValue(COUNT)));
  return drops;
 }
 public static class Init implements ModInitializer {
 public void onInitialize(){
  var id=Identifier.fromNamespaceAndPath("tavern","dish_shelf");
  var props=Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion().strength(1.5f).pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE).setId(ResourceKey.create(Registries.BLOCK,id));
  rack=Registry.register(BuiltInRegistries.BLOCK,id,new DishShelf(props));
  Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(rack,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix()));
  CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB,Identifier.fromNamespaceAndPath("tavern","tavern"))).register(out->out.accept(rack.asItem()));
  UseBlockCallback.EVENT.register((p,l,h,hit)->{
   if(h!=InteractionHand.MAIN_HAND||p.isSpectator()||!p.mayBuild()||p.isShiftKeyDown())return InteractionResult.PASS;
   var pos=hit.getBlockPos();var s=l.getBlockState(pos);
   if(!s.is(rack))return InteractionResult.PASS;
   var held=p.getItemInHand(h);
   if(!held.isEmpty()&&!held.is(Items.BOWL))return InteractionResult.PASS;
   if(!l.isClientSide()){
    int count=s.getValue(COUNT);
    boolean take=held.isEmpty();
    if(!take&&!ItemStack.isSameItemSameComponents(held,new ItemStack(Items.BOWL))){
     p.sendSystemMessage(Component.translatable("msg.tavern.bowl_custom"));
    }else if(take?count==0:count==8){
     p.sendSystemMessage(Component.translatable(take?"msg.tavern.shelf_empty":"msg.tavern.shelf_full"));
    }else if(l.setBlock(pos,s.setValue(COUNT,count+(take?-1:1)),3,512)){
     if(take)p.setItemInHand(h,new ItemStack(Items.BOWL));else held.consume(1,p);
     Ambience.sound(l,pos,net.minecraft.sounds.SoundEvents.WOOD_HIT,.55f,take?1.35f:.85f);
    }
   }
   return InteractionResult.SUCCESS;
  });
 }
 }
}




