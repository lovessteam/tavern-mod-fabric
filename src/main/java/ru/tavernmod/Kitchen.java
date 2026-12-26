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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.BlockHitResult;
import java.util.ArrayList;
import java.util.List;

public final class Kitchen implements ModInitializer {
    static Oven oven;
    static Tray tray;
    static final IntegerProperty BATCH = IntegerProperty.create("batch", 0, 20);
    static final IntegerProperty PLATES = IntegerProperty.create("plates", 0, 15);
    static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    record Recipe(Item meal, Item... ingredients) {
        BlockPos shelf(ServerLevel level,BlockPos pos) {
            for(Direction d:SIDES) {
                var target=pos.relative(d);
                if(!level.hasChunkAt(target))continue;
                var state=level.getBlockState(target);
                if(state.is(DishShelf.rack)&&state.getValue(DishShelf.COUNT)>0)return target;
            }
            return null;
        }
        // Only borrow a bowl if all other ingredients are present.
        ItemStack[] withoutBowl(Player player){
            ItemStack[] copy=Checkout.copy(player);
            boolean needs=false;
            for(Item item:ingredients){
                if(item==Items.BOWL)needs=true;
                else if(!Checkout.take(copy,item,1))return null;
            }
            return needs?copy:null;
        }
        ItemStack[] prepare(Player player) {
            ItemStack[] copy = Checkout.copy(player);
            for (Item item : ingredients) if (!Checkout.take(copy, item, 1)) return null;
            return copy;
        }
    }

    static Recipe[] recipes;
    static Component tr(String key, Object... args) {
        return Component.translatable("kitchen.tavern." + key, args);
    }
    static int dish(int batch) { return (batch - 1) / 5; }
    static int phase(int batch) { return batch == 0 ? 0 : (batch - 1) % 5 + 1; }
    static boolean hot(int batch) { return batch != 0 && phase(batch) < 5; }

