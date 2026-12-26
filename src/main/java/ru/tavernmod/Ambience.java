package ru.tavernmod;
import java.util.*;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
final class Ambience {
 record Source(ServerLevel level,BlockPos pos){}
 static final Map<Source,Long> smoke=new HashMap<>();
 static void sound(Level l,BlockPos p,SoundEvent e,float v,float pitch){
  if(l instanceof ServerLevel s)s.playSound(null,p,e,SoundSource.BLOCKS,v,pitch);
 }
 static void init(){
  ServerLifecycleEvents.SERVER_STOPPED.register(s->smoke.clear());
  UseBlockCallback.EVENT.register((p,l,h,hit)->{
   if(l instanceof ServerLevel s&&!p.isSpectator()&&s.getBlockState(hit.getBlockPos()).is(TavernBlocks.HOOKAH)){
    var k=new Source(s,hit.getBlockPos().immutable());
    if(s.getGameTime()>=smoke.getOrDefault(k,0L))smoke.put(k,s.getGameTime()+60);
   }
   return InteractionResult.PASS;
  });
  ServerTickEvents.END_LEVEL_TICK.register(l->{
   for(var it=smoke.entrySet().iterator();it.hasNext();){
    var a=it.next();if(a.getKey().level()!=l)continue;
    var b=a.getKey().pos();long t=a.getValue()-l.getGameTime();
    if(t<=0||!l.hasChunkAt(b)||!l.getBlockState(b).is(TavernBlocks.HOOKAH)){it.remove();continue;}
    if(t%6==0)l.sendParticles(ParticleTypes.SMOKE,b.getX()+.5,b.getY()+1.035,b.getZ()+.5,1,.028,.012,.028,.008);
   }
  });
 }
 static void lamp(Level l,BlockPos p,boolean extinguish){
  sound(l,p,extinguish?SoundEvents.CANDLE_EXTINGUISH:SoundEvents.COPPER_BULB_TURN_ON,.48f,1.15f);
  if(l instanceof ServerLevel s)for(int i=0;i<4;i++){
   double a=i*Math.PI/2;
   s.sendParticles(extinguish?ParticleTypes.SMOKE:ParticleTypes.FLAME,p.getX()+.5+.375*Math.cos(a),p.getY()+.66,p.getZ()+.5+.375*Math.sin(a),3,.012,.02,.012,.012);
  }
 }
}
