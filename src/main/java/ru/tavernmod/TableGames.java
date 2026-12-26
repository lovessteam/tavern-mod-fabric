package ru.tavernmod;

import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;

public final class TableGames implements ModInitializer {
 record Seat(ServerLevel level,BlockPos pos){}
 static final Map<Seat,Round> tables=new HashMap<>();
 static Component msg(String key,Object...args){return Component.translatable("games.tavern."+key,args);}
 public void onInitialize(){
  UseBlockCallback.EVENT.register((p,l,h,hit)->{
   if(h!=InteractionHand.MAIN_HAND||p.isSpectator()||p.isShiftKeyDown()||!p.getMainHandItem().isEmpty()
      ||!l.getBlockState(hit.getBlockPos()).is(TavernBlocks.TAVERN_TABLE))return InteractionResult.PASS;
   if(p instanceof ServerPlayer sp){
    Seat seat=new Seat(sp.level(),hit.getBlockPos().immutable());
    sp.openMenu(new SimpleMenuProvider((id,inv,user)->new Board(id,sp,seat),msg("title")));
   }
   return InteractionResult.SUCCESS;
  });
  ServerTickEvents.END_SERVER_TICK.register(server->{
   for(Round r:List.copyOf(tables.values()))r.update();
  });
  ServerLifecycleEvents.SERVER_STOPPED.register(server->tables.clear());
 }

