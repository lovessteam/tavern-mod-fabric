package ru.tavernmod;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class TillMenu extends ChestMenu {
 Checkout current; final Player owner;
 final Level level;
 final BlockPos till;
 static Component text(String key,Object...args){return Component.translatable("till.tavern."+key,args);}
 static void open(Player p,BlockPos b){
  p.openMenu(new SimpleMenuProvider((id,inv,user)->new TillMenu(id,inv,user,b),text("title")));
 }
 TillMenu(int id,Inventory inv,Player p,BlockPos b){
  super(MenuType.GENERIC_9x5,id,inv,new SimpleContainer(45),5);
  owner=p;level=p.level();till=b.immutable();refresh();
 }
 @Override public boolean stillValid(Player p){
  return p==owner&&p.level()==level&&!p.isSpectator()&&p.isAlive()&&p.distanceToSqr(Vec3.atCenterOf(till))<36&&level.getBlockState(till).is(Decor.till);
 }
 void button(int slot,Item item,int count,String key,Object...args){
  var s=new ItemStack(item,Math.max(1,Math.min(64,count)));
  if(key.equals("plus")||key.equals("minus"))s.set(DataComponents.ITEM_MODEL,net.minecraft.resources.Identifier.fromNamespaceAndPath("tavern","till_"+key));s.set(DataComponents.CUSTOM_NAME,text(key,args));getContainer().setItem(slot,s);
 }
 int selected=-1,quoted=-1;long expiry;
 static final String[] types={"tables","advertising","kitchen","cellar"};
 static final int[] levels={0,10,25,50,80};
 static final Item[] icons={TavernBlocks.TAVERN_TABLE.asItem(),Items.GOAT_HORN,ModItems.HONEY_BREAD,TavernBlocks.FERMENTING_BARREL.asItem()};
 void dashboard(UUID u){
  int rep=TavernEconomy.reputation(u),rank=0;
  while(rank<4&&rep>=levels[rank+1])rank++;
  button(28,Items.NETHER_STAR,rank+1,"rating",text("rank"+rank),rep);
  button(30,Items.EXPERIENCE_BOTTLE,1,rank==4?"legend":"next",rank==4?0:levels[rank+1]-rep);
  button(31,Items.PLAYER_HEAD,1,"guests",TavernVisitors.activeCount(u),TavernVisitors.seatedCount(u));
  button(32,Items.GOLD_NUGGET,1,"balance",TavernEconomy.balance(u));
  button(34,Items.CLOCK,1,"update");
  for(int i=0;i<4;i++){
   int lv=TavernEconomy.upgradeLevel(u,types[i]),price=TavernEconomy.upgradeCost(types[i],lv);
   button(37+i,icons[i],1,price<0?"max":"upgrade",text(types[i]),lv,price);
  }
  if(selected>=0&&level.getGameTime()<=expiry){
   button(42,Items.BARRIER,1,"cancel");
   button(43,Items.EMERALD,1,"confirm",text(types[selected]),quoted);
  }else selected=-1;
 }
 void select(int slot){
  var u=owner.getUUID();
  if(slot==43&&selected>=0&&level.getGameTime()<=expiry){
   String t=types[selected];selected=-1;
   int price=TavernEconomy.upgradeCost(t,TavernEconomy.upgradeLevel(u,t));
   if(price<0||price!=quoted){owner.sendSystemMessage(text("changed"));return;}
   if(TavernEconomy.purchaseUpgrade(u,t)){
    owner.sendSystemMessage(text("success",text(t),TavernEconomy.upgradeLevel(u,t)));
    Ambience.sound(level,till,net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,.54f,1.3f);
   }else owner.sendSystemMessage(text("poor",price));
   return;
  }
  selected=-1;
  if(slot>=37&&slot<=40){
   int i=slot-37;String t=types[i];
   int price=TavernEconomy.upgradeCost(t,TavernEconomy.upgradeLevel(u,t));
   if(price>0){selected=i;quoted=price;expiry=level.getGameTime()+300;owner.sendSystemMessage(text("choice",text(t),price));}
  }
 }
 @Override public void broadcastChanges(){
  if(owner!=null&&level.getGameTime()%20==0)refresh();
  super.broadcastChanges();
 }
 int page=-1;
 final UUID[] shown=new UUID[4];
 void tickets(){
  var list=Orders.list(owner);int last=Math.max(0,(list.size()-1)/4);page=Math.min(page,last);
  java.util.Arrays.fill(shown,null);
  for(int row=0;row<4&&page*4+row<list.size();row++){
   int index=page*4+row,slot=9*row;var t=list.get(index);shown[row]=t.id();
   int secs=t.seconds(),stock=Orders.count(owner,t.item());
   button(slot+1,Items.PLAYER_HEAD,index+1,"customer",index+1,t.pos().getX(),t.pos().getY(),t.pos().getZ());
   button(slot+2,t.item(),1,"wanted",new ItemStack(t.item()).getHoverName());
   button(slot+4,secs>=300?Items.REDSTONE:Items.CLOCK,1,secs>=300?"urgent":"age",secs/60,secs%60);
   button(slot+6,stock>0?Items.EMERALD:Items.BARRIER,1,stock>0?"available":"missing",stock);
   button(slot+7,Items.COMPASS,1,"track");
  }
  if(list.isEmpty())button(22,Items.PAPER,1,"empty");
  button(36,Items.OAK_DOOR,1,"back");
  if(page>0)button(38,Items.ARROW,1,"prev");
  button(40,Items.WRITABLE_BOOK,1,"page",page+1,last+1,list.size());
  if(page<last)button(42,Items.ARROW,1,"nextpage");
  button(44,Items.CLOCK,1,"update");
 }
 void browse(int slot){
  if(slot==36)page=-1;
  else if(slot==38&&page>0)page--;
  else if(slot==42)page++;
  else if(slot>=0&&slot<36&&slot%9==7&&shown[slot/9]!=null)Orders.mark(owner,shown[slot/9]);
 }
 boolean construction;
 static final Item[] materials={Items.SPRUCE_LOG,Items.COBBLESTONE,Items.GLASS,Items.IRON_INGOT,Items.GOLD_INGOT,Items.COAL};
 static final String[] buildings={"roadside_inn","garden_pavilion","market_stall","coach_house","bakery","stable"};
 static final int[][] prices={{64,64,32,16,8,16},{32,24,0,6,2,4},{16,12,0,4,2,2},{128,96,48,32,16,32},{44,48,12,10,4,16},{36,20,0,6,0,4}};
 int choice;
 int[] needed=prices[0];
 Blueprints.Plan plan(){
  return Blueprints.plans.values().stream().filter(a->a.id().equals(buildings[choice])).findFirst().orElseThrow();
 }
 void choose(int i){choice=i;needed=prices[i];}
 void startBuild(){
  selected=-1;construction=true;
  var mark=sites.get(owner);
  if(mark!=null)for(int i=0;i<buildings.length;i++)if(buildings[i].equals(mark.plan().id()))choose(i);
  if(site()==null)choose(0);
 }
 static final java.util.Map<Player,Blueprints.Mark> sites=new java.util.WeakHashMap<>();
 int stock(int i,boolean spend){
  var inv=owner.getInventory();
  int total=0;
  for(int j=0;j<36;j++){
   var stack=inv.getItem(j);
   if(!stack.is(materials[i])||stack.has(DataComponents.CUSTOM_NAME))continue;
   int take=Math.min(needed[i]-total,stack.getCount());
   total+=take;
   if(spend)stack.shrink(take);
   if(total==needed[i])break;
  }
  return total;
 }
 Blueprints.Mark site(){
  var mark=sites.get(owner);
  return mark!=null&&mark.plan()==plan()&&mark.world()==level&&mark.expires()>=level.getGameTime()
    &&mark.origin().equals(till.below().relative(mark.dir()))?mark:null;
 }
 void drawBuild(){
  for(int j=0;j<buildings.length;j++){
   String name=buildings[j];
   var entry=Blueprints.plans.entrySet().stream().filter(e->e.getValue().id().equals(name)).findFirst().orElseThrow();
   var a=entry.getValue();
   button(j+1,entry.getKey(),1,j==choice?"picked":"pick",new ItemStack(entry.getKey()).getHoverName(),a.radius()*2+1,a.depth(),a.height());
  }
  var a=plan();
  button(31,Items.MAP,1,"picked",Component.translatable("item.tavern."+a.id()+"_plan"),a.radius()*2+1,a.depth(),a.height());
  boolean ready=true;
  for(int i=0;i<needed.length;i++){
   if(needed[i]==0)continue;
   int have=stock(i,false),slot=10+i+(i>=3?1:0);
   boolean ok=have==needed[i];ready&=ok;
   button(slot,materials[i],needed[i],"material",new ItemStack(materials[i]).getHoverName(),have,needed[i]);
   button(slot+9,ok?Items.SLIME_BALL:Items.REDSTONE,ok?1:needed[i]-have,ok?"enough":"lack",needed[i]-have);
  }
  button(36,Items.OAK_DOOR,1,"back");
  button(38,Items.SPYGLASS,1,"preview");
  button(42,ready&&site()!=null?Items.EMERALD:Items.BARRIER,1,!ready?"bring":site()==null?"first":"construct");
 }
 void buildClick(int slot){
  if(slot>=1&&slot<=buildings.length){choose(slot-1);return;}
  if(slot==36){construction=false;return;}
  if(!(owner instanceof net.minecraft.server.level.ServerPlayer p)||!p.mayBuild()||!level.mayInteract(p,till))return;
  if(slot==38){
   var plan=plan();
   var dir=p.getDirection();var origin=till.below().relative(dir);
   sites.put(p,new Blueprints.Mark(plan,p.level(),origin,dir,level.getGameTime()+1200));
   p.closeContainer();
   Blueprints.outline(p.level(),plan,origin,dir);
   p.sendSystemMessage(text("return_build",plan.radius()*2+1,plan.depth(),plan.height()));
  }else if(slot==42){
   var mark=site();
   if(mark==null){p.sendSystemMessage(text("first"));return;}
   for(int i=0;i<needed.length;i++)if(stock(i,false)<needed[i]){p.sendSystemMessage(text("bring"));return;}
   sites.remove(p);
   p.closeContainer();
   if(Blueprints.build(p,mark.plan(),mark.origin(),mark.dir())){
    for(int i=0;i<needed.length;i++)stock(i,true);
    p.getInventory().setChanged();
   }
  }
 }
 void refresh(){
  UUID u=owner.getUUID();
  int food=TavernEconomy.foodPrice(u), drink=TavernEconomy.drinkPrice(u);
  getContainer().clearContent();if(construction){drawBuild();return;}if(current!=null){if(Checkout.list(owner).contains(current)){current.draw(this);return;}current=null;}if(page>=0){tickets();return;}dashboard(u);button(8,Items.SPRUCE_DOOR,1,"build");button(26,Items.CHEST,Math.max(1,Checkout.list(owner).size()),"cart",Checkout.list(owner).size());button(16,GuestMenu.book,1,"menu");button(7,Items.COMPASS,Math.max(1,Orders.list(owner).size()),"queue",Orders.list(owner).size());
  button(1,ModItems.MEAT_PIE,1,"meal",food);
  button(10,ModItems.ALE,1,"drink",drink);
  for(int j:new int[]{0,9}){
   button(j+3,Items.PAPER,1,"minus",1);
   button(j+2,Items.PAPER,5,"minus",5);
   button(j+4,ModItems.TAVERN_COIN,j==0?food:drink,"price",j==0?food:drink);
   button(j+5,Items.PAPER,1,"plus",1);
   button(j+6,Items.PAPER,5,"plus",5);
  }
  button(19,Items.WRITABLE_BOOK,1,"orders",TavernEconomy.completedOrders(u));
  button(21,Items.GOLD_INGOT,1,"income",TavernEconomy.totalEarnings(u));
  button(22,Items.IRON_INGOT,1,"expenses",TavernEconomy.totalExpenses(u));
  button(23,Items.EMERALD,1,"profit",TavernEconomy.netProfit(u));
  button(25,Items.PAPER,1,"help");
 }
 @Override public ItemStack quickMoveStack(Player p,int slot){return ItemStack.EMPTY;}
 @Override public void clicked(int slot,int mouse,ContainerInput mode,Player p){
  if(!stillValid(p))return;
  if(mode==ContainerInput.PICKUP&&mouse==0&&getCarried().isEmpty()){
   if(construction||slot==8&&page<0&&current==null){
    if(construction)buildClick(slot);else startBuild();
    if(p.containerMenu==this){refresh();broadcastFullState();sendAllDataToRemote();}
    return;
   }
   if(current!=null||slot==26&&page<0){selected=-1;if(current!=null)current.click(this,slot);else {var orders=Checkout.list(owner);if(!orders.isEmpty())current=orders.getFirst();else Sales.msg(owner,"none");}refresh();broadcastFullState();sendAllDataToRemote();return;}if(page>=0){browse(slot);if(p.containerMenu==this){refresh();broadcastFullState();sendAllDataToRemote();}return;}if(slot==16){GuestMenu.open(owner,owner.getUUID(),owner.getName().getString());return;}if(slot==7){selected=-1;page=0;refresh();broadcastFullState();sendAllDataToRemote();return;}select(slot);if(slot==25){Sales.msg(p,"sell_hint");Sales.msg(p,"how");}
   if(slot>=0&&slot<18){
    int delta=switch(slot%9){case 2->-5;case 3->-1;case 5->1;case 6->5;default->0;};
    if(delta!=0){
     if(TavernEconomy.changePrice(p.getUUID(),slot<9?"food":"drink",delta)){
      Sales.reprice(p);
      Ambience.sound(level,till,net.minecraft.sounds.SoundEvents.WOODEN_BUTTON_CLICK_ON,.18f,delta>0?1.4f:.88f);
     }else Sales.msg(p,"range");
    }
   }
  }
  refresh();broadcastFullState();sendAllDataToRemote();
 }
}






