package com.captaincody.easytoolsexpanded.item;

import java.util.function.Consumer;

import com.captaincody.easytoolsexpanded.tool.Repairs;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.ToolMaterial;

/** Shovel that keeps vanilla path making, with ETE's Broken rule. */
public class EteShovelItem extends ShovelItem implements LeveledItem {
    public EteShovelItem(ToolMaterial material, float attackDamage, float attackSpeed, Properties properties) {
        super(material, attackDamage, attackSpeed, properties);
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<Item> onBroken) {
        return Repairs.onDamage(stack, amount, entity);
    }
}
