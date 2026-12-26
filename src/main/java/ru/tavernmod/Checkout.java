package ru.tavernmod;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;

final class Checkout {
 static final Map<UUID,Checkout> queue=new LinkedHashMap<>();
 static final Map<UUID,Integer> cooldown=new HashMap<>();
 final ServerPlayer guest,seller;
 final Map<Item,Integer> goods;
 final int total,deadline;
 BlockPos counter;
 int readyUntil;
 Checkout(ServerPlayer buyer,ServerPlayer host,Map<Item,Integer> cart,int amount){
  guest=buyer;seller=host;goods=new LinkedHashMap<>(cart);total=amount;deadline=time()+6000;
 }
 int time(){return seller.level().getServer().getTickCount();}
 static void init(){
  ServerLifecycleEvents.SERVER_STOPPED.register(s->{queue.clear();cooldown.clear();});
  ServerTickEvents.END_SERVER_TICK.register(s->{
   if(s.getTickCount()%20!=0)return;
   cooldown.values().removeIf(t->t<=s.getTickCount());
   queue.values().removeIf(o->{
    if(!o.live())return true;
    if(o.counter!=null&&!o.ready()){o.counter=null;Sales.msg(o.guest,"unready");Sales.msg(o.seller,"unready");}
    return false;
   });
  });
 }
 boolean live(){return !guest.isRemoved()&&!seller.isRemoved()&&guest.isAlive()&&seller.isAlive()&&!guest.isSpectator()&&!seller.isSpectator()&&guest.level()==seller.level()&&time()<deadline;}
 boolean ready(){return counter!=null&&time()<readyUntil&&near(seller,counter)&&seller.level().getBlockState(counter).is(Decor.till);}
 static boolean near(Player p,BlockPos pos){return p.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=36;}
 static List<Checkout> list(Player p){return queue.values().stream().filter(o->(o.guest==p||o.seller==p)&&o.live()).toList();}
 static void submit(GuestMenu m){
  if(!(m.viewer instanceof ServerPlayer p))return;
  var seller=p.level().getServer().getPlayerList().getPlayer(m.host);
  if(seller==null){Sales.msg(p,"offline");return;}
  request(m,seller);
 }
 static void request(GuestMenu m,ServerPlayer seller){
  var p=(ServerPlayer)m.viewer;
  if(m.bill<=0){p.sendSystemMessage(GuestMenu.tr("empty"));return;}
  if(seller==p||!seller.getUUID().equals(m.host)){Sales.msg(p,"self");return;}
  if(seller.level()!=p.level()||seller.isSpectator()||!seller.isAlive()||p.distanceToSqr(seller)>1024){Sales.msg(p,"offline");return;}
  if(queue.containsKey(p.getUUID())){Sales.msg(p,"exists");return;}
  int now=p.level().getServer().getTickCount();
  if(cooldown.getOrDefault(p.getUUID(),0)>now){Sales.msg(p,"slow");return;}
  Map<Item,Integer> cart=new LinkedHashMap<>();int sum=0;
  for(int j=0;j<m.goods.length;j++)if(m.goods[j]!=null&&m.qty[j]>0){
   cart.put(m.goods[j],m.qty[j]);sum+=Sales.rate(seller,new ItemStack(m.goods[j]))*m.qty[j];
  }
  if(sum!=m.bill){Sales.msg(p,"changed");return;}
  var o=new Checkout(p,seller,cart,sum);queue.put(p.getUUID(),o);cooldown.put(p.getUUID(),now+200);
  Sales.msg(seller,"incoming",p.getName(),sum);Sales.msg(p,"sent",seller.getName(),sum);
  Arrays.fill(m.qty,0);m.draw();
 }
 static ItemStack[] copy(Player p){
  ItemStack[] slots=new ItemStack[36];
  for(int i=0;i<36;i++)slots[i]=p.getInventory().getItem(i).copy();return slots;
 }
 static boolean take(ItemStack[] slots,Item item,int count){
  var sample=new ItemStack(item);
  for(var s:slots)if(ItemStack.isSameItemSameComponents(s,sample)){
   int q=Math.min(count,s.getCount());s.shrink(q);count-=q;if(count==0)return true;
  }
  return false;
 }
 static boolean add(Player p,ItemStack[] slots,Item item,int count){
  var sample=new ItemStack(item);int limit=p.getInventory().getMaxStackSize(sample);
  for(int pass=0;pass<2;pass++)for(int i=0;i<slots.length;i++){
   var s=slots[i];if(pass==0?!ItemStack.isSameItemSameComponents(s,sample):!s.isEmpty())continue;
   int q=Math.min(count,Math.max(0,limit-s.getCount()));if(q==0)continue;
   slots[i]=sample.copyWithCount(s.getCount()+q);count-=q;if(count==0)return true;
  }
  return false;
 }
 static void apply(Player p,ItemStack[] slots){
  var inv=p.getInventory();
  for(int i=0;i<36;i++)if(!ItemStack.matches(inv.getItem(i),slots[i]))inv.setItem(i,slots[i]);
  inv.setChanged();
 }
 boolean stock(ItemStack[] inv){for(var e:goods.entrySet())if(!take(inv,e.getKey(),e.getValue()))return false;return true;}
 void action(Player actor,BlockPos pos){
  if(!live()||queue.get(guest.getUUID())!=this||!near(actor,pos)||!actor.level().getBlockState(pos).is(Decor.till))return;
  var a=copy(seller);
  if(!stock(a)){Sales.msg(actor,"no_stock");return;}
  if(actor==seller){
   if(ready())return;
   counter=pos.immutable();readyUntil=time()+1200;
   Sales.msg(guest,"prepared",total,pos.getX(),pos.getY(),pos.getZ());Sales.msg(seller,"wait_pay");return;
  }
  if(actor!=guest||!ready()||!pos.equals(counter)){Sales.msg(actor,"wrong_till");return;}
  var b=copy(guest);
  if(!take(b,ModItems.TAVERN_COIN,total)){Sales.msg(guest,"short",total);return;}
  if(!add(seller,a,ModItems.TAVERN_COIN,total)){Sales.msg(guest,"full");return;}
  for(var e:goods.entrySet())if(!add(guest,b,e.getKey(),e.getValue())){Sales.msg(guest,"full");return;}
  queue.remove(guest.getUUID());apply(seller,a);apply(guest,b);
  TavernEconomy.recordOrder(seller.getUUID(),total,goods.keySet().stream().anyMatch(Sales.food::contains));
  TavernEconomy.recordExpense(guest.getUUID(),total);
  Sales.msg(seller,"paid_in",guest.getName(),total);Sales.msg(guest,"paid_out",total);
  Ambience.sound(seller.level(),pos,net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,.5f,1.3f);
 }
 void draw(TillMenu m){
  int i=0;
  for(var e:goods.entrySet())m.button(i++,e.getKey(),e.getValue(),"position",new ItemStack(e.getKey()).getHoverName(),e.getValue());
  m.button(28,Items.PLAYER_HEAD,1,"parties",guest.getName(),seller.getName());
  m.button(31,ModItems.TAVERN_COIN,1,"whole",total);
  m.button(34,Items.CLOCK,1,"time",(deadline-time()+19)/20);
  m.button(36,Items.OAK_DOOR,1,"back");m.button(38,Items.BARRIER,1,"reject");
  m.button(42,ready()?Items.EMERALD:Items.CHEST,1,m.owner==seller?(ready()?"waiting":"prepare"):(ready()?"pay":"notyet"),total);
  if(list(m.owner).size()>1)m.button(44,Items.ARROW,1,"another");
 }
 void click(TillMenu m,int slot){
  var p=m.owner;var all=list(p);
  if(!all.contains(this)||slot==36){m.current=null;return;}
  if(slot==44){m.current=all.get((all.indexOf(this)+1)%all.size());return;}
  if(slot==38){queue.remove(guest.getUUID());Sales.msg(guest,"revoked");Sales.msg(seller,"revoked");m.current=null;return;}
  if(slot==42&&(seller==p||ready()))action(p,m.till);
  if(!queue.containsValue(this))m.current=null;
 }
}
