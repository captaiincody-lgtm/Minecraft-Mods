package com.captaincody.easytoolsexpanded.item;

import com.captaincody.easytoolsexpanded.registry.ModItems;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * Combi-Tool (pickaxe + axe + shovel + hoe in one). Right-click delegates to vanilla axe/shovel/hoe actions
 * (strip logs, make paths, till farmland — sneak-right-click prefers tilling over pathing on grass/dirt).
 */
public class EteCombiItem extends EteToolItem {
    public EteCombiItem(Properties properties) {
        super(properties);
    }

    /** The vanilla right-click actions ask the held item whether it can do them. */
    @Override
    public boolean canPerformAction(ItemInstance instance, ItemAbility ability) {
        if (ItemAbilities.DEFAULT_AXE_ACTIONS.contains(ability) || ItemAbilities.DEFAULT_SHOVEL_ACTIONS.contains(ability)
                || ItemAbilities.DEFAULT_HOE_ACTIONS.contains(ability)) {
            return !(instance instanceof ItemStack stack && ToolBuilder.isBroken(stack));
        }
        return super.canPerformAction(instance, ability);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (ToolBuilder.isBroken(context.getItemInHand())) {
            return InteractionResult.PASS;
        }
        // 1. Try axe actions (strip logs, scrape copper, remove wax).
        InteractionResult axeResult = ModItems.AXE.get().useOn(context);
        if (axeResult.consumesAction()) {
            return axeResult;
        }
        // 2. When sneaking, prefer hoe tilling over shovel pathing on grass/dirt.
        boolean sneaking = context.getPlayer() != null && context.getPlayer().isShiftKeyDown();
        if (sneaking) {
            InteractionResult hoeResult = ModItems.HOE.get().useOn(context);
            if (hoeResult.consumesAction()) {
                return hoeResult;
            }
            return ModItems.SHOVEL.get().useOn(context);
        }
        // 3. Otherwise try shovel pathing / campfire extinguishing, then hoe tilling.
        InteractionResult shovelResult = ModItems.SHOVEL.get().useOn(context);
        if (shovelResult.consumesAction()) {
            return shovelResult;
        }
        return ModItems.HOE.get().useOn(context);
    }
}
