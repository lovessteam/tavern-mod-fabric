package ru.tavernmod;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.sounds.SoundSource;

public final class TavernBlocks {
    public static final Block FERMENTING_BARREL = registerBarrel();

    private TavernBlocks() {}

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
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries ->
            entries.accept(FERMENTING_BARREL));

        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level.getBlockState(hit.getBlockPos()).is(FERMENTING_BARREL)) {
                if (!level.isClientSide()) {
                    level.playSound(null, hit.getBlockPos(), TavernSounds.BARREL_OPEN,
                        SoundSource.BLOCKS, 0.8F, 0.95F + level.getRandom().nextFloat() * 0.1F);
                }
            }
            return InteractionResult.PASS;
        });
    }
}
