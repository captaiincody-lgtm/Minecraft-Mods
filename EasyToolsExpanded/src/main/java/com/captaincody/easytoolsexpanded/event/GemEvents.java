package com.captaincody.easytoolsexpanded.event;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.entity.PebbleEntity;
import com.captaincody.easytoolsexpanded.tool.GemType;
import com.captaincody.easytoolsexpanded.tool.Gems;
import com.captaincody.easytoolsexpanded.tool.Leveling;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;
import com.captaincody.easytoolsexpanded.tool.ToolType;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.enchanting.GetEnchantmentLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Experience from fighting, and the gems that act over time or on drops. (Experience from tool work comes from
 * {@link Leveling#onBlockMined} and {@link Leveling#onUsedOn}; speed and durability gems are part of the tool's stats.)
 */
@EventBusSubscriber(modid = EasyToolsExpanded.MODID)
public final class GemEvents {
    /** How often self-repair gems work, and how many times that is a minute. */
    private static final int REPAIR_INTERVAL_TICKS = 200;
    private static final int REPAIRS_PER_MINUTE = 1200 / REPAIR_INTERVAL_TICKS;

    private GemEvents() {}

    /** Weapons get 1 experience per point of damage dealt, never more than the target's full health. Tools get none. */
    @SubscribeEvent
    static void onDamageDealt(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof Player player) || player == event.getEntity() || event.getHealthDamage() <= 0.0F) {
            return;
        }
        ItemStack weapon = weaponUsed(source, player);
        if (!weapon.isEmpty()) {
            float damage = Math.min(event.getHealthDamage(), event.getEntity().getMaxHealth());
            Leveling.addXp(weapon, Math.max(1, Math.round(damage)), player);
        }
    }

    /** The held stack that dealt this damage. Arrows only remember a copy of their bow, so look for it in hand. */
    private static ItemStack weaponUsed(DamageSource source, Player player) {
        Entity direct = source.getDirectEntity();
        if (direct instanceof AbstractArrow) {
            return held(player, ToolType.BOW);
        }
        if (direct instanceof PebbleEntity) {
            return held(player, ToolType.SLINGSHOT);
        }
        ItemStack held = player.getMainHandItem();
        ToolType type = ToolType.of(held.getItem());
        return source.is(DamageTypes.PLAYER_ATTACK) && type != null && type.isMelee() ? held : ItemStack.EMPTY;
    }

    private static ItemStack held(Player player, ToolType type) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (ToolType.of(stack.getItem()) == type) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Luck gems count as extra levels of Fortune and Looting. */
    @SubscribeEvent
    static void onEnchantmentLevel(GetEnchantmentLevelEvent event) {
        if (!(event.getStack() instanceof ItemStack stack)) {
            return;
        }
        int luck = Gems.tier(stack, GemType.LUCK) * GemType.LUCK_PER_TIER;
        if (luck > 0 && !ToolBuilder.isBroken(stack)) {
            addLevels(event, Enchantments.FORTUNE, luck);
            addLevels(event, Enchantments.LOOTING, luck);
        }
    }

    private static void addLevels(GetEnchantmentLevelEvent event, ResourceKey<Enchantment> key, int levels) {
        if (event.isTargetting(key)) {
            event.getHolder(key).ifPresent(enchantment ->
                    event.getEnchantments().set(enchantment, event.getEnchantments().getLevel(enchantment) + levels));
        }
    }

    /** Self-repair gems work anywhere in the inventory. A Broken tool still has to be repaired at the bench. */
    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % REPAIR_INTERVAL_TICKS != 0) {
            return;
        }
        // Which of the minute's repairs this is, so that they add up to the exact amount per minute.
        int turn = player.tickCount / REPAIR_INTERVAL_TICKS % REPAIRS_PER_MINUTE;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getDamageValue() <= 0 || ToolBuilder.isBroken(stack)) {
                continue;
            }
            int tier = Gems.tier(stack, GemType.SELF_REPAIR);
            if (tier > 0) {
                int perMinute = GemType.repairPerMinute(tier, stack.getMaxDamage());
                int points = perMinute * (turn + 1) / REPAIRS_PER_MINUTE - perMinute * turn / REPAIRS_PER_MINUTE;
                stack.setDamageValue(Math.max(0, stack.getDamageValue() - points));
            }
        }
    }
}
