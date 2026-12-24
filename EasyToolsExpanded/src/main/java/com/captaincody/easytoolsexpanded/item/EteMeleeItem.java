package com.captaincody.easytoolsexpanded.item;

import java.util.List;
import java.util.Optional;

import com.captaincody.easytoolsexpanded.move.WeaponMoves;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;
import com.captaincody.easytoolsexpanded.tool.ToolType;

import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.Level;

/** Longsword, rapier, dagger, claymore and polearm: each swings in its own way, and most have a right-click move. */
public class EteMeleeItem extends EteToolItem {
    /** @param swingTicks how long the swing is drawn for (vanilla: 6) */
    public EteMeleeItem(Properties properties, SwingAnimationType swing, int swingTicks) {
        super(properties.component(DataComponents.SWING_ANIMATION, new SwingAnimation(swing, swingTicks)));
    }

    /** The claymore's block: like a shield, but it lets part of the damage through. */
    public static Properties blocking(Properties properties) {
        return properties.delayedComponent(DataComponents.BLOCKS_ATTACKS, context -> new BlocksAttacks(
                WeaponMoves.CLAYMORE_BLOCK_DELAY,
                1.0F,
                List.of(new BlocksAttacks.DamageReduction(90.0F, Optional.empty(), 0.0F, WeaponMoves.CLAYMORE_BLOCK)),
                new BlocksAttacks.ItemDamageFunction(3.0F, 1.0F, 1.0F),
                Optional.of(context.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
                Optional.of(SoundEvents.SHIELD_BLOCK),
                Optional.of(SoundEvents.SHIELD_BREAK)));
    }

    /**
     * Only switching weapons lowers and raises the hand. By default every change to the stack does, and each hit costs
     * durability, so the weapon would drop out of view in the middle of a swing.
     */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem())
                || !ToolBuilder.materialOf(oldStack).equals(ToolBuilder.materialOf(newStack));
    }

    /** Moves need the weapon in the main hand, in working order. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ToolType type = ToolType.of(this);
        if (hand != InteractionHand.MAIN_HAND || type == null || ToolBuilder.isBroken(player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        }
        if (type == ToolType.CLAYMORE) {
            return super.use(level, player, hand);
        }
        return WeaponMoves.use(player, player.getItemInHand(hand), type);
    }
}
