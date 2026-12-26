package ru.tavernmod;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
final class Sales {
 record Key(Level level,BlockPos pos){}
 record Offer(Player seller,ItemStack sample,int price,long until,Map<UUID,Long> quotes){}
 static final Map<Key,Offer> offers=new HashMap<>();
 static final Set<Item> food=Set.of(ModItems.BERRY_TART,ModItems.MEAT_PIE,ModItems.HONEY_BREAD,ModItems.TAVERN_STEW);
 static void msg(Player p,String k,Object...args){p.sendSystemMessage(Component.translatable("msg.tavern."+k,args));}
 static boolean coin(ItemStack s){return ItemStack.isSameItemSameComponents(s,new ItemStack(ModItems.TAVERN_COIN));}
 static boolean valid(Key k,Offer a){
  Player p=a.seller;
  return p.level()==k.level&&p.isAlive()&&!p.isRemoved()&&!p.isSpectator()&&p.distanceToSqr(Vec3.atCenterOf(k.pos))<=25&&k.level.getGameTime()<a.until&&k.level.getBlockState(k.pos).is(Decor.till)&&ItemStack.isSameItemSameComponents(p.getMainHandItem(),a.sample);
 }
 static int rate(Player p,ItemStack s){return food.contains(s.getItem())?TavernEconomy.foodPrice(p.getUUID()):TavernEconomy.drinkPrice(p.getUUID());}
 static void reprice(Player p){
  offers.replaceAll((k,a)->a.seller==p&&rate(p,a.sample)!=a.price?new Offer(p,a.sample,rate(p,a.sample),a.until,new HashMap<>()):a);
 }
 static void trade(Player p,Level l,BlockPos pos){
  Key k=new Key(l,pos.immutable());Offer a=offers.get(k);long now=l.getGameTime();
  if(a!=null&&!valid(k,a)){offers.remove(k);a=null;}
  ItemStack s=p.getMainHandItem();
  if(a==null){
   boolean meal=food.contains(s.getItem());
   if(!meal&&!Extra.drink(s)){msg(p,"sell_hint");return;}
   int price=Math.max(1,meal?TavernEconomy.foodPrice(p.getUUID()):TavernEconomy.drinkPrice(p.getUUID()));
   offers.put(k,new Offer(p,s.copyWithCount(1),price,now+1200,new HashMap<>()));
   msg(p,"offered",s.getDisplayName(),price);return;
  }
  if(rate(a.seller,a.sample)!=a.price){reprice(a.seller);a=offers.get(k);}if(a.seller==p){offers.remove(k);msg(p,"cancel");return;}
  if(!coin(s)||a.quotes.getOrDefault(p.getUUID(),-1L)<now){
   msg(p,"quote",a.sample.getDisplayName(),a.price,a.seller.getName());
   a.quotes.put(p.getUUID(),now+200);return;
  }
  if(s.getCount()<a.price){msg(p,"short",a.price);return;}
  Player seller=a.seller;ItemStack stock=seller.getMainHandItem();
  int dest=p.getInventory().getFreeSlot(),pay=seller.getInventory().getFreeSlot();
  if((dest<0&&s.getCount()>a.price)||(pay<0&&stock.getCount()>1)){msg(p,"full");return;}
  offers.remove(k);
  ItemStack payment=s.split(a.price),goods=stock.split(1);
  if(s.isEmpty())p.setItemInHand(InteractionHand.MAIN_HAND,goods);else p.getInventory().setItem(dest,goods);
  if(stock.isEmpty())seller.setItemInHand(InteractionHand.MAIN_HAND,payment);else seller.getInventory().setItem(pay,payment);
  TavernEconomy.recordOrder(seller.getUUID(),a.price,food.contains(goods.getItem()));
  TavernEconomy.recordExpense(p.getUUID(),a.price);
  Ambience.sound(l,pos,net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,.45f,1.55f);msg(p,"bought",goods.getDisplayName(),a.price);msg(seller,"sold",goods.getDisplayName(),a.price);
 }
 static void tip(Player p,Player to){
  int dest=to.getInventory().getFreeSlot();
  if(dest<0){msg(p,"full");return;}
  to.getInventory().setItem(dest,p.getMainHandItem().split(1));
  TavernEconomy.recordTip(to.getUUID(),1);TavernEconomy.recordExpense(p.getUUID(),1);
  Ambience.sound(p.level(),to.blockPosition(),net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,.45f,1.55f);msg(p,"tip_out",to.getName());msg(to,"tip_in",p.getName());
 }
 static void init(){Orders.init();GuestMenu.init();Checkout.init();
  ServerLifecycleEvents.SERVER_STOPPED.register(s->offers.clear());
  ServerTickEvents.END_LEVEL_TICK.register(l->offers.entrySet().removeIf(e->e.getKey().level==l&&!valid(e.getKey(),e.getValue())));
  UseBlockCallback.EVENT.register((p,l,h,hit)->{
   if(h!=InteractionHand.MAIN_HAND||p.isSpectator()||!l.getBlockState(hit.getBlockPos()).is(Decor.till))return InteractionResult.PASS;
   if(p.isShiftKeyDown()&&!p.getMainHandItem().isEmpty())return InteractionResult.PASS; if(!l.isClientSide()){var pos=hit.getBlockPos();if(p.getMainHandItem().isEmpty()&&(p.isShiftKeyDown()||!offers.containsKey(new Key(l,pos))))TillMenu.open(p,pos);else trade(p,l,pos);}
   return InteractionResult.SUCCESS;
  });
  UseEntityCallback.EVENT.register((p,l,h,e,hit)->{
   if(h!=InteractionHand.MAIN_HAND||!(e instanceof Player to)||p==to||p.isSpectator()||to.isSpectator()||!to.isAlive()||!p.isShiftKeyDown()||!coin(p.getMainHandItem()))return InteractionResult.PASS;
   if(!l.isClientSide()&&p.distanceToSqr(to)<=25)tip(p,to);
   return InteractionResult.SUCCESS;
  });
 }
}





