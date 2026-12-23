package com.captaincody.easytoolsexpanded.event;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.registry.ModItems;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * 3x3 area mining for the Drill (works on both pickaxe and shovel blocks).
 * Sneaking switches to 1x1 precision mining, and breaking stops immediately if the Drill turns Broken.
 */
@EventBusSubscriber(modid = EasyToolsExpanded.MODID)
public final class DrillEvents {
    private static final ThreadLocal<Boolean> BREAKING = ThreadLocal.withInitial(() -> false);

    private DrillEvents() {}

    @SubscribeEvent
    static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (BREAKING.get() || !(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        if (player.isShiftKeyDown()) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(ModItems.DRILL.get()) || ToolBuilder.isBroken(stack)) {
            return;
        }
        Level level = player.level();
        BlockPos origin = event.getPos();
        BlockState originState = event.getState();
        if (!stack.isCorrectToolForDrops(originState)) {
            return;
        }

        // Mine the 3x3 plane perpendicular to the player's dominant look axis.
        Direction.Axis axis = Direction.orderedByNearest(player)[0].getAxis();
        BREAKING.set(true);
        try {
            for (int du = -1; du <= 1; du++) {
                for (int dv = -1; dv <= 1; dv++) {
                    if (du == 0 && dv == 0) {
                        continue;
                    }
                    if (ToolBuilder.isBroken(stack)) {
                        return;
                    }
                    BlockPos target = switch (axis) {
                        case Y -> origin.offset(du, 0, dv);
                        case X -> origin.offset(0, dv, du);
                        case Z -> origin.offset(du, dv, 0);
                    };
                    BlockState state = level.getBlockState(target);
                    if (state.isAir() || state.getDestroySpeed(level, target) < 0.0F) {
                        continue;
                    }
                    if (!stack.isCorrectToolForDrops(state)) {
                        continue;
                    }
                    player.gameMode.destroyBlock(target);
                }
            }
        } finally {
            BREAKING.set(false);
        }
    }
}
