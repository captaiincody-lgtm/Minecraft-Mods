package com.captaincody.easystorageexpanded.storage;

import java.util.Arrays;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** The opened contents of the crystals and tanks in the first slots of a container. */
public final class OpenStores {
    private final SimpleContainer container;
    private final ResourceStore<?>[] stores;
    private final long[] summarized;

    public OpenStores(SimpleContainer container, int slots) {
        this.container = container;
        this.stores = new ResourceStore<?>[slots];
        this.summarized = new long[slots];
    }

    /** The contents of the crystal or tank in a slot, or null. */
    public ResourceStore<?> get(int slot) {
        return this.stores[slot];
    }

    /** Looks at the slots again after they changed. */
    public void open(MinecraftServer server) {
        for (int i = 0; i < this.stores.length; i++) {
            ResourceStore<?> now = StoreItem.open(server, this.container.getItem(i));
            if (now != this.stores[i]) {
                this.stores[i] = now;
                this.summarized[i] = -1;
            }
        }
    }

    public void close() {
        Arrays.fill(this.stores, null);
    }

    /** Writes how full each one is onto its item, for the tooltip. Returns whether any changed. */
    public boolean summarize() {
        boolean changed = false;
        for (int i = 0; i < this.stores.length; i++) {
            ItemStack stack = this.container.getItem(i);
            if (this.stores[i] != null && !stack.isEmpty() && this.stores[i].version() != this.summarized[i]) {
                this.summarized[i] = this.stores[i].version();
                StoreItem.updateSummary(stack, this.stores[i]);
                changed = true;
            }
        }
        return changed;
    }
}
