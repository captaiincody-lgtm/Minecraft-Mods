package com.captaincody.easytoolsexpanded.event;

import java.util.Map;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.item.EteArmorItem;
import com.captaincody.easytoolsexpanded.tool.Plating;
import com.captaincody.easytoolsexpanded.tool.Repairs;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.ArmorHurtEvent;

/**
 * Plated armor from vanilla or other mods: before it takes wear, apply ETE's Broken rule (it stops at its last
 * point of durability and turns Broken instead of being destroyed). ETE's own armor items do this themselves.
 */
@EventBusSubscriber(modid = EasyToolsExpanded.MODID)
public final class ArmorEvents {
    private ArmorEvents() {}

    @SubscribeEvent
    static void onArmorHurt(ArmorHurtEvent event) {
        for (Map.Entry<EquipmentSlot, ArmorHurtEvent.ArmorEntry> entry : event.getArmorMap().entrySet()) {
            EquipmentSlot slot = entry.getKey();
            ItemStack stack = event.getArmorItemStack(slot);
            if (stack.getItem() instanceof EteArmorItem || !Plating.isPlated(stack)) {
                continue;
            }
            float rawDamage = event.getNewDamage(slot);
            if (rawDamage <= 0.0F) {
                continue;
            }
            int damage = Math.max(1, (int) rawDamage);
            event.setNewDamage(slot, Repairs.onDamage(stack, damage, event.getEntity()));
        }
    }
}
