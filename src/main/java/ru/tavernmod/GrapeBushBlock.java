package ru.tavernmod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class GrapeBushBlock extends SweetBerryBushBlock {
    public GrapeBushBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (state.getValue(AGE) < MAX_AGE - 1) {
            return super.useItemOn(itemStack, state, level, pos, player, hand, hitResult);
        }

        if (!level.isClientSide()) {
            int count = 1 + level.getRandom().nextInt(2);
            ItemStack grapes = new ItemStack(ModItems.GRAPES, count);
            if (!player.addItem(grapes)) {
                Block.popResource(level, pos, grapes);
            }
            level.setBlock(pos, state.setValue(AGE, 1), 2);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos,
            net.minecraft.util.RandomSource random) {
        super.randomTick(state, level, pos, random);
    }
}
