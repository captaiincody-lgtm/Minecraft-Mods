package com.captaincody.easytoolsexpanded.tool;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Durability rules: tools never disappear (they turn Broken at their last point of durability), and
 * repairs cost grams in exact proportion to the damage.
 *
 * <pre>cost (g) = ceil(damage / max durability * items in head * 90)</pre>
 */
public final class Repairs {
    private Repairs() {}

    // ---------------------------------------------------------------- breaking

    /**
     * Called by ETE tool items before vanilla applies durability loss. Returns the damage vanilla should apply.
     * If the hit would destroy the tool, the tool keeps 1 durability and turns Broken instead.
     */
    public static int onDamage(ItemStack stack, int amount, LivingEntity entity) {
        if (!ToolBuilder.isTool(stack)) {
            return amount;
        }
        if (ToolBuilder.isBroken(stack)) {
            return 0;
        }
        int remaining = stack.getMaxDamage() - stack.getDamageValue();
        if (amount < remaining) {
            return amount;
        }
        ToolBuilder.applyBrokenStats(stack);
        if (entity != null) {
            entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8F, 0.8F);
            if (entity instanceof Player player) {
                // Action-bar message.
                player.sendOverlayMessage(Component.translatable("message.easytoolsexpanded.broken",
                        stack.getHoverName(), ToolBuilder.materialOf(stack).map(EteMaterial::displayName).orElse(Component.empty()))
                        .withStyle(ChatFormatting.RED));
            }
        }
        return Math.max(0, remaining - 1);
    }

    // ---------------------------------------------------------------- repairing

    /** Grams of the head material needed to repair {@code damage} points on this tool. */
    public static int cost(ToolType type, int damage, int maxDamage) {
        if (damage <= 0 || maxDamage <= 0) {
            return 0;
        }
        double grams = (double) damage / maxDamage * type.headCost() * EteMaterial.GRAMS_PER_ITEM;
        return (int) Math.ceil(grams);
    }

    /** What a repair would do with the grams available. */
    public record Plan(int repairedDamage, int grams, boolean full) {
        public static final Plan NONE = new Plan(0, 0, false);

        public boolean possible() {
            return this.repairedDamage > 0;
        }
    }

    /** Plan the biggest repair the bank can pay for. */
    public static Plan plan(ItemStack stack, int gramsAvailable) {
        ToolType type = ToolType.of(stack.getItem());
        if (type == null || !ToolBuilder.isTool(stack)) {
            return Plan.NONE;
        }
        int max = stack.getMaxDamage();
        int damage = stack.getDamageValue();
        if (damage <= 0) {
            return Plan.NONE;
        }
        int fullCost = cost(type, damage, max);
        if (gramsAvailable >= fullCost) {
            return new Plan(damage, fullCost, true);
        }
        // Partial: as many durability points as the grams cover.
        double gramsPerPoint = (double) type.headCost() * EteMaterial.GRAMS_PER_ITEM / max;
        int points = (int) Math.floor(gramsAvailable / gramsPerPoint);
        while (points > 0 && cost(type, points, max) > gramsAvailable) {
            points--;
        }
        if (points <= 0) {
            return new Plan(0, fullCost, false);
        }
        return new Plan(points, cost(type, points, max), false);
    }

    /** Apply a planned repair to the stack (the caller takes the grams from the bank). */
    public static void apply(ItemStack stack, Plan plan, net.minecraft.core.HolderLookup.Provider registries) {
        stack.setDamageValue(Math.max(0, stack.getDamageValue() - plan.repairedDamage()));
        if (ToolBuilder.isBroken(stack)) {
            ToolType type = ToolType.of(stack.getItem());
            EteMaterial head = ToolBuilder.materialOf(stack).orElseThrow();
            EteMaterial rod = ToolBuilder.rodMaterialOf(stack).orElse(EteMaterial.WOOD);
            ToolBuilder.applyWorkingStats(stack, type, head, rod, registries);
        }
    }
}
