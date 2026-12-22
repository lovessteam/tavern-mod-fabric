package ru.tavernmod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class TavernFurnitureBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty SLOT_LEFT = BooleanProperty.create("slot_left");
    public static final BooleanProperty SLOT_MIDDLE = BooleanProperty.create("slot_middle");
    public static final BooleanProperty SLOT_RIGHT = BooleanProperty.create("slot_right");
    public static final BooleanProperty POWDER = BooleanProperty.create("powder");
    private final boolean table;
    private static final VoxelShape TABLE = Shapes.or(
        box(0, 12, 0, 16, 16, 16),
        box(2, 0, 2, 5, 12, 5), box(11, 0, 2, 14, 12, 5),
        box(2, 0, 11, 5, 12, 14), box(11, 0, 11, 14, 12, 14));
    private static final VoxelShape CHAIR = Shapes.or(
        box(2, 7, 2, 14, 9, 14),
        box(2, 0, 2, 4, 7, 4), box(12, 0, 2, 14, 7, 4),
        box(2, 0, 12, 4, 7, 14), box(12, 0, 12, 14, 7, 14),
        box(2, 9, 12, 4, 16, 14), box(12, 9, 12, 14, 16, 14),
        box(2, 13, 12, 14, 16, 14));
    private static final VoxelShape COUNTER = Shapes.or(
        box(0, 0, 2, 16, 13, 14), box(0, 13, 0, 16, 16, 16));
    private static final VoxelShape WINE_RACK = Shapes.or(
        box(1, 0, 2, 3, 16, 4), box(13, 0, 2, 15, 16, 4),
        box(1, 2, 3, 15, 4, 14), box(1, 7, 3, 15, 9, 14), box(1, 12, 3, 15, 14, 14),
        box(3, 4, 5, 5, 7, 12), box(7, 4, 5, 9, 7, 12), box(11, 4, 5, 13, 7, 12));
    private static final VoxelShape HOOKAH = Shapes.or(
        box(5, 0, 5, 11, 3, 11), box(6, 3, 6, 10, 8, 10),
        box(4, 8, 4, 12, 10, 12), box(6, 10, 6, 10, 15, 10),
        box(5, 15, 5, 11, 16, 11), box(10, 12, 7, 15, 14, 9));
    private static final VoxelShape SHELF = Shapes.or(
        box(1, 0, 2, 3, 16, 4), box(13, 0, 2, 15, 16, 4),
        box(1, 5, 2, 15, 7, 14), box(1, 12, 2, 15, 14, 14));

    private final VoxelShape shape;
    private final boolean wineRack;

    public TavernFurnitureBlock(BlockBehaviour.Properties properties, String kind) {
        super(properties);
        this.wineRack = "wine_rack".equals(kind);
        this.table = "tavern_table".equals(kind);
        this.shape = switch (kind) {
            case "tavern_table" -> TABLE;
            case "tavern_chair" -> CHAIR;
            case "bar_counter" -> COUNTER;
            case "bottle_shelf" -> SHELF;
            case "wine_rack" -> WINE_RACK;
            case "hookah" -> HOOKAH;
            default -> Shapes.block();
        };
        BlockState initial = defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        initial = initial.setValue(SLOT_LEFT, false).setValue(SLOT_MIDDLE, false).setValue(SLOT_RIGHT, false);
        if (table) initial = initial.setValue(POWDER, false);
        registerDefaultState(initial);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
        builder.add(SLOT_LEFT, SLOT_MIDDLE, SLOT_RIGHT);
        if (table) builder.add(POWDER);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
            context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }
}
