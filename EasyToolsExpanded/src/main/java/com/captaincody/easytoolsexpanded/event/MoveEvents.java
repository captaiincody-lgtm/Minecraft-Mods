package com.captaincody.easytoolsexpanded.event;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.move.MoveState;
import com.captaincody.easytoolsexpanded.move.WeaponMoves;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;
import com.captaincody.easytoolsexpanded.tool.ToolType;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Drives the weapon moves in {@link WeaponMoves}, and the claymore's no-shield rule. */
@EventBusSubscriber(modid = EasyToolsExpanded.MODID)
public final class MoveEvents {
    private MoveEvents() {}

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        WeaponMoves.tick(event.getEntity());
    }

    /** Last, so an attack another mod cancels doesn't count. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onAttack(AttackEntityEvent event) {
        WeaponMoves.onAttack(event.getEntity());
    }

    /** A claymore takes both hands: no blocking with a shield in the other one, even while the claymore is Broken. */
    @SubscribeEvent
    static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() == InteractionHand.OFF_HAND && event.getItemStack().has(DataComponents.BLOCKS_ATTACKS)
                && ToolType.of(event.getEntity().getMainHandItem().getItem()) == ToolType.CLAYMORE) {
            event.setCancellationResult(InteractionResult.PASS);
            event.setCanceled(true);
        }
    }

    /** A claymore that breaks while blocking stops blocking. */
    @SubscribeEvent
    static void onBlock(LivingShieldBlockEvent event) {
        if (ToolBuilder.isBroken(event.getEntity().getUseItem())) {
            event.setBlocked(false);
            event.getEntity().stopUsingItem();
        }
    }

    /** Landing a polearm slam is safe, unless it ends far below where it started. */
    @SubscribeEvent
    static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && WeaponMoves.state(player).slam() != MoveState.Slam.NONE) {
            event.setDistance(Math.max(0.0, event.getDistance() - WeaponMoves.SLAM_SAFE_FALL));
        }
    }
}
