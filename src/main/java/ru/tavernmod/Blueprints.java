package ru.tavernmod;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import java.io.*;
import java.util.*;

public final class Blueprints implements ModInitializer {
    record Piece(int x,int y,int z,BlockState state){}
    record Plan(String id,int radius,int depth,int height,List<Piece> blocks){}
    record Mark(Plan plan,ServerLevel world,BlockPos origin,Direction dir,long expires){}
    static final Map<Item,Plan> plans=new LinkedHashMap<>();
    static final Map<ServerPlayer,Mark> pending=new WeakHashMap<>();

    static Plan read(String id) {
        try(var in=new BufferedReader(new InputStreamReader(Objects.requireNonNull(
            Blueprints.class.getResourceAsStream("/tavern-plans/"+id+".plan")),java.nio.charset.StandardCharsets.UTF_8))) {
            var header=in.readLine().split(" ");
            int radius=Integer.parseInt(header[0]),depth=Integer.parseInt(header[1]),height=Integer.parseInt(header[2]);
            List<Piece> blocks=new ArrayList<>();
            for(String line;(line=in.readLine())!=null;){
                String[] row=line.split(" ");
                int x=Integer.parseInt(row[0]),y=Integer.parseInt(row[1]),z=Integer.parseInt(row[2]);
                if(Math.abs(x)>radius||z<0||z>=depth||y<0||y>=height)throw new IOException(line);
                var state=BuiltInRegistries.BLOCK.getValue(Identifier.parse(row[3])).defaultBlockState();
                if(state.hasProperty(BlockStateProperties.PERSISTENT))state=state.setValue(BlockStateProperties.PERSISTENT,true); if(state.isAir())throw new IOException("Unknown block "+row[3]);
                if(row.length>4){
                    if(row[4].endsWith("_HEAD"))state=state.setValue(net.minecraft.world.level.block.BedBlock.PART,net.minecraft.world.level.block.state.properties.BedPart.HEAD);
                    if(row[4].endsWith("_UPPER"))state=state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER);
                    var dir=Direction.valueOf(row[4].split("_")[0]);
                    state=state.setValue(BlockStateProperties.HORIZONTAL_FACING,dir);
                }
                blocks.add(new Piece(x,y,z,state));
            }
            return new Plan(id,radius,depth,height,List.copyOf(blocks));
        }catch(Exception e){throw new IllegalStateException("Invalid Tavern plan "+id,e);}
    }
    static void register(String name){
        var id=Identifier.fromNamespaceAndPath("tavern",name+"_plan");
        Item item=Registry.register(BuiltInRegistries.ITEM,id,new Item(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM,id)).stacksTo(1)));
        plans.put(item,read(name));
    }
    public void onInitialize(){
        register("roadside_inn");register("garden_pavilion");register("market_stall");register("coach_house");register("bakery");register("stable");
        CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB,
            Identifier.fromNamespaceAndPath("tavern","tavern"))).register(out->plans.keySet().forEach(i->out.accept(i)));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server->pending.clear());
        UseBlockCallback.EVENT.register((p,level,h,hit)->{
            if(h!=InteractionHand.MAIN_HAND||p.isSpectator())return InteractionResult.PASS;
            Plan plan=plans.get(p.getMainHandItem().getItem());
            if(plan==null)return InteractionResult.PASS;
            if(p instanceof ServerPlayer player){
                if(!player.isCreative()||!player.mayBuild())Sales.msg(player,"plan_creative");
                else if(hit.getDirection()!=Direction.UP)Sales.msg(player,"plan_top");
                else use(player,plan,hit.getBlockPos().immutable(),player.getDirection());
            }
            return InteractionResult.SUCCESS;
        });
    }
    static BlockPos at(BlockPos anchor,Direction dir,int x,int y,int z){
        return anchor.relative(dir,z+1).relative(dir.getClockWise(),x).above(y+1);
    }
    static BlockState orient(BlockState state,Direction forward){
        var prop=BlockStateProperties.HORIZONTAL_FACING;
        if(!state.hasProperty(prop))return state;
        var rotated=switch(state.getValue(prop)){
            case NORTH->forward;
            case EAST->forward.getClockWise();
            case WEST->forward.getCounterClockWise();
            default->forward.getOpposite();
        };
        return state.setValue(prop,rotated);
    }
    static void use(ServerPlayer p,Plan plan,BlockPos origin,Direction dir){
        ServerLevel level=p.level();
        if(p.distanceToSqr(origin.getX()+.5,origin.getY()+.5,origin.getZ()+.5)>49)return;
        long now=level.getGameTime();
        Mark old=pending.remove(p);
        boolean confirm=p.isShiftKeyDown()&&old!=null&&old.world==level&&old.plan==plan&&
            old.origin.equals(origin)&&old.dir==dir&&old.expires>=now;
        if(!confirm){
            pending.put(p,new Mark(plan,level,origin,dir,now+400));
            outline(level,plan,origin,dir);
            Sales.msg(p,"plan_preview",2*plan.radius+1,plan.depth,plan.height);
            return;
        }
        place(p,plan,origin,dir);
    }
    static void outline(ServerLevel level,Plan plan,BlockPos origin,Direction dir){
            for(int x=-plan.radius;x<=plan.radius;x++)for(int z=0;z<plan.depth;z++){
                if(Math.abs(x)!=plan.radius&&z!=0&&z!=plan.depth-1)continue;
                var a=at(origin,dir,x,0,z);
                level.sendParticles(ParticleTypes.END_ROD,a.getX()+.5,a.getY()+.25,a.getZ()+.5,2,.03,.16,.03,.002);
            }
    }
    private static Item tavernItem(String name){
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("tavern",name));
    }
    private static void stockHotelChest(net.minecraft.world.level.block.entity.ChestBlockEntity chest,
                                        Piece piece,net.minecraft.util.RandomSource rng){
        if(!chest.isEmpty())return;
        List<ItemStack> loot=new ArrayList<>();
        if(piece.y==6){
            loot.add(new ItemStack(rng.nextBoolean()?Items.BREAD:Items.APPLE,1+rng.nextInt(3)));
            loot.add(new ItemStack(rng.nextBoolean()?Items.TORCH:Items.PAPER,2+rng.nextInt(4)));
            loot.add(new ItemStack(tavernItem("tavern_coin"),1+rng.nextInt(3)));
            if(rng.nextInt(8)==0)loot.add(new ItemStack(Items.EMERALD));
        }else if(piece.z==7){
            loot.add(new ItemStack(tavernItem("tavern_coin"),8+rng.nextInt(13)));
            loot.add(new ItemStack(Items.PAPER,2+rng.nextInt(5)));
            loot.add(new ItemStack(rng.nextBoolean()?Items.BOOK:Items.FEATHER));
        }else{
            loot.add(new ItemStack(tavernItem("tavern_stew")));
            loot.add(new ItemStack(Items.BAKED_POTATO,2+rng.nextInt(5)));
            loot.add(new ItemStack(rng.nextBoolean()?Items.COOKED_CHICKEN:Items.COOKED_BEEF,1+rng.nextInt(3)));
            loot.add(new ItemStack(Items.CARROT,2+rng.nextInt(4)));
        }
        for(var stack:loot){
            int slot=rng.nextInt(chest.getContainerSize());
            while(!chest.getItem(slot).isEmpty())slot=(slot+1)%chest.getContainerSize();
            chest.setItem(slot,stack);
        }
        chest.setChanged();
    }
    static boolean place(ServerPlayer p,Plan plan,BlockPos origin,Direction dir){
        return p.isCreative() && build(p,plan,origin,dir);
    }
    static boolean build(ServerPlayer p,Plan plan,BlockPos origin,Direction dir){
        var l=p.level();
        if(p.isSpectator()||!p.mayBuild())return false;
        var a=at(origin,dir,-plan.radius,0,0);
        var b=at(origin,dir,plan.radius,plan.height-1,plan.depth-1);
        var bounds=new AABB(a).minmax(new AABB(b));
        if(!l.getEntitiesOfClass(net.minecraft.world.entity.Entity.class,bounds,e->!e.isSpectator()).isEmpty()){
            Sales.msg(p,"plan_entity");return false;
        }
        for(var pos:BlockPos.betweenClosed(a,b)){
            if(!l.isInWorldBounds(pos)||!l.hasChunkAt(pos)||!l.getWorldBorder().isWithinBounds(pos)
                ||!l.getBlockState(pos).isAir()||!l.mayInteract(p,pos)){
                Sales.msg(p,"plan_busy",pos.getX(),pos.getY(),pos.getZ());return false;
            }
        }
        for(int x=-plan.radius;x<=plan.radius;x++)for(int z=0;z<plan.depth;z++){
            var under=at(origin,dir,x,0,z).below();
            if(!l.getBlockState(under).isFaceSturdy(l,under,Direction.UP)){
                Sales.msg(p,"plan_floor",under.getX(),under.getY(),under.getZ());return false;
            }
        }
        var written=new ArrayList<BlockPos>();
        for(var piece:plan.blocks){
            var pos=at(origin,dir,piece.x,piece.y,piece.z);
            var state=orient(piece.state,dir);
            if(!l.getBlockState(pos).isAir()||!state.canSurvive(l,pos)||!l.setBlock(pos,state,state.getBlock() instanceof net.minecraft.world.level.block.BedBlock || state.getBlock() instanceof net.minecraft.world.level.block.DoorBlock ? 18 : 2,512)){
                Collections.reverse(written);
                for(var placed:written)l.setBlock(placed,Blocks.AIR.defaultBlockState(),2,512);
                Sales.msg(p,"plan_busy",pos.getX(),pos.getY(),pos.getZ());return false;
            }
            written.add(pos);
        }
        // Stock chests only after the entire structure has succeeded.
        if(plan.id.equals("coach_house")){
            for(var piece:plan.blocks){
                if(!piece.state.is(Blocks.CHEST))continue;
                var pos=at(origin,dir,piece.x,piece.y,piece.z);
                if(l.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest)
                    stockHotelChest(chest,piece,l.getRandom());
            }
        }
        Sales.msg(p,"plan_done",written.size());
        Ambience.sound(l,origin,net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,.65f,.92f);
        return true;
    }
}

