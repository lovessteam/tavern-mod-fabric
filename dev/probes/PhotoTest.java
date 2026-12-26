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
public class PhotoTest implements ClientModInitializer {
 int frames;volatile boolean ready; boolean started;int tick;volatile boolean done;
 public void onInitializeClient(){
  ClientTickEvents.END_CLIENT_TICK.register(c->{
   if(ready&&c.player!=null&&c.gui.screen()==null){frames++;if(frames==48||frames==110)net.minecraft.client.Screenshot.grab(c,false);if(frames==76)c.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);if(frames==155)c.stop();}
   if(!started&&c.gui.screen() instanceof TitleScreen&&c.gui.overlay()==null){
    started=true;System.out.println("PROBE START");
    c.createWorldOpenFlows().createFreshLevel("Test"+System.currentTimeMillis(),new LevelSettings("Test",GameType.SURVIVAL,new LevelSettings.DifficultySettings(Difficulty.PEACEFUL,false,false),true,WorldDataConfiguration.DEFAULT),new WorldOptions(21L,false,false),WorldPresets::createNormalWorldDimensions,c.gui.screen());
   }
  });
   ServerTickEvents.END_LEVEL_TICK.register(l->{
 if(ready||l.players().isEmpty()||++tick<30)return;
 var p=l.players().getFirst(); var b=p.blockPosition().offset(0,0,2);
 for(int j=0;j<4;j++)l.setBlock(b.above(j),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3,512);
 l.setBlock(b,TavernBlocks.TAVERN_TABLE.defaultBlockState(),3,512);
 p.setShiftKeyDown(true);
 for(int i=0;i<4;i++){
 var items=new Item[]{ModItems.RED_WINE,ModItems.ALE,Specials.menu.get("absinthe"),Specials.menu.get("tequila")};
 p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(items[i]));
 var tap=new BlockHitResult(new Vec3(b.getX()+.25+.5*(i%2),b.getY()+1,b.getZ()+.25+.5*(i/2)),Direction.UP,b,false);
 UseBlockCallback.EVENT.invoker().interact(p,l,InteractionHand.MAIN_HAND,tap);
 }
 p.setShiftKeyDown(false);System.out.println("PHOTO COUNT "+Extra.tracked.size());
 p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Specials.menu.get("cognac")));
 p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Specials.menu.get("champagne")));
 ready=true;
 });
 }
}

