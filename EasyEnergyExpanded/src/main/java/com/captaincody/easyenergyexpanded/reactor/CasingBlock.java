package com.captaincody.easyenergyexpanded.reactor;

import com.captaincody.easyenergyexpanded.registry.ModBlocks;
import com.captaincody.easyenergyexpanded.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;

/** Star Casing, Star Glass and Star Ports. In a finished casing, using any of them opens the reactor. */
public class CasingBlock extends Block {
    /** Part of a finished casing. */
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");

    public CasingBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FORMED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FORMED);
    }

    /** Using a port on casing swaps them, and the other way around. A port also takes water from a bucket. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        boolean toPort = stack.is(ModItems.STAR_PORT.get()) && state.is(ModBlocks.STAR_CASING.get());
        boolean toCasing = stack.is(ModItems.STAR_CASING.get()) && state.is(ModBlocks.STAR_PORT.get());
        if (state.getValue(FORMED) && (toPort || toCasing)) {
            if (!level.isClientSide()) {
                Block now = toPort ? ModBlocks.STAR_PORT.get() : ModBlocks.STAR_CASING.get();
                level.setBlockAndUpdate(pos, now.defaultBlockState().setValue(FORMED, true));
                level.playSound(null, pos, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
                if (!player.hasInfiniteMaterials()) {
                    stack.shrink(1);
                    player.getInventory().placeItemBackInInventory(new ItemStack(state.getBlock()));
                }
                StarReactorBlockEntity reactor = StarReactorBlockEntity.find(level, pos);
                if (reactor != null) {
                    reactor.checkSoon();
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (state.is(ModBlocks.STAR_PORT.get()) && FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())) {
            return InteractionResult.SUCCESS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(FORMED)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            StarReactorBlockEntity reactor = StarReactorBlockEntity.find(level, pos);
            if (reactor != null) {
                reactor.open(player);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** The see-through part. */
    public static class Glass extends CasingBlock {
        public Glass(Properties properties) {
            super(properties);
        }

        @Override
        protected boolean skipRendering(BlockState state, BlockState next, Direction direction) {
            return next.is(this) || super.skipRendering(state, next, direction);
        }

        @Override
        protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }

        @Override
        protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
            return 1.0F;
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state) {
            return true;
        }
    }
}
