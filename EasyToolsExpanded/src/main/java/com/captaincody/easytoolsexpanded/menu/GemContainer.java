package com.captaincody.easytoolsexpanded.menu;

import com.captaincody.easytoolsexpanded.registry.ModItems;
import com.captaincody.easytoolsexpanded.tool.Gem;
import com.captaincody.easytoolsexpanded.tool.Gems;
import com.captaincody.easytoolsexpanded.tool.Leveling;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The gem slots of whatever tool is on the bench. It holds nothing itself: it reads and writes the gems stored on the
 * tool, so a gem is always in exactly one place.
 */
class GemContainer implements Container {
    private final Container toolSlot;
    private final Player player;

    GemContainer(Container toolSlot, Player player) {
        this.toolSlot = toolSlot;
        this.player = player;
    }

    private ItemStack tool() {
        return this.toolSlot.getItem(0);
    }

    @Override
    public int getContainerSize() {
        return Leveling.MAX_SLOTS;
    }

    @Override
    public boolean isEmpty() {
        return Gems.count(this.tool()) == 0;
    }

    @Override
    public ItemStack getItem(int slot) {
        Gem gem = Gems.get(this.tool(), slot);
        return gem == null ? ItemStack.EMPTY : new ItemStack(ModItems.gem(gem));
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        Gem gem = Gem.of(stack);
        if (!this.tool().isEmpty() && !java.util.Objects.equals(gem, Gems.get(this.tool(), slot))) {
            Gems.set(this.tool(), slot, gem, this.player.level().registryAccess());
            this.setChanged();
        }
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        return count > 0 ? this.removeItemNoUpdate(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack gem = this.getItem(slot);
        this.setItem(slot, ItemStack.EMPTY);
        return gem;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public void setChanged() {
        this.toolSlot.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        for (int slot = 0; slot < this.getContainerSize(); slot++) {
            this.setItem(slot, ItemStack.EMPTY);
        }
    }
}
