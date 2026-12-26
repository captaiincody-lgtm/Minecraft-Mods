package com.captaincody.easystorageexpanded.block;

import com.captaincody.easystorageexpanded.menu.TerminalMenu;
import com.captaincody.easystorageexpanded.registry.ModBlocks;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The storage terminal, 2 blocks wide. It places and breaks as one, like a bed.
 * CRYSTAL is the tier of the crystal in the holder (0 when empty), so the block shows it.
 */
public class TerminalBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<TerminalPart> PART = EnumProperty.create("part", TerminalPart.class);
    public static final IntegerProperty CRYSTAL = IntegerProperty.create("crystal", 0, StoreType.MAX_TIER);

    /** On while there is any storage, in the holder or in an extender. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private static final Component TITLE = Component.translatable("container.easystorageexpanded.terminal");

    // Facing north: the front is at z = 0, and the holder block is at the screen's west side.
    // Both halves share one table: a body with a top that sticks out a little.
    private static final double[][] SCREEN_BOXES = {{0, 0, 2, 15, 5, 14}, {0, 5, 1, 16, 7, 15}, {0, 7, 8, 16, 16, 11}};
    private static final double[][] HOLDER_BOXES = {{1, 0, 2, 16, 5, 14}, {0, 5, 1, 16, 7, 15}, {4, 7, 4, 12, 9, 12}, {6, 9, 6, 10, 16, 10}};

    public TerminalBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH).setValue(PART, TerminalPart.SCREEN).setValue(CRYSTAL, 0).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, CRYSTAL, LIT);
    }

    // ---------------------------------------------------------------- the two halves

    /** FACING points at the player who placed it, so their right-hand side is counter-clockwise from it. */
    public static Direction directionToOtherHalf(BlockState state) {
        Direction facing = state.getValue(FACING);
        return state.getValue(PART) == TerminalPart.SCREEN ? facing.getCounterClockWise() : facing.getClockWise();
    }

    /** The terminal that either half belongs to, or null if it isn't loaded. */
    public static TerminalBlockEntity find(Level level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof TerminalBlock)) {
            return null;
        }
        BlockPos main = state.getValue(PART) == TerminalPart.SCREEN ? pos : pos.relative(directionToOtherHalf(state));
        return level.isLoaded(main) && level.getBlockEntity(main) instanceof TerminalBlockEntity terminal ? terminal : null;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == TerminalPart.SCREEN ? new TerminalBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlocks.TERMINAL_ENTITY.get()) {
            return null;
        }
        return (tickLevel, pos, tickState, entity) -> ((TerminalBlockEntity) entity).serverTick((ServerLevel) tickLevel);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos other = context.getClickedPos().relative(facing.getCounterClockWise());
        Level level = context.getLevel();
        if (!level.getWorldBorder().isWithinBounds(other) || !level.getBlockState(other).canBeReplaced(context)) {
            return null;
        }
        return this.defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()) {
            level.setBlock(pos.relative(directionToOtherHalf(state)), state.setValue(PART, TerminalPart.HOLDER), Block.UPDATE_ALL);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
            BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (direction == directionToOtherHalf(state) && !(neighbour.is(this) && neighbour.getValue(PART) != state.getValue(PART))) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbour, random);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // In creative, breaking the holder must not make the screen drop the terminal item (same trick as beds).
        // Its contents still drop: those come from the block entity.
        if (!level.isClientSide() && player.preventsBlockDrops() && state.getValue(PART) == TerminalPart.HOLDER) {
            BlockPos main = pos.relative(directionToOtherHalf(state));
            BlockState mainState = level.getBlockState(main);
            if (mainState.is(this) && mainState.getValue(PART) == TerminalPart.SCREEN) {
                level.setBlock(main, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, LevelEvent.PARTICLES_DESTROY_BLOCK, main, Block.getId(mainState));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    // ---------------------------------------------------------------- using it

    /** Right-clicking the holder with a crystal, tank or workstation puts it straight in. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(PART) == TerminalPart.HOLDER && TerminalBlockEntity.isPart(stack)) {
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            TerminalBlockEntity terminal = find(level, pos, state);
            if (terminal != null && terminal.install(stack)) {
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 1.0F, 1.2F);
                return InteractionResult.SUCCESS;
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /** Opens the terminal. Sneaking on the holder with an empty hand takes the crystal out instead. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            TerminalBlockEntity terminal = find(level, pos, state);
            if (terminal != null && player.isSecondaryUseActive() && state.getValue(PART) == TerminalPart.HOLDER) {
                ItemStack crystal = terminal.parts().removeItem(TerminalBlockEntity.CRYSTAL_SLOT, 1);
                if (!crystal.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(crystal);
                    level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 1.0F, 0.9F);
                }
            } else if (terminal != null) {
                player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new TerminalMenu(id, inventory, terminal), TITLE));
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Now and then the crystal sparkles. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) == 0 && state.getValue(PART) == TerminalPart.HOLDER && state.getValue(CRYSTAL) > 0) {
            level.addParticle(ParticleTypes.WAX_OFF, pos.getX() + 0.35 + random.nextDouble() * 0.3, pos.getY() + 0.65 + random.nextDouble() * 0.35,
                    pos.getZ() + 0.35 + random.nextDouble() * 0.3, 0, 0.5, 0);
        }
    }

    // ---------------------------------------------------------------- shape

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = Shapes.empty();
        for (double[] b : state.getValue(PART) == TerminalPart.SCREEN ? SCREEN_BOXES : HOLDER_BOXES) {
            shape = Shapes.or(shape, switch (state.getValue(FACING)) {
                case EAST -> Block.box(16 - b[5], b[1], b[0], 16 - b[2], b[4], b[3]);
                case SOUTH -> Block.box(16 - b[3], b[1], 16 - b[5], 16 - b[0], b[4], 16 - b[2]);
                case WEST -> Block.box(b[2], b[1], 16 - b[3], b[5], b[4], 16 - b[0]);
                default -> Block.box(b[0], b[1], b[2], b[3], b[4], b[5]);
            });
        }
        return shape;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
}
