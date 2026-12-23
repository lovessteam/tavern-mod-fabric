package ru.tavernmod;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.BlockHitResult;

public final class HerbPlantBlock extends SweetBerryBushBlock {
    public HerbPlantBlock(BlockBehaviour.Properties properties) { super(properties); }

    @Override
    protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (state.getValue(AGE) < MAX_AGE - 1) return super.useItemOn(itemStack, state, level, pos, player, hand, hitResult);
        if (!level.isClientSide()) {
            ItemStack leaves = new ItemStack(ModItems.HERB_LEAF, 1 + level.getRandom().nextInt(3));
            if (!player.addItem(leaves)) Block.popResource(level, pos, leaves);
            level.setBlock(pos, state.setValue(AGE, 1), 2);
            if (level instanceof ServerLevel serverLevel) {
                ModItems.grantAdvancement(serverLevel, player, "own_harvest");
            }
        }
        return InteractionResult.SUCCESS;
    }
}
