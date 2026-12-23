package com.captaincody.easytoolsexpanded.item;

import java.util.function.Consumer;

import com.captaincody.easytoolsexpanded.tool.Leveling;
import com.captaincody.easytoolsexpanded.tool.Repairs;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;
import com.captaincody.easytoolsexpanded.tool.ToolType;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/** Pickaxe, sword and the other melee weapons: a plain item whose durability loss goes through ETE's Broken rule. */
public class EteToolItem extends Item implements LeveledItem {
    public EteToolItem(Properties properties) {
        super(properties);
    }

    /** Swords, longswords and claymores sweep, as vanilla swords do. (NeoForge otherwise checks the swords tag.) */
    @Override
    public boolean canPerformAction(ItemInstance instance, ItemAbility ability) {
        if (ability == ItemAbilities.SWORD_SWEEP) {
            ToolType type = ToolType.of(this);
            return type != null && type.sweeps() && !(instance instanceof ItemStack stack && ToolBuilder.isBroken(stack));
        }
        return super.canPerformAction(instance, ability);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        Leveling.onBlockMined(stack, level, state, pos, miner);
        return super.mineBlock(stack, level, state, pos, miner);
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<Item> onBroken) {
        return Repairs.onDamage(stack, amount, entity);
    }
}
