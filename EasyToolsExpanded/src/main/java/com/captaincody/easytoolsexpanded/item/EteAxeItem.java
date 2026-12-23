package com.captaincody.easytoolsexpanded.item;

import java.util.function.Consumer;

import com.captaincody.easytoolsexpanded.tool.Repairs;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;

/** Axe that keeps vanilla log stripping, with ETE's Broken rule. */
public class EteAxeItem extends AxeItem implements LeveledItem {
    public EteAxeItem(ToolMaterial material, float attackDamage, float attackSpeed, Properties properties) {
        super(material, attackDamage, attackSpeed, properties);
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<Item> onBroken) {
        return Repairs.onDamage(stack, amount, entity);
    }
}
