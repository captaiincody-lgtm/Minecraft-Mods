package com.captaincody.easytoolsexpanded.tool;

import java.util.ArrayList;
import java.util.List;

import com.captaincody.easytoolsexpanded.registry.ModDataComponents;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** The gems slotted into a tool, weapon or plated armor piece: at most one of each type, whatever its tier. */
public final class Gems {
    private Gems() {}

    /** The gem in a slot (0-4), or null when it's empty. */
    public static Gem get(ItemStack tool, int slot) {
        List<String> gems = tool.getOrDefault(ModDataComponents.GEMS.get(), List.of());
        return slot < gems.size() ? Gem.byId(gems.get(slot)) : null;
    }

    /** Put a gem in a slot (null empties it) and update the tool's stats. */
    public static void set(ItemStack tool, int slot, Gem gem, HolderLookup.Provider registries) {
        List<String> gems = new ArrayList<>(tool.getOrDefault(ModDataComponents.GEMS.get(), List.of()));
        while (gems.size() <= slot) {
            gems.add("");
        }
        gems.set(slot, gem == null ? "" : gem.id());
        while (!gems.isEmpty() && gems.getLast().isEmpty()) {
            gems.removeLast();
        }
        if (gems.isEmpty()) {
            tool.remove(ModDataComponents.GEMS.get());
        } else {
            tool.set(ModDataComponents.GEMS.get(), List.copyOf(gems));
        }
        ToolBuilder.refreshStats(tool, registries);
    }

    /** How many slots hold a gem. */
    public static int count(ItemStack tool) {
        int count = 0;
        for (String id : tool.getOrDefault(ModDataComponents.GEMS.get(), List.<String>of())) {
            if (Gem.byId(id) != null) {
                count++;
            }
        }
        return count;
    }

    /**
     * Whether this gem may go in a slot: it does something for the tool, and no other slot has one of its type (the gem
     * it would replace doesn't count).
     */
    public static boolean fits(ItemStack tool, int slot, Gem gem) {
        ToolType type = ToolType.of(tool.getItem());
        boolean works = type != null ? gem.type().worksOn(type) : Plating.isPlated(tool) && gem.type().worksOnArmor();
        if (!works) {
            return false;
        }
        for (int i = 0; i < Leveling.MAX_SLOTS; i++) {
            Gem other = get(tool, i);
            if (i != slot && other != null && other.type() == gem.type()) {
                return false;
            }
        }
        return true;
    }

    /** The tier of the slotted gem of this type, 0 if there is none. Should a tool somehow hold two, only the best counts. */
    public static int tier(ItemStack tool, GemType type) {
        int tier = 0;
        for (String id : tool.getOrDefault(ModDataComponents.GEMS.get(), List.<String>of())) {
            Gem gem = Gem.byId(id);
            if (gem != null && gem.type() == type) {
                tier = Math.max(tier, gem.tier());
            }
        }
        return tier;
    }

    /** The tiers of this gem on all the armor someone is wearing, added up (0-12). Broken pieces don't count. */
    public static int wornTiers(LivingEntity wearer, GemType type) {
        int tiers = 0;
        for (ArmorPiece piece : ArmorPiece.values()) {
            ItemStack stack = wearer.getItemBySlot(piece.slot());
            if (Plating.isPlated(stack) && !ToolBuilder.isBroken(stack)) {
                tiers += tier(stack, type);
            }
        }
        return tiers;
    }

    /** 1.0 without a speed gem. */
    public static float miningSpeedMultiplier(ItemStack tool) {
        return 1.0F + GemType.miningSpeedBonus(tier(tool, GemType.SPEED));
    }

    /** 1.0 without a speed gem. Multiplies attack speed, and the draw speed of bows and slingshots. */
    public static float attackSpeedMultiplier(ItemStack tool) {
        return 1.0F + tier(tool, GemType.SPEED) * GemType.ATTACK_SPEED_PER_TIER;
    }

    /** 1.0 without a power gem. Multiplies the damage of hits, arrows and pebbles. */
    public static float powerMultiplier(ItemStack tool) {
        return 1.0F + tier(tool, GemType.POWER) * GemType.POWER_PER_TIER;
    }

    /** Extra reach in blocks. */
    public static float extraReach(ItemStack tool) {
        return tier(tool, GemType.REACH) * GemType.REACH_PER_TIER;
    }

    /** 1.0 without durability gems. */
    public static float durabilityMultiplier(ItemStack tool) {
        return 1.0F + GemType.durabilityBonus(tier(tool, GemType.DURABILITY));
    }
}
