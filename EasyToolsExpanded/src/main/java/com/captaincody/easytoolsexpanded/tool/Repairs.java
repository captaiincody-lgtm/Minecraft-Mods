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
 * <pre>cost (g) = ceil(damage / max durability * items it took to make * 90)</pre>
 * (a tool's head, or an armor piece).
 */
public final class Repairs {
    private Repairs() {}

    // ---------------------------------------------------------------- breaking

    /**
     * Called by ETE tool items before vanilla applies durability loss. Returns the damage vanilla should apply.
     * If the hit would destroy the tool, the tool keeps 1 durability and turns Broken instead.
     */
    public static int onDamage(ItemStack stack, int amount, LivingEntity entity) {
        if (!ToolBuilder.isGear(stack)) {
            return amount;
        }
        if (ToolBuilder.isBroken(stack)) {
            return 0;
        }
        // Every use that wears a tool (a block mined, a log stripped, ...) is worth 1 experience. Weapons earn theirs
        // by the damage they deal (GemEvents).
        if (amount > 0 && entity instanceof Player user && ToolBuilder.isMiningTool(stack)) {
            Leveling.addXp(stack, 1, user);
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
                        stack.getHoverName(), ToolBuilder.repairMaterialOf(stack).map(EteMaterial::displayName).orElse(Component.empty()))
                        .withStyle(ChatFormatting.RED));
            }
        }
        return Math.max(0, remaining - 1);
    }

    // ---------------------------------------------------------------- repairing

    /** Grams of material needed to repair {@code damage} points on gear that took {@code items} items to make. */
    public static int cost(int items, int damage, int maxDamage) {
        if (damage <= 0 || maxDamage <= 0) {
            return 0;
        }
        double grams = (double) damage / maxDamage * items * EteMaterial.GRAMS_PER_ITEM;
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
        int items = ToolBuilder.repairItemCost(stack);
        if (items <= 0 || !ToolBuilder.isGear(stack)) {
            return Plan.NONE;
        }
        int max = stack.getMaxDamage();
        int damage = stack.getDamageValue();
        if (damage <= 0) {
            return Plan.NONE;
        }
        int fullCost = cost(items, damage, max);
        if (gramsAvailable >= fullCost) {
            return new Plan(damage, fullCost, true);
        }
        // Partial: as many durability points as the grams cover.
        double gramsPerPoint = (double) items * EteMaterial.GRAMS_PER_ITEM / max;
        int points = (int) Math.floor(gramsAvailable / gramsPerPoint);
        while (points > 0 && cost(items, points, max) > gramsAvailable) {
            points--;
        }
        if (points <= 0) {
            return new Plan(0, fullCost, false);
        }
        return new Plan(points, cost(items, points, max), false);
    }

    /** Apply a planned repair to the stack (the caller takes the grams from the bank). */
    public static void apply(ItemStack stack, Plan plan, net.minecraft.core.HolderLookup.Provider registries) {
        stack.setDamageValue(Math.max(0, stack.getDamageValue() - plan.repairedDamage()));
        // Armor is always rebuilt, so pieces plated in an older version pick up the current durability.
        if (ToolBuilder.isBroken(stack) || Plating.isPlated(stack)) {
            ToolBuilder.restoreWorkingStats(stack, registries);
        }
    }
}
