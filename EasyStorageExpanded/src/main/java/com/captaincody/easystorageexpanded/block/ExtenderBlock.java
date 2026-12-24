package com.captaincody.easystorageexpanded.block;

import java.util.List;
import java.util.stream.IntStream;

import com.captaincody.easystorageexpanded.menu.ExtenderMenu;
import com.captaincody.easystorageexpanded.registry.ModBlocks;
import com.captaincody.easystorageexpanded.storage.StoreItem;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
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

/** Holds 9 more crystals. It joins a storage terminal by touching either half of it, on any side. */
public class ExtenderBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Which of the 9 sockets on the front show a crystal. */
    public static final List<BooleanProperty> FILLED = IntStream.range(0, ExtenderBlockEntity.CRYSTALS)
            .mapToObj(i -> BooleanProperty.create("crystal_" + i)).toList();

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

    /** Right-clicking with a crystal puts it in the first free socket. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (StoreItem.isKind(stack, StoreType.ITEM)) {
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            if (level.getBlockEntity(pos) instanceof ExtenderBlockEntity extender && extender.install(stack)) {
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 1.0F, 1.2F);
                return InteractionResult.SUCCESS;
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ExtenderBlockEntity extender) {
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new ExtenderMenu(id, inventory, extender), TITLE));
        }
        return InteractionResult.SUCCESS;
    }
}
