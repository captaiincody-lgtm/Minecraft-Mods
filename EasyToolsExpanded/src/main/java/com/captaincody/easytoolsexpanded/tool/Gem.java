package com.captaincody.easytoolsexpanded.tool;

import com.captaincody.easytoolsexpanded.item.GemItem;

import net.minecraft.world.item.ItemStack;

/** One kind of gem at one tier (1 to 3 or 5, see {@link GemType#maxTier}). Stored on tools as text, e.g. {@code speed_2}, and as items named {@code speed_gem_2}. */
public record Gem(GemType type, int tier) {
    public String id() {
        return this.type.id() + "_" + this.tier;
    }

    /** The gem in this stack, or null. */
    public static Gem of(ItemStack stack) {
        return stack.getItem() instanceof GemItem item ? item.gem() : null;
    }

    /** Reads {@link #id()} back; null for an empty slot or a gem that no longer exists. */
    public static Gem byId(String id) {
        int split = id.lastIndexOf('_');
        if (split <= 0 || split != id.length() - 2) {
            return null;
        }
        GemType type = GemType.byId(id.substring(0, split));
        int tier = id.charAt(split + 1) - '0';
        return type == null || tier < 1 || tier > type.maxTier() ? null : new Gem(type, tier);
    }
}
