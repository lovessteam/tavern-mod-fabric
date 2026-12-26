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
import java.util.*;
public final class Decor extends HorizontalDirectionalBlock {
 static final BooleanProperty ACTIVE=BooleanProperty.create("active");
 static final Map<String,Decor> all=new LinkedHashMap<>();
 static Decor pool,till,stool,tap,lamp,corner,board,sign;
 static final int[] SECTORS={20,1,18,4,13,6,10,15,2,17,3,19,7,16,8,11,14,9,12,5};
 static final Map<net.minecraft.world.entity.player.Player,int[]> rounds=new WeakHashMap<>();
 static int points(double x,double y){
  double r=Math.hypot(x,y);
  if(r>0.42)return 0;
  if(r<.024)return 50;
  if(r<.05)return 25;
  int i=Math.floorMod((int)Math.floor(Math.atan2(x,y)*10/Math.PI+.5),20);
  return SECTORS[i]*(r>=.39?2:r>=.225&&r<.255?3:1);
 }
 @Override protected void onProjectileHit(Level l,BlockState s,net.minecraft.world.phys.BlockHitResult hit,net.minecraft.world.entity.projectile.Projectile projectile){
  if(this!=board||l.isClientSide()||!(projectile.getOwner() instanceof net.minecraft.world.entity.player.Player p))return;
  var side=hit.getDirection();var pos=hit.getBlockPos();
  if(side.getAxis()!=s.getValue(FACING).getAxis())return;
  var v=hit.getLocation();double x=v.x-pos.getX()-.5,z=v.z-pos.getZ()-.5;
  int score=points(switch(side){case NORTH->-x;case SOUTH->x;case EAST->-z;default->z;},v.y-pos.getY()-.5);
  Ambience.sound(l,pos,net.minecraft.sounds.SoundEvents.WOOD_HIT,.5f,1.2f);if(score==50)Ambience.sound(l,pos,net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,.42f,1.5f);int[] a=rounds.computeIfAbsent(p,key->new int[2]);a[0]++;a[1]+=score;
  p.sendSystemMessage(Component.translatable(a[0]==3?"msg.tavern.round":"msg.tavern.throw",a[0],score,a[1]));
  if(a[0]==3)rounds.remove(p);
 }
 final String name;
 Decor(String n,Properties p){
  super(p);name=n;registerDefaultState(defaultBlockState().setValue(FACING,Direction.NORTH).setValue(ACTIVE,n.equals("chandelier")));
 }
 protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,ACTIVE);}
  static Direction other(BlockState s){var d=s.getValue(FACING).getClockWise();return s.getValue(ACTIVE)?d.getOpposite():d;}
 public BlockState getStateForPlacement(BlockPlaceContext c){
  var s=defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());
  if(this==pool){
   var p=c.getClickedPos().relative(other(s));var l=c.getLevel();
   if(!l.isInWorldBounds(p)||!l.getWorldBorder().isWithinBounds(p)||!l.getBlockState(p).isAir()||!l.isUnobstructed(s,p,CollisionContext.empty()))return null;
  }
  return s;
 }
 public void setPlacedBy(Level l,BlockPos p,BlockState s,net.minecraft.world.entity.LivingEntity who,ItemStack stack){
  if(this==pool&&!l.isClientSide())l.setBlock(p.relative(other(s)),s.setValue(ACTIVE,true),3,512);
 }
 protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess a,BlockPos p,Direction d,BlockPos n,BlockState next,net.minecraft.util.RandomSource rnd){
  if(this==pool&&d==other(s)&&(!next.is(pool)||next.getValue(FACING)!=s.getValue(FACING)||next.getValue(ACTIVE)==s.getValue(ACTIVE)))return Blocks.AIR.defaultBlockState();
  return super.updateShape(s,l,a,p,d,n,next,rnd);
 }
 public BlockState playerWillDestroy(Level l,BlockPos p,BlockState s,net.minecraft.world.entity.player.Player who){
  if(this==pool&&s.getValue(ACTIVE)&&!l.isClientSide()){
   var q=p.relative(other(s));var partner=l.getBlockState(q);
   if(partner.is(pool)&&!partner.getValue(ACTIVE)&&partner.getValue(FACING)==s.getValue(FACING))l.destroyBlock(q,!who.isCreative(),who,512);
  }
  return super.playerWillDestroy(l,p,s,who);
 }
 protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext ctx){
  return switch(name){
   case "dartboard","tavern_sign" -> s.getValue(FACING).getAxis()==Direction.Axis.Z?box(0,0,6.5,16,16,9.5):box(6.5,0,0,9.5,16,16);case "pool_table" -> box(0,0,0,16,13.1,16);case "cash_register" -> box(1,0,2,15,14,14);case "bar_stool" -> box(2,0,2,14,12,14);
   case "beer_tap" -> box(3,0,3,13,16,13);
   case "chandelier" -> box(1,2,1,15,16,15);
   default -> box(0,0,0,16,16,16);
  };
 }
 static Decor add(String n){
  var id=Identifier.fromNamespaceAndPath("tavern",n);
  var prop=Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion().strength(1.5f).setId(ResourceKey.create(Registries.BLOCK,id));
  if(n.equals("tavern_sign"))prop.lightLevel(s->s.getValue(ACTIVE)?8:0);if(n.equals("chandelier"))prop.lightLevel(s->s.getValue(ACTIVE)?14:0).noCollision();
  var b=Registry.register(BuiltInRegistries.BLOCK,id,new Decor(n,prop));
  Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(b,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix()));
  all.put(n,b);return b;
 }
 public static class Init implements ModInitializer {
 public void onInitialize(){
  pool=add("pool_table");Pool.init();till=add("cash_register");Sales.init();stool=add("bar_stool");tap=add("beer_tap");lamp=add("chandelier");corner=add("corner_counter");board=add("dartboard");sign=add("tavern_sign");
  CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB,Identifier.fromNamespaceAndPath("tavern","tavern"))).register(out->all.values().forEach(b->out.accept(b.asItem())));
  UseBlockCallback.EVENT.register((p,l,h,hit)->{
   if(h!=InteractionHand.MAIN_HAND||p.isSpectator()||!p.mayBuild()||p.isShiftKeyDown())return InteractionResult.PASS;
   var pos=hit.getBlockPos();var s=l.getBlockState(pos);var stack=p.getItemInHand(h);
   if(s.is(board)&&stack.isEmpty()){if(!l.isClientSide()){rounds.remove(p);p.sendSystemMessage(Component.translatable("msg.tavern.reset"));}return InteractionResult.SUCCESS;}if((s.is(lamp)||s.is(sign))&&stack.isEmpty()){
    if(!l.isClientSide()&&l.setBlock(pos,s.cycle(ACTIVE),3,512)){if(s.is(lamp))Ambience.lamp(l,pos,s.getValue(ACTIVE));else Ambience.sound(l,pos,net.minecraft.sounds.SoundEvents.WOODEN_BUTTON_CLICK_ON,.45f,.85f);}
    return InteractionResult.SUCCESS;
   }
   if(!s.is(tap))return InteractionResult.PASS;
   boolean filled=s.getValue(ACTIVE);
   if(!l.isClientSide()){
    if(!filled&&ItemStack.isSameItemSameComponents(stack,new ItemStack(ModItems.ALE))){
     if(l.setBlock(pos,s.cycle(ACTIVE),3,512)){stack.consume(1,p);Ambience.sound(l,pos,net.minecraft.sounds.SoundEvents.BARREL_OPEN,.42f,1.35f);}
    }else if(filled&&stack.isEmpty()){
     if(l.setBlock(pos,s.cycle(ACTIVE),3,512)){p.setItemInHand(h,new ItemStack(ModItems.ALE));Ambience.sound(l,pos,net.minecraft.sounds.SoundEvents.BOTTLE_FILL,.6f,.87f);}
    }else p.sendSystemMessage(Component.translatable(filled?"msg.tavern.tap_full":"msg.tavern.tap_empty"));
   }
   return InteractionResult.SUCCESS;
  });
 }
 }
}







