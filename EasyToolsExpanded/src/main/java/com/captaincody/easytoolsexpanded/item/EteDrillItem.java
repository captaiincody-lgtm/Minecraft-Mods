package com.captaincody.easytoolsexpanded.item;

import com.captaincody.easytoolsexpanded.tool.ToolBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 3x3 Drill item: mines a 3x3 plane perpendicular to the player's look direction on both stone/minerals
 * and dirt/sand/gravel. Sneaking switches to 1x1 precision mining, and breaking stops immediately if
 * the drill turns Broken.
 */
public class EteDrillItem extends EteToolItem {
    private static final ThreadLocal<Boolean> BREAKING = ThreadLocal.withInitial(() -> false);

    public EteDrillItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miningEntity) {
        boolean result = super.mineBlock(stack, level, state, pos, miningEntity);
        if (BREAKING.get() || level.isClientSide() || !(miningEntity instanceof ServerPlayer player)) {
            return result;
        }
        if (player.isShiftKeyDown() || ToolBuilder.isBroken(stack) || !stack.isCorrectToolForDrops(state)) {
            return result;
        }

        Direction.Axis axis = Direction.orderedByNearest(player)[0].getAxis();
        BREAKING.set(true);
        try {
            for (int du = -1; du <= 1; du++) {
                for (int dv = -1; dv <= 1; dv++) {
                    if (du == 0 && dv == 0) {
                        continue;
                    }
                    if (ToolBuilder.isBroken(stack)) {
                        return result;
                    }
                    BlockPos target = switch (axis) {
                        case Y -> pos.offset(du, 0, dv);
                        case X -> pos.offset(0, dv, du);
                        case Z -> pos.offset(du, dv, 0);
                    };
                    BlockState neighbor = level.getBlockState(target);
                    if (neighbor.isAir() || neighbor.getDestroySpeed(level, target) < 0.0F) {
                        continue;
                    }
                    if (!stack.isCorrectToolForDrops(neighbor)) {
                        continue;
                    }
                    player.gameMode.destroyBlock(target);
                }
            }
        } finally {
            BREAKING.set(false);
        }
        return result;
    }
}
