package com.captaincody.easyenergyexpanded.reactor;

import java.util.List;

import com.captaincody.easyenergyexpanded.EasyEnergyExpanded;

import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;

/** Every number of the Star Reactor: what each step costs and gives. */
public final class StarTier {
    public static final int MAX_TIER = 7;
    public static final int MAX_HEAT = 5;

    /** What a step costs. The example is what the screen shows. */
    public record Cost(TagKey<Item> material, int count, Item example) {}

    /** FE per tick of the single block at each heat. */
    private static final long[] HEAT_POWER = {100, 300, 800, 2_000, 5_000};
    /** FE per tick of a finished casing. Tier 1 is the single block. */
    private static final long[] POWER = {0, 25_000, 125_000, 750_000, 5_000_000, 30_000_000, 200_000_000};
    /** How wide each casing is. Always odd, so that the reactor sits under the middle. */
    private static final int[] SIZE = {1, 3, 5, 7, 11, 15, 21};

    private static final List<Cost> HEAT_COST = List.of(
            new Cost(Tags.Items.STORAGE_BLOCKS_COPPER, 4, Items.COPPER_BLOCK),
            new Cost(Tags.Items.INGOTS_GOLD, 4, Items.GOLD_INGOT),
            new Cost(Tags.Items.GEMS_DIAMOND, 4, Items.DIAMOND),
            new Cost(Tags.Items.GEMS_EMERALD, 4, Items.EMERALD));
    private static final List<Cost> TIER_COST = List.of(
            new Cost(Tags.Items.STORAGE_BLOCKS_DIAMOND, 4, Items.DIAMOND_BLOCK),
            new Cost(Tags.Items.STORAGE_BLOCKS_EMERALD, 4, Items.EMERALD_BLOCK),
            new Cost(Tags.Items.INGOTS_NETHERITE, 4, Items.NETHERITE_INGOT),
            new Cost(Tags.Items.NETHER_STARS, 1, Items.NETHER_STAR),
            new Cost(Tags.Items.NETHER_STARS, 4, Items.NETHER_STAR),
            new Cost(Tags.Items.NETHER_STARS, 16, Items.NETHER_STAR));

    /** Millibuckets of water the tank holds, and how many ticks one lasts: 10 minutes a bucket. */
    public static final int WATER_CAPACITY = 16_000;
    public static final int TICKS_PER_MILLIBUCKET = 12;
    /** The reactor holds this many ticks of its own power before it pauses. */
    public static final int BUFFER_TICKS = 600;

    /** An optional extra: power times {@code percent / 100} for some ticks. */
    public record Boost(TagKey<Item> item, int percent, int ticks) {}

    private static final List<Boost> BOOSTS = List.of(
            new Boost(boostTag("small"), 150, 20 * 60 * 2),
            new Boost(boostTag("medium"), 200, 20 * 60 * 5),
            new Boost(boostTag("large"), 300, 20 * 60 * 60));

    private static TagKey<Item> boostTag(String size) {
        return ItemTags.create(EasyEnergyExpanded.id("star_boosters/" + size));
    }

    /** Every booster, weakest first. */
    public static List<Boost> boosts() {
        return BOOSTS;
    }

    public static Boost boost(ItemStack stack) {
        for (int i = BOOSTS.size() - 1; i >= 0; i--) {
            if (stack.is(BOOSTS.get(i).item())) {
                return BOOSTS.get(i);
            }
        }
        return null;
    }

    public static int size(int tier) {
        return SIZE[tier - 1];
    }

    public static long power(int heat, int tier) {
        return tier <= 1 ? HEAT_POWER[heat - 1] : POWER[tier - 1];
    }

    /** What the next step costs, or null at the very top. A single block heats up first, and then outgrows its block. */
    public static Cost next(int heat, int tier) {
        if (tier <= 1 && heat < MAX_HEAT) {
            return HEAT_COST.get(heat - 1);
        }
        return tier < MAX_TIER ? TIER_COST.get(tier - 1) : null;
    }

    private StarTier() {}
}
