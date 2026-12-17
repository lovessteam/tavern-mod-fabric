package ru.tavernmod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class TavernBlocks {
    private static final int FERMENTATION_TICKS = 20 * 60 * 2;
    private static final Map<BarrelKey, FermentationBatch> BATCHES = new HashMap<>();

    public static final Block FERMENTING_BARREL = registerBarrel();
    public static final Block GRAPE_BUSH = registerGrapeBush();

    private TavernBlocks() {}

    private static Block registerGrapeBush() {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, "grape_bush");
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = new GrapeBushBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH).setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, id, block);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Item item = new BlockItem(block, new Item.Properties().setId(itemKey));
        Registry.register(BuiltInRegistries.ITEM, id, item);
        return block;
    }

    private static Block registerBarrel() {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, "fermenting_barrel");
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = new BarrelBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BARREL).setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, id, block);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Item item = new BlockItem(block, new Item.Properties().setId(itemKey));
        Registry.register(BuiltInRegistries.ITEM, id, item);
        return block;
    }

    public static void initialize() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries -> {
            entries.accept(FERMENTING_BARREL);
            entries.accept(GRAPE_BUSH);
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> tickFermentation());

        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            var heldStack = player.getItemInHand(hand);
            if (heldStack.is(ModItems.GRAPES)
                    && hit.getDirection() == net.minecraft.core.Direction.UP) {
                BlockPos plantingPos = hit.getBlockPos().above();
                if (level.getBlockState(plantingPos).canBeReplaced()
                        && GRAPE_BUSH.defaultBlockState().canSurvive(level, plantingPos)) {
                    if (!level.isClientSide()) {
                        level.setBlock(plantingPos, GRAPE_BUSH.defaultBlockState(), 3);
                        if (!player.getAbilities().instabuild) {
                            heldStack.shrink(1);
                        }
                    }
                    return InteractionResult.SUCCESS;
                }
            }

            if (!level.getBlockState(hit.getBlockPos()).is(FERMENTING_BARREL)) {
                return InteractionResult.PASS;
            }
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }

            ServerLevel serverLevel = (ServerLevel) level;
            BlockPos pos = hit.getBlockPos().immutable();
            BarrelKey key = new BarrelKey(serverLevel, pos);
            var held = player.getItemInHand(hand);
            FermentationBatch batch = BATCHES.get(key);

            if (batch != null) {
                if (!batch.ready) {
                    player.sendSystemMessage(Component.translatable("message.tavern.fermenting",
                        Math.max(1, (batch.ticksRemaining + 1199) / 1200)));
                    return InteractionResult.SUCCESS;
                }
                if (!held.is(ModItems.ALCOHOL_BOTTLE)) {
                    player.sendSystemMessage(Component.translatable("message.tavern.need_bottle"));
                    return InteractionResult.SUCCESS;
                }

                held.shrink(1);
                var finishedDrink = new net.minecraft.world.item.ItemStack(batch.result);
                if (!player.addItem(finishedDrink)) {
                    serverLevel.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(serverLevel,
                        pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, finishedDrink));
                }
                BATCHES.remove(key);
                serverLevel.playSound(null, pos, TavernSounds.BARREL_POUR,
                    SoundSource.BLOCKS, 0.9F, 1.0F);
                player.sendSystemMessage(Component.translatable("message.tavern.wine_ready"));
                return InteractionResult.SUCCESS;
            }

            if (held.is(ModItems.GRAPES) && held.getCount() >= 3) {
                held.shrink(3);
                BATCHES.put(key, new FermentationBatch(ModItems.RED_WINE, FERMENTATION_TICKS));
                serverLevel.playSound(null, pos, TavernSounds.BARREL_OPEN,
                    SoundSource.BLOCKS, 0.8F, 1.0F);
                player.sendSystemMessage(Component.translatable("message.tavern.started_red_wine"));
                return InteractionResult.SUCCESS;
            }
            if (held.is(Items.GLOW_BERRIES) && held.getCount() >= 3) {
                held.shrink(3);
                BATCHES.put(key, new FermentationBatch(ModItems.BERRY_WINE, FERMENTATION_TICKS));
                serverLevel.playSound(null, pos, TavernSounds.BARREL_OPEN,
                    SoundSource.BLOCKS, 0.8F, 1.0F);
                player.sendSystemMessage(Component.translatable("message.tavern.started_berry_wine"));
                return InteractionResult.SUCCESS;
            }

            player.sendSystemMessage(Component.translatable("message.tavern.barrel_instructions"));
            return InteractionResult.SUCCESS;
        });
    }

    private static void tickFermentation() {
        Iterator<Map.Entry<BarrelKey, FermentationBatch>> iterator = BATCHES.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<BarrelKey, FermentationBatch> entry = iterator.next();
            BarrelKey key = entry.getKey();
            FermentationBatch batch = entry.getValue();

            if (!key.level.getBlockState(key.pos).is(FERMENTING_BARREL)) {
                iterator.remove();
                continue;
            }
            if (!batch.ready && --batch.ticksRemaining <= 0) {
                batch.ready = true;
                key.level.playSound(null, key.pos, TavernSounds.BARREL_BUBBLE,
                    SoundSource.BLOCKS, 0.8F, 1.0F);
            }
        }
    }

    private record BarrelKey(ServerLevel level, BlockPos pos) {}

    private static final class FermentationBatch {
        private final Item result;
        private int ticksRemaining;
        private boolean ready;

        private FermentationBatch(Item result, int ticksRemaining) {
            this.result = result;
            this.ticksRemaining = ticksRemaining;
        }
    }
}
