package com.captaincody.easytoolsexpanded.item;

import com.captaincody.easytoolsexpanded.registry.ModDataComponents;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.extensions.IItemExtension;

/** ETE tools and weapons. Gaining experience must not interrupt the block being mined. */
public interface LeveledItem extends IItemExtension {
    @Override
    default boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
        Integer oldXp = oldStack.get(ModDataComponents.XP.get());
        Integer newXp = newStack.get(ModDataComponents.XP.get());
        if (!java.util.Objects.equals(oldXp, newXp)) {
            oldStack = oldStack.copy();
            newStack = newStack.copy();
            oldStack.remove(ModDataComponents.XP.get());
            newStack.remove(ModDataComponents.XP.get());
        }
        return IItemExtension.super.shouldCauseBlockBreakReset(oldStack, newStack);
    }
}
