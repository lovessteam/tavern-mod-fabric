package ru.tavernmod;
import java.util.*;import net.minecraft.sounds.SoundEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.Display.ItemDisplay;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.network.chat.Component;
final class Pool {
 static final Map<Key,Pool> games=new HashMap<>();
 record Key(ServerLevel level,BlockPos pos){}
 static final String TAG="tavern.pool";
 static final Item[] balls=new Item[7];
 static Item cue;
 static Item item(String n){
  var id=Identifier.fromNamespaceAndPath("tavern",n);
  return Registry.register(BuiltInRegistries.ITEM,id,new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).stacksTo(1)));
 }
 static void init(){
  cue=item("pool_cue");for(int i=0;i<7;i++)balls[i]=item("pool_ball_"+i);
  CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB,Identifier.fromNamespaceAndPath("tavern","tavern"))).register(out->out.accept(cue));
  ServerEntityEvents.ENTITY_LOAD.register((e,l)->{if(e instanceof ItemDisplay&&e.entityTags().contains(TAG))e.discard();});
  ServerLifecycleEvents.SERVER_STOPPED.register(s->games.clear());
  ServerTickEvents.END_LEVEL_TICK.register(l->{
   for(var it=games.entrySet().iterator();it.hasNext();){
    var g=it.next().getValue();if(g.l!=l)continue;
    if(!l.hasChunkAt(g.pos)||!l.getBlockState(g.pos).is(Decor.pool)||l.getGameTime()-g.last>6000||g.lost()||g.away(g.host)||g.away(g.guest)){g.tell("duel_end");
     g.clear();it.remove();
    }else if(g.moving)g.tick();
   }
  });
  UseBlockCallback.EVENT.register((p,level,h,hit)->{
   if(h!=InteractionHand.MAIN_HAND||p.isSpectator()||!level.getBlockState(hit.getBlockPos()).is(Decor.pool))return InteractionResult.PASS;
   if(!p.getMainHandItem().is(cue)&&!p.getMainHandItem().isEmpty())return InteractionResult.PASS;
   if(level instanceof ServerLevel l){
    var pos=hit.getBlockPos().immutable();var state=l.getBlockState(pos);if(state.getValue(Decor.ACTIVE))pos=pos.relative(Decor.other(state));if(!l.getBlockState(pos).is(Decor.pool)||!l.getBlockState(pos.relative(l.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING).getClockWise())).is(Decor.pool))return InteractionResult.FAIL;var key=new Key(l,pos);var g=games.get(key);
    if(p.getMainHandItem().isEmpty()){
     if(!p.isShiftKeyDown()){
      if(g!=null&&g.duel())g.status(p);else Sales.msg(p,"pool_help");
      return InteractionResult.SUCCESS;
     }
     if(g!=null&&g.moving)return InteractionResult.SUCCESS;
     if(g!=null&&g.host!=null){
      if(p==g.host||p==g.guest){
       g.tell("duel_exit",p.getName());g.clear();games.remove(key);
      }else if(g.duel())g.status(p);
      else{
       g.guest=p;g.last=l.getGameTime();g.tell("duel_start",g.host.getName(),p.getName());g.announce();
      }
     }else if(g!=null&&g.shots>0&&g.left()!=0)Sales.msg(p,"duel_busy");
     else{
      if(g!=null)g.clear();g=new Pool(l,pos);games.put(key,g);g.host=p;Sales.msg(p,"duel_wait");
     }
     return InteractionResult.SUCCESS;
    }
    if(g!=null&&g.moving)return InteractionResult.SUCCESS;
    if(g!=null&&g.host!=null){
     if(!g.duel()){Sales.msg(p,"duel_waiting",g.host.getName());return InteractionResult.SUCCESS;}
     if(g.turn()!=p||p.isShiftKeyDown()){g.status(p);return InteractionResult.SUCCESS;}
    }
    if(g==null||p.isShiftKeyDown()||g.left()==0){
     if(g!=null)g.clear();games.put(key,new Pool(l,pos));Sales.msg(p,"pool_ready");return InteractionResult.SUCCESS;
    }
    var v=hit.getLocation();double x=(v.x-pos.getX())*16-8,z=(v.z-pos.getZ())*16-8;
    g.shoot(p,(g.swap?z:x)-g.shift,g.swap?x:z);
   }
   return InteractionResult.SUCCESS;
  });
 }
 Player host,guest;
 int first,second,side;
 boolean duel(){return guest!=null;}
 Player turn(){return side==0?host:guest;}
 boolean away(Player p){return p!=null&&(p.isRemoved()||!p.isAlive()||p.isSpectator()||p.level()!=l||p.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)>144);}
 void tell(String key,Object... values){
  if(host!=null&&!host.isRemoved())Sales.msg(host,key,values);
  if(guest!=null&&!guest.isRemoved())Sales.msg(guest,key,values);
 }
 void status(Player p){Sales.msg(p,"duel_score",host.getName(),first,second,guest.getName(),turn().getName());}
 void announce(){status(host);status(guest);}
 void settle(boolean foul){
  int gain=before-left();
  if(side==0)first+=gain;else second+=gain;
  if(left()==0){
   if(first==second)tell("duel_tie",first,second);
   else tell("duel_win",(first>second?host:guest).getName(),Math.max(first,second),Math.min(first,second));
   host=null;guest=null;
  }else{
   if(foul||gain==0)side=1-side;
   announce();
  }
 }
 final ServerLevel l;final BlockPos pos;final boolean swap;final int shift;
 long last,clickAt=-100,railAt=-100;boolean moving;Player shooter;int before,shots,collisions;
 final double[] x={-8,6,7.2,7.2,8.4,8.4,8.4},z={0,0,-.7,.7,-1.4,0,1.4},vx=new double[7],vz=new double[7];
 final ItemDisplay[] ent=new ItemDisplay[7];
 Pool(ServerLevel l,BlockPos pos){
  this.l=l;this.pos=pos;last=l.getGameTime();swap=l.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING).getAxis()==Direction.Axis.X;
  var dir=Decor.other(l.getBlockState(pos));shift=(dir==Direction.EAST||dir==Direction.SOUTH)?8:-8;for(int i=0;i<7;i++)spawn(i);
 }
 void spawn(int i){
  var e=new ItemDisplay(EntityTypes.ITEM_DISPLAY,l);ent[i]=e;
  Extra.call(Extra.set,e,new ItemStack(balls[i]));update(i);
  if(l.addFreshEntity(e))Extra.setup(e,TAG);
 }
 void update(int i){ent[i].setPos(pos.getX()+.5+(swap?z[i]:x[i]+shift)/16,pos.getY()+12.7/16,pos.getZ()+.5+(swap?x[i]+shift:z[i])/16);}
 boolean lost(){for(var e:ent)if(e!=null&&e.isRemoved())return true;return false;}
 void clear(){for(var e:ent)if(e!=null&&!e.isRemoved())e.discard();}
 int left(){int count=0;for(int i=1;i<7;i++)if(ent[i]!=null)count++;return count;}
 void shoot(Player p,double X,double Z){
  double dx=X-x[0],dz=Z-z[0],dist=Math.hypot(dx,dz);if(dist<.25)return;
  shooter=p;before=left();last=l.getGameTime();shots++;moving=true;
  double speed=Math.min(1.75,.65+dist*.071);Ambience.sound(l,pos,SoundEvents.BAMBOO_WOOD_HIT,(float)(.2+speed*.24),1.25f);vx[0]=dx/dist*speed;vz[0]=dz/dist*speed;
 }
 void step(){
  for(int i=0;i<7;i++)if(ent[i]!=null){
   x[i]+=vx[i]/5;z[i]+=vz[i]/5;
   double dx=Math.min(Math.abs(x[i]),Math.abs(Math.abs(x[i])-14.42));
   if(Math.hypot(dx,Math.abs(z[i])-6.42)<.86){
    Ambience.sound(l,pos,SoundEvents.BUNDLE_INSERT,.65f,.82f);if(i!=0)Ambience.sound(l,pos,SoundEvents.EXPERIENCE_ORB_PICKUP,.22f,1.32f);ent[i].discard();ent[i]=null;vx[i]=vz[i]=0;continue;
   }
   if((Math.abs(x[i])>14.36||Math.abs(z[i])>6.36)&&l.getGameTime()-railAt>=3&&Math.hypot(vx[i],vz[i])>.12){railAt=l.getGameTime();Ambience.sound(l,pos,SoundEvents.WOOD_HIT,.29f,.95f);}if(Math.abs(x[i])>14.36){x[i]=Math.copySign(14.36,x[i]);vx[i]=-Math.copySign(Math.abs(vx[i])*.86,x[i]);}
   if(Math.abs(z[i])>6.36){z[i]=Math.copySign(6.36,z[i]);vz[i]=-Math.copySign(Math.abs(vz[i])*.86,z[i]);}
  }
  for(int i=0;i<7;i++)if(ent[i]!=null)for(int j=i+1;j<7;j++)if(ent[j]!=null){
   double dx=x[j]-x[i],dz=z[j]-z[i],d=Math.hypot(dx,dz);if(d>=1.32||d<1e-8)continue;
   dx/=d;dz/=d;double move=(1.32-d)*.5;
   x[j]+=dx*move;z[j]+=dz*move;x[i]-=dx*move;z[i]-=dz*move;
   double impulse=((vx[i]-vx[j])*dx+(vz[i]-vz[j])*dz)*.97;
   if(impulse>0){if(impulse>.09&&l.getGameTime()-clickAt>=2){clickAt=l.getGameTime();Ambience.sound(l,pos,SoundEvents.BONE_BLOCK_HIT,(float)Math.min(.62,.19+impulse*.32),1.57f);}collisions++;vx[i]-=impulse*dx;vz[i]-=impulse*dz;vx[j]+=impulse*dx;vz[j]+=impulse*dz;}
  }
 }
 void tick(){
  for(int k=0;k<5;k++)step();moving=false;
  for(int i=0;i<7;i++)if(ent[i]!=null){
   double v=Math.hypot(vx[i],vz[i]);double f=v<=.018?0:(v-.018)/v;
   vx[i]*=f;vz[i]*=f;if(f>0)moving=true;update(i);
  }
  if(moving)return;
  boolean foul=ent[0]==null;if(foul){
   for(int k=0;k<7;k++){
    x[0]=-8;z[0]=(k-3)*1.4;boolean free=true;
    for(int j=1;j<7;j++)if(ent[j]!=null&&Math.hypot(x[0]-x[j],z[0]-z[j])<1.32)free=false;
    if(free)break;
   }
   spawn(0);Sales.msg(shooter,"scratch");
  }
  if(duel())settle(foul);else Sales.msg(shooter,left()==0?"pool_win":"pool_score",before-left(),6-left(),shots);shooter=null;
 }
}



