package com.captaincody.easytoolsexpanded.event;

import java.util.Map;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.item.EteArmorItem;
import com.captaincody.easytoolsexpanded.tool.GemType;
import com.captaincody.easytoolsexpanded.tool.Gems;
import com.captaincody.easytoolsexpanded.tool.Leveling;
import com.captaincody.easytoolsexpanded.tool.Plating;
import com.captaincody.easytoolsexpanded.tool.Repairs;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.ArmorHurtEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Plated armor: its Broken rule, the experience it earns, and the gems that act when its wearer is hurt. (Vitality,
 * Swiftness, Feather and Durability gems are part of the piece's stats, see {@link Plating}.)
 */
@EventBusSubscriber(modid = EasyToolsExpanded.MODID)
public final class ArmorEvents {
    private ArmorEvents() {}

    /**
     * Plated armor from vanilla or other mods: before it takes wear, apply ETE's Broken rule (it stops at its last
     * point of durability and turns Broken instead of being destroyed). ETE's own armor items do this themselves.
     */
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

    /** Guard and Fire Ward gems. They skip what the Resistance effect skips (the void, /kill, starving). */
    @SubscribeEvent
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_RESISTANCE) || source.is(DamageTypeTags.BYPASSES_EFFECTS)) {
            return;
        }
        LivingEntity wearer = event.getEntity();
        float taken = 1.0F - Gems.wornTiers(wearer, GemType.GUARD) * GemType.GUARD_PER_TIER;
        if (source.is(DamageTypeTags.IS_FIRE)) {
            taken *= 1.0F - Gems.wornTiers(wearer, GemType.FIRE_WARD) * GemType.FIRE_WARD_PER_TIER;
        }
        if (taken < 0.001F) {
            event.setCanceled(true);
        } else if (taken < 1.0F) {
            event.setAmount(event.getAmount() * taken);
        }
    }

    /**
     * Thorns gems, and experience for worn armor. Only hits from someone else count: falls, fire, cactus and other
     * hazards give none, so armor can't be leveled by standing in one.
     */
    @SubscribeEvent
    static void onHurt(LivingDamageEvent.Post event) {
        LivingEntity wearer = event.getEntity();
        DamageSource source = event.getSource();
        Entity attacker = source.getEntity();
        // The whole hit, before armor and gems, less what a shield blocked. Better armor must not level slower.
        float hit = event.getOriginalDamage() - event.getBlockedDamage();
        if (attacker == null || attacker == wearer || hit <= 0.0F || !(wearer.level() instanceof ServerLevel level)) {
            return;
        }
        if (attacker instanceof LivingEntity target && !source.is(DamageTypes.THORNS)) {
            float returned = hit * Gems.wornTiers(wearer, GemType.THORNS) * GemType.THORNS_PER_TIER;
            if (returned > 0.0F) {
                target.hurtServer(level, wearer.damageSources().thorns(wearer), returned);
            }
        }
        if (wearer instanceof Player player) {
            float counted = Math.min(hit, player.getMaxHealth());
            Leveling.addArmorXp(player, Math.max(1, Math.round(counted * Leveling.ARMOR_XP_PER_DAMAGE)));
        }
    }
}
