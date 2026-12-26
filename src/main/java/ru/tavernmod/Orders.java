package ru.tavernmod;
import java.util.*;
import java.lang.reflect.Field;
import net.minecraft.world.item.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
final class Orders {
 record Ticket(UUID id,Item item,int seconds,BlockPos pos){}
 record Mark(UUID id,long end){}
 static final Map<ServerPlayer,Mark> marks=new HashMap<>();
 static final Map<String,Field> fields=new HashMap<>();
 static Map<UUID,?> visits;
 @SuppressWarnings("unchecked")
 static void init(){
  try{
   var f=TavernVisitors.class.getDeclaredField("VISITS");f.setAccessible(true);visits=(Map<UUID,?>)f.get(null);
   var c=Class.forName("ru.tavernmod.TavernVisitors$Visit");
   for(var name:List.of("owner","seated","served","leaving","age","seatTime","order")){
    var member=c.getDeclaredField(name);member.setAccessible(true);fields.put(name,member);
   }
  }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
  ServerLifecycleEvents.SERVER_STOPPED.register(s->marks.clear());
  ServerTickEvents.END_SERVER_TICK.register(server->{
   for(var it=marks.entrySet().iterator();it.hasNext();){
    var a=it.next();var p=a.getKey();var mark=a.getValue();
    if(p.isRemoved()||!p.isAlive()||p.level().getGameTime()>=mark.end()){it.remove();continue;}
    if(p.level().getGameTime()%6!=0)continue;
    var e=p.level().getEntity(mark.id());
    if(e==null||!e.isAlive()||list(p).stream().noneMatch(t->t.id().equals(mark.id()))){it.remove();continue;}
    p.level().sendParticles(p,ParticleTypes.HAPPY_VILLAGER,false,false,e.getX(),e.getY()+e.getBbHeight()+.28,e.getZ(),4,.16,.08,.16,.01);
   }
  });
 }
 static Object read(Object o,String n){
  try{return fields.get(n).get(o);}catch(IllegalAccessException e){throw new IllegalStateException(e);}
 }
 static List<Ticket> list(Player p){
  var tickets=new ArrayList<Ticket>();
  for(var entry:visits.entrySet()){
   Object v=entry.getValue();
   if(!p.getUUID().equals(read(v,"owner"))||!(boolean)read(v,"seated")||(boolean)read(v,"served")||(boolean)read(v,"leaving")||!(read(v,"order") instanceof Item item))continue;
   var e=p.level().getEntity(entry.getKey());if(e==null||!e.isAlive())continue;
   int t=Math.max(0,((int)read(v,"age")-(int)read(v,"seatTime"))/20);
   tickets.add(new Ticket(entry.getKey(),item,t,e.blockPosition().immutable()));
  }
  tickets.sort(Comparator.comparingInt(Ticket::seconds).reversed().thenComparing(Ticket::id));return tickets;
 }
 static int count(Player p,Item item){
  int total=0;var inv=p.getInventory();for(int i=0;i<inv.getContainerSize();i++){var s=inv.getItem(i);if(s.is(item))total+=s.getCount();}return total;
 }
 static void mark(Player p,UUID id){
  if(!(p instanceof ServerPlayer player))return;
  for(var t:list(p))if(t.id().equals(id)){
   var pos=t.pos();marks.put(player,new Mark(id,p.level().getGameTime()+200));
   player.closeContainer();
   player.sendSystemMessage(TillMenu.text("locate",new ItemStack(t.item()).getHoverName(),pos.getX(),pos.getY(),pos.getZ()));return;
  }
  p.sendSystemMessage(TillMenu.text("gone"));
 }
}
