package com.captaincody.easystorageexpanded.storage;

import java.util.List;

import com.mojang.serialization.Codec;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;

/**
 * What a crystal or tank holds (items, fluids or gases) and how much of it fits at each tier.
 * All of the mod's capacity numbers are here.
 */
public record StoreType<T extends Resource>(int kind, String name, T empty, Codec<T> codec,
        StreamCodec<RegistryFriendlyByteBuf, T> streamCodec) {
    public static final int ITEM = 0;
    public static final int FLUID = 1;
    public static final int GAS = 2;
    public static final int KINDS = 3;

    /**
     * What upgrades a crystal or tank to the next tier. The first turns tier 1 into tier 2, and so on. The recipe files say
     * the same; this copy is for the extender's upgrade slots and the screens.
     */
    public record Upgrade(TagKey<Item> material, Item example, int count) {}

    public static final List<Upgrade> UPGRADES = List.of(
            new Upgrade(material("storage_blocks/coal"), Items.COAL_BLOCK, 4),
            new Upgrade(material("storage_blocks/copper"), Items.COPPER_BLOCK, 4),
            new Upgrade(material("storage_blocks/iron"), Items.IRON_BLOCK, 4),
            new Upgrade(material("storage_blocks/gold"), Items.GOLD_BLOCK, 4),
            new Upgrade(material("gems/diamond"), Items.DIAMOND, 4),
            new Upgrade(material("storage_blocks/diamond"), Items.DIAMOND_BLOCK, 4),
            new Upgrade(material("gems/emerald"), Items.EMERALD, 4),
            new Upgrade(material("storage_blocks/emerald"), Items.EMERALD_BLOCK, 4),
            new Upgrade(material("ingots/netherite"), Items.NETHERITE_INGOT, 4),
            new Upgrade(material("nether_stars"), Items.NETHER_STAR, 1));
    public static final int MAX_TIER = 11;

    /** Tier 1 crystals: different items, and stacks of each. */
    private static final int ITEM_TYPES = 64;
    private static final long ITEM_STACKS = 4;
    /** Tier 1 tanks: different fluids or gases, and buckets of each. */
    private static final int TANK_TYPES = 8;
    private static final long TANK_BUCKETS = 32;
    /** Every tier has this many times the types, and this many times as much of each, as the one before. */
    private static final int TYPES_GROWTH = 2;
    private static final long AMOUNT_GROWTH = 8;

    /** The colour of each tier's crystal, after the material that made it. */
    private static final int[] COLOURS = {0x8496FF, 0x3E424E, 0xE27A4C, 0xCED2D6, 0xFACE3E, 0x6EE8E2, 0x2496D6, 0x54E27A, 0x14964A, 0x805468, 0xF4F4FF};

    public static int colour(int tier) {
        return 0xFF000000 | COLOURS[Math.clamp(tier, 1, MAX_TIER) - 1];
    }

    private static TagKey<Item> material(String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
    }

    public static final StoreType<ItemResource> ITEMS =
            new StoreType<>(ITEM, "item", ItemResource.EMPTY, ItemResource.CODEC, ItemResource.STREAM_CODEC);
    public static final StoreType<FluidResource> FLUIDS =
            new StoreType<>(FLUID, "fluid", FluidResource.EMPTY, FluidResource.CODEC, FluidResource.STREAM_CODEC);

    /** The type for a kind number, or null for gases when Mekanism isn't installed. */
    @SuppressWarnings("unchecked")
    public static StoreType<Resource> byKind(int kind) {
        return (StoreType<Resource>) (StoreType<?>) switch (kind) {
            case ITEM -> ITEMS;
            case FLUID -> FLUIDS;
            default -> GasSupport.type();
        };
    }

    /** The upgrade from this tier to the next, or null at the top. */
    public static Upgrade nextUpgrade(int tier) {
        return tier >= MAX_TIER ? null : UPGRADES.get(tier - 1);
    }

    public static int maxTypes(int kind, int tier) {
        int types = kind == ITEM ? ITEM_TYPES : TANK_TYPES;
        for (int i = 1; i < tier; i++) {
            types *= TYPES_GROWTH;
        }
        return types;
    }

    /** Stacks of each item, or buckets of each fluid or gas. */
    public static long unitsPerType(int kind, int tier) {
        long units = kind == ITEM ? ITEM_STACKS : TANK_BUCKETS;
        for (int i = 1; i < tier; i++) {
            units *= AMOUNT_GROWTH;
        }
        return units;
    }

    /** The most of one resource that fits: single items, or millibuckets. */
    public long capacity(T resource, int tier) {
        long unit = this.kind != ITEM ? 1000 : resource instanceof ItemResource item && !item.isEmpty() ? item.getMaxStackSize() : 64;
        return unit * unitsPerType(this.kind, tier);
    }
}
