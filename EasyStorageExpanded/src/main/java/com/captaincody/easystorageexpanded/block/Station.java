package com.captaincody.easystorageexpanded.block;

import com.captaincody.easystorageexpanded.storage.GasSupport;
import com.captaincody.easystorageexpanded.storage.StoreItem;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;

/** What an upgrade slot can hold. Workstations are the ordinary blocks, so they need no recipes of their own. */
public enum Station {
    CRAFTING,
    FURNACE,
    BLAST_FURNACE,
    SMOKER,
    FLUID,
    GAS;

    public boolean cooks() {
        return this == FURNACE || this == BLAST_FURNACE || this == SMOKER;
    }

    /** Which station an item adds, or null if it isn't an upgrade. */
    public static Station of(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.is(Items.BLAST_FURNACE)) {
            return BLAST_FURNACE;
        }
        if (stack.is(Items.SMOKER)) {
            return SMOKER;
        }
        if (stack.is(Tags.Items.PLAYER_WORKSTATIONS_CRAFTING_TABLES)) {
            return CRAFTING;
        }
        if (stack.is(Tags.Items.PLAYER_WORKSTATIONS_FURNACES)) {
            return FURNACE;
        }
        if (StoreItem.isKind(stack, StoreType.FLUID)) {
            return FLUID;
        }
        return StoreItem.isKind(stack, StoreType.GAS) && GasSupport.isLoaded() ? GAS : null;
    }

    public Component title() {
        return Component.translatable("gui.easystorageexpanded.station." + this.name().toLowerCase(java.util.Locale.ROOT));
    }
}
