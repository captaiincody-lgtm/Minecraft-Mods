package com.captaincody.easytoolsexpanded.tool;

import java.util.ArrayList;
import java.util.List;

import com.captaincody.easytoolsexpanded.registry.ModDataComponents;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;

/** The gems slotted into a tool or weapon. */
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

    /** The tiers of every slotted gem of this kind, added up. */
    public static int tiers(ItemStack tool, GemType type) {
        int tiers = 0;
        for (String id : tool.getOrDefault(ModDataComponents.GEMS.get(), List.<String>of())) {
            Gem gem = Gem.byId(id);
            if (gem != null && gem.type() == type) {
                tiers += gem.tier();
            }
        }
        return tiers;
    }

    /** 1.0 without speed gems. Multiplies mining, attack and draw speed. */
    public static float speedMultiplier(ItemStack tool) {
        return 1.0F + tiers(tool, GemType.SPEED) * GemType.SPEED_PER_TIER;
    }

    /** 1.0 without durability gems. */
    public static float durabilityMultiplier(ItemStack tool) {
        return 1.0F + tiers(tool, GemType.DURABILITY) * GemType.DURABILITY_PER_TIER;
    }
}
