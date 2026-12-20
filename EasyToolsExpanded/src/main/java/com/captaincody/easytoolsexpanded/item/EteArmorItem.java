package com.captaincody.easytoolsexpanded.item;

import java.util.function.Consumer;

import com.captaincody.easytoolsexpanded.tool.Repairs;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** An armor piece whose durability loss goes through ETE's Broken rule. Stats live on each stack. */
public class EteArmorItem extends Item {
    public EteArmorItem(Properties properties) {
        super(properties);
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<Item> onBroken) {
        return Repairs.onDamage(stack, amount, entity);
    }
}
