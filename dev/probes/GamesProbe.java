package ru.tavernmod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.client.gui.screens.TitleScreen;
public class GamesProbe implements ClientModInitializer {
 BlockPos table; boolean started;int snap;volatile int tick;volatile boolean done;
 public void onInitializeClient(){
  ClientTickEvents.END_CLIENT_TICK.register(c->{
   if(snap<4 && tick>=new int[]{110,170,230,349}[snap]){snap++;net.minecraft.client.Screenshot.grab(c,false);}if(done){c.stop();return;}
   if(!started&&c.gui.screen() instanceof TitleScreen&&c.gui.overlay()==null){
    started=true;System.out.println("PROBE START");
    c.createWorldOpenFlows().createFreshLevel("Test"+System.currentTimeMillis(),new LevelSettings("Test",GameType.CREATIVE,new LevelSettings.DifficultySettings(Difficulty.PEACEFUL,false,false),true,WorldDataConfiguration.DEFAULT),new WorldOptions(21L,false,false),reg->reg.lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),c.gui.screen());
   }
  });
  ServerTickEvents.END_LEVEL_TICK.register(l->{
   if(done||l.players().isEmpty()||++tick<25)return;
 try{
 var p=l.players().getFirst();var h=InteractionHand.MAIN_HAND;
 if(tick==25){
  table=p.blockPosition().above(60); for(int xx=-28;xx<=26;xx++)for(int zz=-21;zz<=18;zz++)l.setBlock(table.offset(xx,0,zz),net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(),2,512);
  p.getAbilities().flying=true;p.onUpdateAbilities();
  p.teleportTo(l,table.getX()+.5,table.getY()+3,table.getZ()+.5,java.util.Set.of(),180,5,false);
 }
 if(tick==65){
  l.setBlock(table.above(),TavernBlocks.TAVERN_TABLE.defaultBlockState(),2,512);
  p.setGameMode(GameType.SURVIVAL);
  p.teleportTo(l,table.getX()+.5,table.getY()+1,table.getZ()+2.5,java.util.Set.of(),180,5,false);
  p.getInventory().setItem(9,new ItemStack(Items.APPLE,7));
  var hit=new BlockHitResult(Vec3.atCenterOf(table.above()),Direction.UP,table.above(),false);
  UseBlockCallback.EVENT.invoker().interact(p,l,h,hit);
  click(p,20);p.closeContainer();
  if(!TableGames.tables.isEmpty())throw new AssertionError("leave");
  UseBlockCallback.EVENT.invoker().interact(p,l,h,hit);
  System.out.println("VILLAGE lobby OK");
 }
 if(tick==120){
  click(p,29);click(p,29);click(p,32);
  var b=(TableGames.Board)p.containerMenu;
  if(b.round.masks[0]!=9||!b.getContainer().getItem(11).is(Items.BOOK))throw new AssertionError("poker");
 }
 if(tick==190){
  click(p,40);var b=(TableGames.Board)p.containerMenu;
  var set=new java.util.HashSet<Integer>();
  for(var hand:b.round.cards)for(int c:hand)set.add(c);
  if(!b.round.reveal||set.size()!=10)throw new AssertionError("showdown");
  System.out.println("VILLAGE poker OK");
 }
 if(tick==248){click(p,40);click(p,33);}
 if(tick>308&&tick<524){
  var r=((TableGames.Board)p.containerMenu).round;
  if(r.phase>=0&&!r.locked[0]&&tick!=349&&(tick<332||tick>350)){
   click(p,r.target);int a=r.points[0];click(p,r.target);
   if(r.points[0]!=a)throw new AssertionError("double click");
  }
 }
 if(tick==530){
  var r=((TableGames.Board)p.containerMenu).round;
  if(!r.finished||!TableGames.tables.isEmpty()||r.points[0]<42||p.getInventory().getItem(9).getCount()!=7||!p.getMainHandItem().isEmpty())throw new AssertionError("arm "+r.points[0]);
  System.out.println("VILLAGE arm OK "+r.points[0]+" inventory OK");
  var q=new net.minecraft.server.level.ServerPlayer(l.getServer(),l,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"Guest"),net.minecraft.server.level.ClientInformation.createDefault()){
   @Override public void sendSystemMessage(net.minecraft.network.chat.Component m){}
  };
  q.setPos(p.position());
  var board=(TableGames.Board)p.containerMenu;
  var guest=new TableGames.Board(72,q,board.seat);q.containerMenu=guest;
  click(p,40);click(p,20);click(q,22);
  if(guest.round!=board.round||guest.side!=1||!guest.getContainer().getItem(11).is(Items.BOOK))throw new AssertionError("guest");
  click(q,31);click(q,40);
  if(board.round.reveal||!board.getContainer().getItem(11).is(Items.BOOK))throw new AssertionError("revealed early");
  click(p,40);
  if(!board.round.reveal||!guest.getContainer().getItem(11).is(Items.PAPER))throw new AssertionError("hidden after");
  click(p,40);click(q,40);click(p,24);click(q,22);
  var duel=board.round;duel.start=l.getGameTime();duel.deadline=duel.start+216;
  duel.update();click(q,duel.target);click(p,duel.target==19?20:19);
  if(duel.points[1]!=6||duel.points[0]!=0)throw new AssertionError("versus");
  guest.removed(q);
  if(!TableGames.tables.isEmpty()||board.round!=null)throw new AssertionError("guest leave");
  System.out.println("VILLAGE multiplayer poker + arm + leave OK");done=true;
 }
 }catch(Throwable e){e.printStackTrace();done=true;}
 });}
 void click(net.minecraft.server.level.ServerPlayer p,int slot){
  ((TableGames.Board)p.containerMenu).clicked(slot,0,net.minecraft.world.inventory.ContainerInput.PICKUP,p);
 }
}

