package ru.tavernmod;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.Display.ItemDisplay;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.*;
import java.lang.reflect.Method;
public final class Extra implements ModInitializer {
 static final String SEAT="tavern.seat31", GLASS="tavern.glass31";
 static final Set<String> drinks=Set.of("alcohol_bottle","berry_wine","cherry_liqueur","cider","jagermeister","mead","red_wine","rum","vodka","whiskey","ale","stout","lager","porter","wooden_mug","red_bull","sprite","double_cup","lean");
 static final Set<Entity> tracked=Collections.newSetFromMap(new IdentityHashMap<>());
 static Method access(Class<?> c,String name,Class<?>... args){
  try{Method m=c.getDeclaredMethod(name,args);m.setAccessible(true);return m;}catch(Exception ex){throw new IllegalStateException(ex);}
 }
 static final Method set=access(ItemDisplay.class,"setItemStack",ItemStack.class),get=access(ItemDisplay.class,"getItemStack"),marker=access(ArmorStand.class,"setMarker",boolean.class);
 static Object call(Method m,Object o,Object...args){
  try{return m.invoke(o,args);}catch(Exception ex){throw new IllegalStateException(ex);}
 }
 static boolean drink(ItemStack s){
  var id=BuiltInRegistries.ITEM.getKey(s.getItem());
  return id.getNamespace().equals("tavern")&&(drinks.contains(id.getPath())||Specials.menu.containsKey(id.getPath()));
 }
 static void setup(Entity e,String tag){
  e.addTag(tag);e.setSilent(true);e.setNoGravity(true);e.setPermanentlyInvulnerable(true);
 }
 static ItemStack contents(Entity e){return ((ItemStack)call(get,e)).copy();}
 public void onInitialize(){Ambience.init();
  ServerEntityEvents.ENTITY_LOAD.register((e,l)->{
   if((e instanceof ArmorStand && e.entityTags().contains(SEAT))||(e instanceof ItemDisplay && e.entityTags().contains(GLASS)))tracked.add(e);
  });
  ServerEntityEvents.ENTITY_UNLOAD.register((e,l)->tracked.remove(e));
  ServerLifecycleEvents.SERVER_STOPPED.register(s->tracked.clear());
  ServerTickEvents.END_LEVEL_TICK.register(l->{
   for(Entity e:List.copyOf(tracked)){
    if(e.level()!=l||e.isRemoved())continue;
    var pos=e.blockPosition();
    if(e instanceof ArmorStand){
     if(!e.isVehicle()||(!l.getBlockState(pos).is(TavernBlocks.TAVERN_CHAIR)&&!l.getBlockState(pos).is(Decor.stool))){e.ejectPassengers();e.discard();}
    }else if(!l.getBlockState(pos.below()).is(TavernBlocks.TAVERN_TABLE)&&!l.getBlockState(pos.below()).is(Decor.corner)){
     ItemStack s=contents(e);e.discard();Block.popResource(l,pos,s);
    }
   }
  });
  UseBlockCallback.EVENT.register((p,l,h,hit)->{
   if(h!=InteractionHand.MAIN_HAND||p.isSpectator()||!p.mayBuild())return InteractionResult.PASS;
   var pos=hit.getBlockPos();var state=l.getBlockState(pos);var stack=p.getItemInHand(h);
   if((state.is(TavernBlocks.TAVERN_CHAIR)||state.is(Decor.stool))&&stack.isEmpty()&&!p.isShiftKeyDown()&&!p.isPassenger()){
    if(!l.isClientSide()&&l.getBlockState(pos.above()).isAir()){
     for(Entity e:tracked)if(e.level()==l&&!e.isRemoved()&&e instanceof ArmorStand&&e.blockPosition().equals(pos))return InteractionResult.FAIL;
     ArmorStand seat=new ArmorStand(l,pos.getX()+.5,pos.getY()+(state.is(Decor.stool)?.75:.56),pos.getZ()+.5);
     setup(seat,SEAT);seat.setInvisible(true);call(marker,seat,true);
     if(l.addFreshEntity(seat)&&!p.startRiding(seat,true,false))seat.discard();
    }
    return InteractionResult.SUCCESS;
   }
   if((!state.is(TavernBlocks.TAVERN_TABLE)&&!state.is(Decor.corner))||!p.isShiftKeyDown()||(!stack.isEmpty()&&!drink(stack)))return InteractionResult.PASS;
   if(l.isClientSide())return InteractionResult.SUCCESS;
   var pt=hit.getLocation();
   double x=pos.getX()+(pt.x-pos.getX()<.5?.25:.75),z=pos.getZ()+(pt.z-pos.getZ()<.5?.25:.75);
   for(Entity e:tracked)if(e.level()==l&&e instanceof ItemDisplay&&!e.isRemoved()&&e.blockPosition().equals(pos.above())&&Math.abs(e.getX()-x)<.1&&Math.abs(e.getZ()-z)<.1){
    if(stack.isEmpty()){ItemStack s=contents(e);e.discard();p.setItemInHand(h,s);Ambience.sound(l,pos,net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,.24f,1.45f);}
    return InteractionResult.SUCCESS;
   }
   if(!stack.isEmpty()&&l.getBlockState(pos.above()).isAir()){
    var display=new ItemDisplay(EntityTypes.ITEM_DISPLAY,l);setup(display,GLASS);
    display.setPos(x,pos.getY()+1.5,z);call(set,display,stack.copyWithCount(1));
    if(l.addFreshEntity(display)){stack.consume(1,p);Ambience.sound(l,pos,net.minecraft.sounds.SoundEvents.ITEM_FRAME_ADD_ITEM,.35f,1.25f);}
    return InteractionResult.SUCCESS;
   }
   return InteractionResult.PASS;
  });
 }
}




