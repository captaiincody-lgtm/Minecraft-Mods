package com.captaincody.easystorageexpanded.storage;

import com.mojang.serialization.Codec;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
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
    public static final int MAX_TIER = 5;

    /** Crystals: how many different items, and how many stacks of each, per tier. */
    private static final int[] ITEM_TYPES = {64, 128, 256, 512, 1024};
    private static final int[] ITEM_STACKS = {4, 32, 256, 2048, 16384};
    /** Tanks: how many different fluids or gases, and how many buckets of each, per tier. */
    private static final int[] TANK_TYPES = {8, 12, 16, 24, 32};
    private static final int[] TANK_BUCKETS = {32, 256, 2048, 16384, 131072};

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

    public static int maxTypes(int kind, int tier) {
        return (kind == ITEM ? ITEM_TYPES : TANK_TYPES)[tier - 1];
    }

    /** Stacks of each item, or buckets of each fluid or gas. */
    public static int unitsPerType(int kind, int tier) {
        return (kind == ITEM ? ITEM_STACKS : TANK_BUCKETS)[tier - 1];
    }

    /** The most of one resource that fits: single items, or millibuckets. */
    public long capacity(T resource, int tier) {
        long unit = this.kind != ITEM ? 1000 : resource instanceof ItemResource item && !item.isEmpty() ? item.getMaxStackSize() : 64;
        return unit * unitsPerType(this.kind, tier);
    }
}
