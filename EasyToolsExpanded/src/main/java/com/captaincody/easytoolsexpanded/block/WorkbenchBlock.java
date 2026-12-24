package com.captaincody.easytoolsexpanded.block;

import com.captaincody.easytoolsexpanded.menu.WorkbenchMenu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Workbench: a 2-block-wide table that works like a bed.
 * <ul>
 *   <li>The player places the MAIN half; the SIDE half appears to the player's right.</li>
 *   <li>Breaking either half removes both. Only MAIN drops the item (see the loot table).</li>
 *   <li>TIER (0-3) is the upgrade level: it sets the look and the bank's capacity. Upgrading arrives in milestone 4.</li>
 *   <li>The MAIN half holds the {@link WorkbenchBlockEntity} with the material bank.</li>
 * </ul>
 */
public class WorkbenchBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<WorkbenchPart> PART = EnumProperty.create("part", WorkbenchPart.class);
    public static final int MAX_TIER = 3;
    public static final IntegerProperty TIER = IntegerProperty.create("tier", 0, MAX_TIER);

    /** The table itself, 15 pixels high. The tools lying on top are decoration only. */
    private static final VoxelShape TABLE = Block.box(0, 0, 0, 16, 15, 16);
    /** The table plus the solid back wall, which stands on the side away from FACING. */
    private static final VoxelShape FACING_NORTH = Shapes.or(TABLE, Block.box(0, 15, 13.5, 16, 26.5, 15.5));
    private static final VoxelShape FACING_EAST = Shapes.or(TABLE, Block.box(0.5, 15, 0, 2.5, 26.5, 16));
    private static final VoxelShape FACING_SOUTH = Shapes.or(TABLE, Block.box(0, 15, 0.5, 16, 26.5, 2.5));
    private static final VoxelShape FACING_WEST = Shapes.or(TABLE, Block.box(13.5, 15, 0, 15.5, 26.5, 16));

    private static final Component TITLE = Component.translatable("container.easytoolsexpanded.workbench");

    public WorkbenchBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART, WorkbenchPart.MAIN)
                .setValue(TIER, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, TIER);
    }

    /**
     * The direction from this half to the other half.
     * FACING points toward the player who placed it, so the player's right-hand side
     * is FACING rotated counter-clockwise.
     */
    public static Direction directionToOtherHalf(BlockState state) {
        Direction facing = state.getValue(FACING);
        return state.getValue(PART) == WorkbenchPart.MAIN ? facing.getCounterClockWise() : facing.getClockWise();
    }

    /** Position of the MAIN half, which owns the block entity. */
    public static BlockPos mainPos(BlockState state, BlockPos pos) {
        return state.getValue(PART) == WorkbenchPart.MAIN ? pos : pos.relative(directionToOtherHalf(state));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == WorkbenchPart.MAIN ? new WorkbenchBlockEntity(pos, state) : null;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos sidePos = context.getClickedPos().relative(facing.getCounterClockWise());
        Level level = context.getLevel();

        // No room for the second half: don't place at all.
        if (!level.getWorldBorder().isWithinBounds(sidePos) || !level.getBlockState(sidePos).canBeReplaced(context)) {
            return null;
        }
        return this.defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()) {
            BlockPos sidePos = pos.relative(directionToOtherHalf(state));
            level.setBlock(sidePos, state.setValue(PART, WorkbenchPart.SIDE), Block.UPDATE_ALL);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess scheduledTickAccess,
            BlockPos pos, Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        if (direction == directionToOtherHalf(state)) {
            boolean otherHalfIntact = neighbourState.is(this) && neighbourState.getValue(PART) != state.getValue(PART);
            // If the other half is gone, this half goes too.
            return otherHalfIntact ? state : Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, scheduledTickAccess, pos, direction, neighbourPos, neighbourState, random);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // In creative, breaking the SIDE half must not make the MAIN half drop an item (same trick as beds).
        if (!level.isClientSide() && player.preventsBlockDrops() && state.getValue(PART) == WorkbenchPart.SIDE) {
            BlockPos mainPos = pos.relative(directionToOtherHalf(state));
            BlockState mainState = level.getBlockState(mainPos);
            if (mainState.is(this) && mainState.getValue(PART) == WorkbenchPart.MAIN) {
                level.setBlock(mainPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, LevelEvent.PARTICLES_DESTROY_BLOCK, mainPos, Block.getId(mainState));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide()) {
            BlockPos main = mainPos(state, pos);
            if (level.getBlockEntity(main) instanceof WorkbenchBlockEntity bench) {
                player.openMenu(new SimpleMenuProvider(
                        (containerId, playerInventory, p) -> new WorkbenchMenu(containerId, playerInventory,
                                ContainerLevelAccess.create(level, main), bench),
                        TITLE));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case EAST -> FACING_EAST;
            case SOUTH -> FACING_SOUTH;
            case WEST -> FACING_WEST;
            default -> FACING_NORTH;
        };
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
}
