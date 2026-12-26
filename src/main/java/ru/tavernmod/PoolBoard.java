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
public final class PoolBoard extends HorizontalDirectionalBlock {
 static final IntegerProperty A=IntegerProperty.create("left_score",0,6), B=IntegerProperty.create("right_score",0,6);
 static PoolBoard board;
 public PoolBoard(Properties props){
  super(props);
  registerDefaultState(defaultBlockState().setValue(FACING,Direction.SOUTH).setValue(A,0).setValue(B,0));
 }
 protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,A,B);}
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
   case SOUTH->box(0,2,0,16,14,3);
   case NORTH->box(0,2,13,16,14,16);
   case EAST->box(0,2,0,3,14,16);
   default->box(13,2,0,16,14,16);
  };
 } protected void onPlace(BlockState s,Level l,BlockPos p,BlockState old,boolean moving){
  if(!l.isClientSide()&&!old.is(this))l.scheduleTick(p,this,1);
 }
 static Pool nearest(net.minecraft.server.level.ServerLevel l,BlockPos p){
  Pool best=null;double dist=144;
  for(Pool game:Pool.games.values()){
   if(game.l!=l||!l.hasChunkAt(game.pos))continue;
   var state=l.getBlockState(game.pos);
   if(!state.is(Decor.pool))continue;
   double d=Math.min(p.distSqr(game.pos),p.distSqr(game.pos.relative(Decor.other(state))));
   if(d<dist||d==dist&&(best==null||game.pos.compareTo(best.pos)<0)){dist=d;best=game;}
  }
  return best;
 }
 static int value(Pool g,boolean left){
  if(g==null)return 0;
  if(g.duel()||g.first+g.second>0)return left?g.first:g.second;
  if(g.host!=null)return 0;
  return left?6-g.left():g.left();
 }
 protected void tick(BlockState s,net.minecraft.server.level.ServerLevel l,BlockPos p,net.minecraft.util.RandomSource rnd){
  Pool g=nearest(l,p);
  var next=s.setValue(A,value(g,true)).setValue(B,value(g,false));
  if(next!=s)l.setBlock(p,next,2,512);
  l.scheduleTick(p,this,10);
 }
 public static class Init implements ModInitializer {
 public void onInitialize(){
  var id=Identifier.fromNamespaceAndPath("tavern","pool_board");
  var props=Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion().strength(1.5f).pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE).setId(ResourceKey.create(Registries.BLOCK,id));
  board=Registry.register(BuiltInRegistries.BLOCK,id,new PoolBoard(props));
  Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(board,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix()));
  CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB,Identifier.fromNamespaceAndPath("tavern","tavern"))).register(out->out.accept(board.asItem()));
  UseBlockCallback.EVENT.register((p,l,h,hit)->{
   if(h!=InteractionHand.MAIN_HAND||p.isSpectator()||!p.mayBuild()||p.isShiftKeyDown())return InteractionResult.PASS;
   var pos=hit.getBlockPos();var s=l.getBlockState(pos);
   if(!s.is(board))return InteractionResult.PASS;

   if(!p.getMainHandItem().isEmpty())return InteractionResult.PASS;
   if(l instanceof net.minecraft.server.level.ServerLevel level){
    Pool g=nearest(level,pos);
    if(g==null)Sales.msg(p,"board_idle");
    else if(g.duel())g.status(p);
    else if(g.host!=null)Sales.msg(p,"duel_waiting",g.host.getName());
    else Sales.msg(p,g.first+g.second>0?"board_final":"board_solo",value(g,true),value(g,false));
   }
   return InteractionResult.SUCCESS;
  });
 }
 }
}

