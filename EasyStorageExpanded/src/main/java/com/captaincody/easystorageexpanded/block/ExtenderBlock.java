package com.captaincody.easystorageexpanded.block;

import java.util.List;
import java.util.stream.IntStream;

import com.captaincody.easystorageexpanded.menu.ExtenderMenu;
import com.captaincody.easystorageexpanded.registry.ModBlocks;
import com.captaincody.easystorageexpanded.storage.StoreItem;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Holds 9 more crystals. It joins a storage terminal by touching either half of it, on any side. */
public class ExtenderBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Which of the 9 sockets on top show a crystal. Seen from the front they go left to right, back row first. */
    public static final List<BooleanProperty> FILLED = IntStream.range(0, ExtenderBlockEntity.CRYSTALS)
            .mapToObj(i -> BooleanProperty.create("crystal_" + i)).toList();

    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 11, 16), Block.box(1, 11, 1, 15, 12, 15));

    private static final Component TITLE = Component.translatable("container.easystorageexpanded.extender");

    public ExtenderBlock(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any().setValue(FACING, Direction.NORTH);
        for (BooleanProperty filled : FILLED) {
            state = state.setValue(filled, false);
        }
        this.registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
        FILLED.forEach(builder::add);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    /** A terminal that an extender here touches, or null. */
    public static TerminalBlockEntity terminal(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos next = pos.relative(direction);
            TerminalBlockEntity terminal = level.isLoaded(next) ? TerminalBlock.find(level, next, level.getBlockState(next)) : null;
            if (terminal != null) {
                return terminal;
            }
        }
        return null;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ExtenderBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlocks.EXTENDER_ENTITY.get()) {
            return null;
        }
        return (tickLevel, pos, tickState, entity) -> ((ExtenderBlockEntity) entity).serverTick((ServerLevel) tickLevel);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** The socket that was clicked, or -1 when it wasn't the top. */
    private static int socket(BlockState state, BlockPos pos, BlockHitResult hit) {
        if (hit.getDirection() != Direction.UP) {
            return -1;
        }
        double x = hit.getLocation().x - pos.getX();
        double z = hit.getLocation().z - pos.getZ();
        // How far from the player's left, and from the back, when looking at the front.
        double left = switch (state.getValue(FACING)) {
            case EAST -> 1 - z;
            case SOUTH -> x;
            case WEST -> z;
            default -> 1 - x;
        };
        double back = switch (state.getValue(FACING)) {
            case EAST -> x;
            case SOUTH -> z;
            case WEST -> 1 - x;
            default -> 1 - z;
        };
        return Math.clamp((int) (back * 3), 0, 2) * 3 + Math.clamp((int) (left * 3), 0, 2);
    }

    /** A crystal goes into the socket it is held over, or else into the first free one. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (StoreItem.isKind(stack, StoreType.ITEM)) {
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            if (level.getBlockEntity(pos) instanceof ExtenderBlockEntity extender) {
                int socket = socket(state, pos, hit);
                if (!(socket >= 0 && extender.install(stack, socket)) && !extender.install(stack)) {
                    return super.useItemOn(stack, state, level, pos, player, hand, hit);
                }
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 1.0F, 1.2F);
                return InteractionResult.SUCCESS;
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /** Opens the extender. Sneaking on a socket with an empty hand takes its crystal out instead. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ExtenderBlockEntity extender) {
            int socket = socket(state, pos, hit);
            if (player.isSecondaryUseActive() && socket >= 0) {
                ItemStack crystal = extender.parts().removeItem(socket, 1);
                if (!crystal.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(crystal);
                    level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 1.0F, 0.9F);
                }
                return InteractionResult.SUCCESS;
            }
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new ExtenderMenu(id, inventory, extender), TITLE));
        }
        return InteractionResult.SUCCESS;
    }

    /** Now and then a filled socket sparkles. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) == 0 && FILLED.stream().anyMatch(state::getValue)) {
            level.addParticle(ParticleTypes.WAX_OFF, pos.getX() + 0.15 + random.nextDouble() * 0.7, pos.getY() + 0.85 + random.nextDouble() * 0.2,
                    pos.getZ() + 0.15 + random.nextDouble() * 0.7, 0, 0.5, 0);
        }
    }
}