    @Override public void onInitialize() {
        recipes = new Recipe[] {
            new Recipe(ModItems.TAVERN_STEW, Items.BEEF, Items.CARROT, Items.POTATO, Items.BOWL),
            new Recipe(ModItems.MEAT_PIE, Items.BEEF, Items.WHEAT, Items.EGG, Items.BOWL),
            new Recipe(ModItems.HONEY_BREAD, Items.WHEAT, Items.WHEAT, Items.HONEYCOMB),
            new Recipe(ModItems.BERRY_TART, Items.SWEET_BERRIES, Items.SWEET_BERRIES, Items.WHEAT, Items.EGG)
        };
        oven = register("tavern_oven", new Oven(props("tavern_oven", Blocks.FURNACE)
            .lightLevel(s -> hot(s.getValue(BATCH)) ? 12 : 0)));
        tray = register("serving_tray", new Tray(props("serving_tray", Blocks.DARK_OAK_PLANKS).noOcclusion()));
        CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB,
            Identifier.fromNamespaceAndPath("tavern","tavern"))).register(out -> {
                out.accept(oven.asItem()); out.accept(tray.asItem());
            });
        UseBlockCallback.EVENT.register((p, level, hand, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || p.isSpectator() || p.isShiftKeyDown() || !p.mayBuild())
                return InteractionResult.PASS;
            var pos = hit.getBlockPos();
            var state = level.getBlockState(pos);
            if (!state.is(oven) && !state.is(tray)) return InteractionResult.PASS;
            if (level instanceof ServerLevel server) {
                if (state.is(oven)) useOven(server, pos, state, p);
                else useTray(server, pos, state, p, hit);
            }
            return InteractionResult.SUCCESS;
        });
    }

    static BlockBehaviour.Properties props(String name, Block base) {
        return BlockBehaviour.Properties.ofFullCopy(base).strength(1.8f)
            .pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE)
            .setId(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("tavern", name)));
    }
    static <T extends Block> T register(String name, T block) {
        var id = Identifier.fromNamespaceAndPath("tavern", name);
        Registry.register(BuiltInRegistries.BLOCK, id, block);
        Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(block,
            new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()));
        return block;
    }

    static class Oven extends HorizontalDirectionalBlock {
        Oven(Properties props) {
            super(props);
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.SOUTH).setValue(BATCH, 0));
        }
        protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            b.add(FACING, BATCH);
        }
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());
        }
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
            if (!level.isClientSide() && !old.is(this) && hot(state.getValue(BATCH)))
                level.scheduleTick(pos, this, 40);
        }
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource rnd) {
            int b = state.getValue(BATCH);
            if (!hot(b)) return;
            var next = state.setValue(BATCH,b+1);
            if (!level.setBlock(pos,next,3,512)) return;
            var face = state.getValue(FACING);
            level.sendParticles(ParticleTypes.SMOKE, pos.getX()+.5+face.getStepX()*.54,
                pos.getY()+.68, pos.getZ()+.5+face.getStepZ()*.54, 2,.055,.025,.055,.008);
            if (hot(b+1)) {
                level.scheduleTick(pos,this,40);
                Ambience.sound(level,pos,SoundEvents.FURNACE_FIRE_CRACKLE,.5f,1f);
                return;
            }
            Ambience.sound(level,pos,SoundEvents.EXPERIENCE_ORB_PICKUP,.65f,1.35f);
            serve(level,pos,next,dish(b));
        }
        protected List<ItemStack> getDrops(BlockState state,net.minecraft.world.level.storage.loot.LootParams.Builder params) {
            var drops = new ArrayList<>(super.getDrops(state,params));
            int b = state.getValue(BATCH);
            if (b != 0) {
                Recipe recipe = recipes[dish(b)];
                if (hot(b)) for (Item item:recipe.ingredients) drops.add(new ItemStack(item));
                else drops.add(new ItemStack(recipe.meal));
            }
            return drops;
        }
    }

    static class Tray extends HorizontalDirectionalBlock {
        Tray(Properties props) {
            super(props);
            registerDefaultState(defaultBlockState().setValue(FACING,Direction.SOUTH).setValue(PLATES,0));
        }
        protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(FACING,PLATES); }
        protected boolean canSurvive(BlockState s,LevelReader l,BlockPos p) {
            var below=l.getBlockState(p.below());
            return below.isFaceSturdy(l,p.below(),Direction.UP) || below.is(TavernBlocks.BAR_COUNTER)
                || below.is(Decor.corner) || below.is(TavernBlocks.TAVERN_TABLE);
        }
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            var s=defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());
            return canSurvive(s,c.getLevel(),c.getClickedPos()) ? s : null;
        }
        protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess a,BlockPos p,Direction d,BlockPos n,BlockState next,net.minecraft.util.RandomSource rnd) {
            if(d==Direction.DOWN&&!canSurvive(s,l,p))return Blocks.AIR.defaultBlockState();
            return super.updateShape(s,l,a,p,d,n,next,rnd);
        }
        protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext ctx) {
            return box(0,0,0,16,s.getValue(PLATES)==0?2:4.5,16);
        }
        protected List<ItemStack> getDrops(BlockState s,net.minecraft.world.level.storage.loot.LootParams.Builder params) {
            var drops = new ArrayList<>(super.getDrops(s,params));
            for(int i=0;i<4;i++)if((s.getValue(PLATES)&(1<<i))!=0)drops.add(new ItemStack(recipes[i].meal));
            return drops;
        }
    }

    // One fixed quadrant per recipe. The block state persists across chunk unloads.
    static int quadrant(BlockState state, BlockHitResult hit) {
        var p=hit.getBlockPos(); var v=hit.getLocation();
        var front=state.getValue(HorizontalDirectionalBlock.FACING);
        var right=front.getCounterClockWise();
        double x=v.x-p.getX()-.5,z=v.z-p.getZ()-.5;
        return (x*right.getStepX()+z*right.getStepZ()>=0?1:0) + (x*front.getStepX()+z*front.getStepZ()>=0?2:0);
    }
    static boolean serve(ServerLevel level, BlockPos pos, BlockState ready, int i) {
        for (Direction side:SIDES) {
            var target=pos.relative(side);
            if(!level.hasChunkAt(target))continue;
            var s=level.getBlockState(target);
            if(!s.is(tray)||(s.getValue(PLATES)&(1<<i))!=0)continue;
            if(!level.setBlock(pos,ready.setValue(BATCH,0),2,512))return false;
            if(level.setBlock(target,s.setValue(PLATES,s.getValue(PLATES)|(1<<i)),2,512))return true;
            level.setBlock(pos,ready,2,512);
            return false;
        }
        return false;
    }
    static void take(Player p,ServerLevel l,BlockPos pos,BlockState next,int i) {
        var copy=Checkout.copy(p);
        if(!Checkout.add(p,copy,recipes[i].meal,1)){p.sendSystemMessage(tr("full"));return;}
        if(l.setBlock(pos,next,3,512)){
            Checkout.apply(p,copy);
            Ambience.sound(l,pos,SoundEvents.ITEM_PICKUP,.5f,.95f);
        }
    }
    static void useTray(ServerLevel l,BlockPos pos,BlockState s,Player p,BlockHitResult hit) {
        int mask=s.getValue(PLATES);
        ItemStack hand=p.getMainHandItem();
        if (hand.isEmpty()) {
            if(mask==0){p.sendSystemMessage(tr("empty"));return;}
            int i=quadrant(s,hit);
            if((mask&(1<<i))==0){
                if(Integer.bitCount(mask)==1)i=Integer.numberOfTrailingZeros(mask);
                else {p.sendSystemMessage(tr("aim"));return;}
            }
            take(p,l,pos,s.setValue(PLATES,mask^(1<<i)),i);
            return;
        }
        for(int i=0;i<recipes.length;i++) {
            if(!ItemStack.isSameItemSameComponents(hand,new ItemStack(recipes[i].meal)))continue;
            if((mask&(1<<i))!=0){p.sendSystemMessage(tr("already"));return;}
            if(l.setBlock(pos,s.setValue(PLATES,mask|(1<<i)),2,512)){
                hand.consume(1,p);
                Ambience.sound(l,pos,SoundEvents.WOOD_HIT,.45f,1.25f);
            }
            return;
        }
        p.sendSystemMessage(tr("empty"));
    }
    static void useOven(ServerLevel l,BlockPos pos,BlockState state,Player p) {
        int b=state.getValue(BATCH);
        if(b==0) {
            p.openMenu(new SimpleMenuProvider((id,inv,user)->new Menu(id,inv,user,l,pos.immutable()),tr("title")));
        }else if(hot(b)) {
            p.sendSystemMessage(tr("baking",new ItemStack(recipes[dish(b)].meal).getHoverName(),2*(5-phase(b))));
        }else take(p,l,pos,state.setValue(BATCH,0),dish(b));
    }
    static class Menu extends ChestMenu {
        final Player viewer;
        final BlockPos pos;
        final ServerLevel level;
        Menu(int id,Inventory inv,Player player,ServerLevel l,BlockPos at){
            super(MenuType.GENERIC_9x5,id,inv,new SimpleContainer(45),5);
            viewer=player;level=l;pos=at;
            draw();
        }
        @Override public boolean stillValid(Player p){
            if(p!=viewer||p.level()!=level||p.isSpectator()||!p.isAlive()||!p.mayBuild()
                ||p.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)>36)return false;
            var s=level.getBlockState(pos);
            return s.is(oven)&&s.getValue(BATCH)==0;
        }
        @Override public ItemStack quickMoveStack(Player p,int slot){return ItemStack.EMPTY;}
        void draw(){
            for(int i=0;i<4;i++){
                var recipe=recipes[i];
                int row=9*i;
                var icon=new ItemStack(recipe.meal);
                boolean ready=recipe.prepare(viewer)!=null || (recipe.withoutBowl(viewer)!=null && recipe.shelf(level,pos)!=null);
                icon.set(DataComponents.LORE,new ItemLore(List.of(tr(ready?"cook":"need"))));
                getContainer().setItem(row,icon);
                for(int j=0;j<recipe.ingredients.length;j++){
                    var ing=new ItemStack(recipe.ingredients[j]);
                    getContainer().setItem(row+2+j,ing);
                }
                var button=new ItemStack(ready?Items.EMERALD:Items.BARRIER);
                button.set(DataComponents.CUSTOM_NAME,tr(ready?"cook":"need"));
                getContainer().setItem(row+8,button);
            }
            var help=new ItemStack(tray.asItem());
            help.set(DataComponents.CUSTOM_NAME,tr("tray"));
            help.set(DataComponents.LORE,new ItemLore(List.of(tr("hint"))));
            getContainer().setItem(40,help);
        }
        @Override public void clicked(int slot,int mouse,ContainerInput mode,Player p){
            if(!stillValid(p))return;
            if(mode==ContainerInput.PICKUP&&mouse==0&&slot>=0&&slot<36&&(slot%9==0||slot%9==8)&&getCarried().isEmpty()){
                int i=slot/9;
                var copy=recipes[i].prepare(p);
                BlockPos source=null;
                BlockState shelfState=null;
                if(copy==null){
                    copy=recipes[i].withoutBowl(p);
                    if(copy!=null)source=recipes[i].shelf(level,pos);
                    if(source==null)copy=null;
                    else {
                        shelfState=level.getBlockState(source);
                        if(!level.setBlock(source,shelfState.setValue(DishShelf.COUNT,shelfState.getValue(DishShelf.COUNT)-1),2,512))copy=null;
                    }
                }
                if(copy==null)p.sendSystemMessage(tr("need"));
                else if(level.setBlock(pos,level.getBlockState(pos).setValue(BATCH,1+5*i),3,512)){
                    Checkout.apply(p,copy);
                    level.scheduleTick(pos,oven,40);
                    Ambience.sound(level,pos,SoundEvents.FURNACE_FIRE_CRACKLE,.65f,1f);
                    if(p instanceof net.minecraft.server.level.ServerPlayer server)server.closeContainer();
                    return;
                }else if(source!=null)level.setBlock(source,shelfState,2,512);
            }
            draw();broadcastFullState();sendAllDataToRemote();
        }
    }
}



