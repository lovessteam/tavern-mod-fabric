package ru.tavernmod;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;

final class GuestMenu extends ChestMenu {
 static Item book;
 static final String[] drinks={"strawberry_lemonade","cider","mead","mulled_wine","berry_wine","red_wine","champagne","ale","lager","stout","porter","cherry_beer","cherry_liqueur","jagermeister","absinthe","tequila","cognac","rum","vodka","whiskey","alcohol_bottle"};
 static Component tr(String k,Object... v){return Component.translatable("guest.tavern."+k,v);}
 static void init(){
  var id=Identifier.fromNamespaceAndPath("tavern","guest_menu");
  book=Registry.register(BuiltInRegistries.ITEM,id,new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).stacksTo(1)));
  CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB,Identifier.fromNamespaceAndPath("tavern","tavern"))).register(out->out.accept(book));
  UseItemCallback.EVENT.register((p,l,h)->{
   var s=p.getItemInHand(h);if(!s.is(book)||p.isSpectator())return InteractionResult.PASS;
   if(!l.isClientSide()){
    var tag=s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
    UUID owner;
    try{owner=UUID.fromString(tag.getStringOr("tavern_owner",""));}catch(IllegalArgumentException ex){
     owner=p.getUUID();
     CustomData.update(DataComponents.CUSTOM_DATA,s,t->{t.putString("tavern_owner",p.getUUID().toString());t.putString("tavern_host",p.getName().getString());});
     s.set(DataComponents.CUSTOM_NAME,tr("bound",p.getName()));
    }
    open(p,owner,tag.getStringOr("tavern_host",p.getName().getString()));
   }
   return InteractionResult.SUCCESS;
  });
 }
 static void open(Player p,UUID id,String name){
  p.openMenu(new SimpleMenuProvider((i,inv,user)->new GuestMenu(i,inv,user,id),tr("title",name)));
 }
 final Player viewer;final UUID host;final int[] qty=new int[54];final Item[] goods=new Item[54];
 int bill,foodPrice,drinkPrice;
 GuestMenu(int i,Inventory inv,Player player,UUID owner){
  super(MenuType.GENERIC_9x6,i,inv,new SimpleContainer(54),6);
  viewer=player;host=owner;
  goods[11]=ModItems.TAVERN_STEW;goods[12]=ModItems.MEAT_PIE;goods[14]=ModItems.HONEY_BREAD;goods[15]=ModItems.BERRY_TART;
  for(int j=0;j<21;j++)goods[19+j%7+j/7*9]=BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("tavern",drinks[j]));
  draw();
 }
 void put(int slot,Item type,int count,Component title,Component...lines){
  var s=new ItemStack(type,Math.max(1,count));s.set(DataComponents.CUSTOM_NAME,title);
  s.set(DataComponents.LORE,new ItemLore(List.of(lines)));getContainer().setItem(slot,s);
 }
 void draw(){
  foodPrice=TavernEconomy.foodPrice(host);drinkPrice=TavernEconomy.drinkPrice(host);
  int meals=0,glasses=0;
  for(int j=0;j<54;j++)if(goods[j]!=null){
   if(j<18)meals+=qty[j];else glasses+=qty[j];
   put(j,goods[j],qty[j],tr("line",new ItemStack(goods[j]).getHoverName(),j<18?foodPrice:drinkPrice),tr("selected",qty[j]),tr("keys"));
   if(qty[j]>0)getContainer().getItem(j).set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE,true);
  }
  bill=meals*foodPrice+glasses*drinkPrice;
  put(1,ModItems.TAVERN_COIN,foodPrice,tr("food",foodPrice));
  put(4,book,1,tr("guide"),tr("keys"),tr("safe"));
  put(7,ModItems.TAVERN_COIN,drinkPrice,tr("drink",drinkPrice));
  put(46,Items.BARRIER,1,tr("clear"));
  put(49,Items.PAPER,1,tr("sum",bill),tr("counts",meals,glasses),tr("safe"));
  put(51,Items.EMERALD,1,tr("submit"),tr("safe"));put(52,Items.WRITABLE_BOOK,1,tr("print"),tr("safe"));
 }
 @Override public boolean stillValid(Player p){return p==viewer&&p.isAlive()&&!p.isSpectator();}
 @Override public ItemStack quickMoveStack(Player p,int slot){return ItemStack.EMPTY;}
 @Override public void broadcastChanges(){
  if(viewer!=null&&viewer.level().getGameTime()%20==0&&(foodPrice!=TavernEconomy.foodPrice(host)||drinkPrice!=TavernEconomy.drinkPrice(host)))draw();
  super.broadcastChanges();
 }
 @Override public void clicked(int slot,int mouse,ContainerInput mode,Player p){
  if(!stillValid(p))return;
  if(mode==ContainerInput.PICKUP&&getCarried().isEmpty()&&slot>=0&&slot<54){
   if(goods[slot]!=null)qty[slot]=Math.clamp(qty[slot]+(mouse==0?1:-1),0,16);
   if(slot==46)Arrays.fill(qty,0);
   draw();
   if(slot==51&&mouse==0)Checkout.submit(this);if(slot==52){
    var line=Component.empty();
    for(int j=0;j<54;j++)if(qty[j]>0){if(!line.getString().isEmpty())line.append(", ");line.append(new ItemStack(goods[j]).getHoverName()).append(" × "+qty[j]);}
    if(p instanceof net.minecraft.server.level.ServerPlayer server)server.closeContainer();p.sendSystemMessage(bill==0?tr("empty"):tr("receipt",line,bill));return;
   }
  }
  broadcastFullState();sendAllDataToRemote();
 }
}


