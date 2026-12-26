package com.captaincody.easyenergyexpanded.crystal;

import java.util.Map;

import com.captaincody.easyenergyexpanded.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Half a block with a socket on top. Holders under one big crystal lose the walls between them. */
public class CrystalHolderBlock extends Block implements EntityBlock {
    /** Whether a crystal stands on it. */
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");
    /** Which sides have no wall, because the socket goes on there. */
    public static final Map<Direction, BooleanProperty> OPEN = Map.of(
            Direction.NORTH, BlockStateProperties.NORTH, Direction.EAST, BlockStateProperties.EAST,
            Direction.SOUTH, BlockStateProperties.SOUTH, Direction.WEST, BlockStateProperties.WEST);

    private static final VoxelShape BASE = Block.box(0, 0, 0, 16, 8, 16);
    private static final VoxelShape SMALL_CRYSTAL = Shapes.or(BASE, Block.box(4, 8, 4, 12, 24, 12));
    /** The middle of a big crystal, as high as a fence so that nobody walks into it. */
    private static final VoxelShape BIG_CRYSTAL = Block.box(0, 0, 0, 16, 24, 16);

    public CrystalHolderBlock(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any().setValue(FILLED, false);
        for (BooleanProperty open : OPEN.values()) {
            state = state.setValue(open, false);
        }
        this.registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILLED, BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH, BlockStateProperties.WEST);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!state.getValue(FILLED)) {
            return BASE;
        }
        int open = 0;
        for (BooleanProperty side : OPEN.values()) {
            open += state.getValue(side) ? 1 : 0;
        }
        return open == 0 ? SMALL_CRYSTAL : open == 4 ? BIG_CRYSTAL : BASE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrystalHolderBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlocks.CRYSTAL_HOLDER_ENTITY.get()) {
            return null;
        }
        return (tickLevel, pos, tickState, entity) -> ((CrystalHolderBlockEntity) entity).serverTick((ServerLevel) tickLevel);
    }

    /** Using a crystal on a holder puts it in, on whichever free square of holders has room for it. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        int tier = EnergyCrystalItem.tier(stack);
        if (tier == 0 || !(level.getBlockEntity(pos) instanceof CrystalHolderBlockEntity holder)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide()) {
            if (holder.install(stack)) {
                stack.shrink(1);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.5F, 1.4F - tier * 0.12F);
            } else {
                player.sendOverlayMessage(Component.translatable("message.easyenergyexpanded.needs_holders", tier, tier));
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** An empty hand shows what is stored, and takes the crystal out while sneaking. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CrystalHolderBlockEntity holder) {
            if (player.isSecondaryUseActive()) {
                ItemStack crystal = holder.takeOut();
                if (!crystal.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(crystal);
                    level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
                }
            } else {
                CrystalBank bank = holder.bank();
                player.sendOverlayMessage(bank.crystals() == 0 ? Component.translatable("message.easyenergyexpanded.no_crystal")
                        : Component.translatable("message.easyenergyexpanded.stored", Fe.amount(bank.stored()), Fe.amount(bank.capacity()),
                                bank.crystals()));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** Comparators read how full the whole bank is. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof CrystalHolderBlockEntity holder ? holder.bank().signal() : 0;
    }
}