 // Rank groups by multiplicity, then face value. Five base-15 digits resolve ties.
 static int score(int[] hand){
  int[] count=new int[15];boolean flush=true;
  for(int c:hand){count[c%13+2]++;flush&=c/13==hand[0]/13;}
  int[] sorted=new int[5];int n=0;
  for(int k=4;k>0;k--)for(int v=14;v>=2;v--)if(count[v]==k)sorted[n++]=v;
  int high=n==5&&sorted[0]-sorted[4]==4?sorted[0]:0;
  if(n==5&&sorted[0]==14&&sorted[1]==5)high=5;
  int first=count[sorted[0]],second=count[sorted[1]];
  int kind=high>0&&flush?8:first==4?7:first==3&&second==2?6:flush?5:high>0?4:first==3?3:
   first==2&&second==2?2:first==2?1:0;
  int value=kind;
  for(int i=0;i<5;i++)value=value*15+(high>0?(i==0?high:0):sorted[i]);
  return value;
 }
 static int kind(int[] hand){return score(hand)/759375;}
 static final class Round {
  final Seat seat;
  final Board[] players=new Board[2];
  final boolean poker;
  boolean running,finished,reveal;
  long deadline,start;
  int winner=-1,phase=-1,target=-1;
  int[] points={0,0},masks={0,0};
  boolean[] locked={false,false};
  int[][] cards=new int[2][5];
  List<Integer> deck=new ArrayList<>();
  Round(Board host,boolean poker){
   this.poker=poker;seat=host.seat;players[0]=host;host.round=this;host.side=0;
   deadline=now()+1200;tables.put(seat,this);
  }
  long now(){return seat.level.getGameTime();}
  void begin(Board guest){
   players[1]=guest;
   if(guest!=null){guest.round=this;guest.side=1;}
   running=true;start=now()+60;deadline=poker?now()+1800:start+9*24;
   if(poker){
    for(int i=0;i<52;i++)deck.add(i);
    Collections.shuffle(deck);
    for(int[] hand:cards)for(int i=0;i<5;i++)hand[i]=deck.removeLast();
    if(guest==null){
     if(kind(cards[1])<4)for(int i=0;i<5;i++){
      int rank=cards[1][i]%13;
      if(rank<10&&Arrays.stream(cards[1]).filter(x->x%13==rank).count()==1)masks[1]|=1<<i;
     }
     locked[1]=true;
    }
   }
   draw();
  }
  void draw(){for(Board b:players)if(b!=null)b.sync();}
  void end(int result){
   finished=true;winner=result;tables.remove(seat,this);draw();
   for(Board b:players)if(b!=null&&b.player.containerMenu==b)
    b.player.sendSystemMessage(msg(result<0?"draw":result==b.side?"win":"lose"));
  }
  void leave(){
   if(finished)return;
   finished=true;tables.remove(seat,this);
   for(Board b:players)if(b!=null){
    b.round=null;
    if(b.player.containerMenu==b){b.player.sendSystemMessage(msg("closed"));b.sync();}
   }
  }
  void update(){
   for(Board b:players)if(b!=null&&(b.player.containerMenu!=b||!b.stillValid(b.player)||b.player.isRemoved())){leave();return;}
   if(now()>=deadline){
    if(!running){leave();return;}
    if(poker){showdown();return;}
    end(points[0]==points[1]?-1:points[0]>points[1]?0:1);return;
   }
   if(!running||poker)return;
   long elapsed=now()-start;
   if(elapsed<0){if(elapsed%20==0)draw();return;}
   int next=(int)(elapsed/24);
   if(next!=phase){
    phase=next;Arrays.fill(locked,false);
    int prev=target;
    do target=19+seat.level.getRandom().nextInt(7);while(target==prev);
    if(players[1]==null)points[1]+=2+seat.level.getRandom().nextInt(3);
    draw();
   }
  }
  void showdown(){
   for(int s=0;s<2;s++)for(int i=0;i<5;i++)if((masks[s]&(1<<i))!=0)cards[s][i]=deck.removeLast();
   reveal=true;
   int a=score(cards[0]),b=score(cards[1]);end(a==b?-1:a>b?0:1);
  }
  void play(int side,int slot){
   if(!running||finished||locked[side]||now()>=deadline)return;
   if(poker){
    if(slot>=29&&slot<=33)masks[side]^=1<<(slot-29);
    else if(slot==40)locked[side]=true;
    else if(slot==44){end(1-side);return;}
    if(locked[0]&&locked[1])showdown();else draw();
   }else if(phase>=0&&slot>=19&&slot<=25&&(now()-start)/24==phase){
    locked[side]=true;
    if(slot==target)points[side]+=6-(int)((now()-start)%24)/4;
    draw();
   }
  }
 }
 static final class Board extends ChestMenu {
  final ServerPlayer player;final Seat seat;
  int side;Round round;
  Board(int id,ServerPlayer p,Seat s){
   super(MenuType.GENERIC_9x5,id,p.getInventory(),new SimpleContainer(45),5);
   player=p;seat=s;draw();
  }
  public boolean stillValid(Player p){
   return p==player&&p.isAlive()&&!p.isSpectator()&&p.level()==seat.level&&p.distanceToSqr(Vec3.atCenterOf(seat.pos))<36
    &&seat.level.getBlockState(seat.pos).is(TavernBlocks.TAVERN_TABLE);
  }
  void icon(int slot,Item type,Component title){
   var stack=new ItemStack(type);stack.set(DataComponents.CUSTOM_NAME,title);getContainer().setItem(slot,stack);
  }
  void card(int slot,int id){
   icon(slot,Items.PAPER,Component.literal("23456789TJQKA".substring(id%13,id%13+1).replace("T","10")+" "+"♠♥♣♦".charAt(id/13)));
   getContainer().getItem(slot).set(DataComponents.ITEM_MODEL,Identifier.fromNamespaceAndPath("tavern","playing_"+id));
  }
  void sync(){if(player.containerMenu==this){draw();broadcastFullState();sendAllDataToRemote();}}
  void draw(){
   getContainer().clearContent();
   var r=round;
   if(r==null){
    var open=tables.get(seat);
    if(open!=null){icon(22,open.running?Items.BARRIER:Items.EMERALD,msg(open.running?"busy":"join",open.players[0].player.getName(),msg(open.poker?"poker":"arm")));return;}
    card(11,12);card(12,25);icon(15,Items.IRON_AXE,msg("arm"));
    icon(20,Items.BOOK,msg("hostPoker"));icon(24,Items.SHIELD,msg("hostArm"));
    icon(29,Items.CLOCK,msg("botPoker"));icon(33,Items.CLOCK,msg("botArm"));return;
   }
   if(!r.running){icon(22,Items.CLOCK,msg("wait"));return;}
   if(r.finished){
    icon(4,r.winner<0?Items.PAPER:r.winner==side?Items.EMERALD:Items.COAL,msg(r.winner<0?"draw":r.winner==side?"win":"lose"));
    icon(40,Items.OAK_DOOR,msg("again"));
   }
   if(r.poker){
    for(int i=0;i<5;i++){
     if(r.reveal)card(11+i,r.cards[1-side][i]);else icon(11+i,Items.BOOK,msg("hidden"));
     card(29+i,r.cards[side][i]);
     if(!r.finished&&(r.masks[side]&(1<<i))!=0)icon(20+i,Items.REDSTONE,msg("replace"));
    }
    icon(28,Items.MAP,msg("hand"+kind(r.cards[side])));
    if(r.reveal)icon(10,Items.MAP,msg("hand"+kind(r.cards[1-side])));
    if(!r.finished){
     icon(4,Items.WRITABLE_BOOK,msg("rules"));
     icon(40,r.locked[side]?Items.CLOCK:Items.EMERALD,msg(r.locked[side]?"locked":"deal"));
     icon(44,Items.BARRIER,msg("fold"));
    }
   }else{
    if(!r.finished)icon(4,Items.IRON_AXE,msg("push"));
    for(int i=19;i<=25;i++)icon(i,i==r.target&&!r.finished&&!r.locked[side]?Items.SLIME_BALL:Items.BRICK,msg("push"));
    number(10,r.points[side],"you");number(16,r.points[1-side],"them");
    if(!r.finished)number(40,r.phase<0?(int)Math.max(1,(r.start-r.now()+19)/20):r.phase+1,r.phase<0?"start":"round");
   }
  }
  void number(int slot,int n,String key){
   icon(slot,Items.GOLD_NUGGET,msg(key,n));getContainer().getItem(slot).setCount(Math.clamp(n,1,64));
  }
  @Override public void broadcastChanges(){
   if(seat!=null&&round==null&&seat.level.getGameTime()%10==0)draw();
   super.broadcastChanges();
  }
  @Override public ItemStack quickMoveStack(Player p,int slot){return ItemStack.EMPTY;}
  @Override public void removed(Player p){if(round!=null&&!round.finished)round.leave();super.removed(p);}
  @Override public void clicked(int slot,int mouse,ContainerInput mode,Player p){
   if(!stillValid(p)||mode!=ContainerInput.PICKUP||mouse!=0||!getCarried().isEmpty()){sync();return;}
   if(round==null){
    var r=tables.get(seat);
    if(r!=null){if(slot==22&&!r.running&&r.players[0].player!=p)r.begin(this);}
    else if(slot==20||slot==24||slot==29||slot==33||slot==11||slot==12||slot==15){
     var game=new Round(this,slot==20||slot==29||slot==11||slot==12);
     if(slot>=29)game.begin(null);
    }
   }else if(round.finished){if(slot==40)round=null;}
   else round.play(side,slot);
   sync();
  }
 }
}


