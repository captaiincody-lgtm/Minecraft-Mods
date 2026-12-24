package com.captaincody.easytoolsexpanded.event;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.move.WeaponMoves;
import com.captaincody.easytoolsexpanded.registry.ModItems;
import com.captaincody.easytoolsexpanded.tool.EteMaterial;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;
import com.captaincody.easytoolsexpanded.tool.ToolType;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;

/** Weapon traits that act when a hit lands: rapier armor piercing, dagger backstabs, and bow and arrow damage. */
@EventBusSubscriber(modid = EasyToolsExpanded.MODID)
public final class WeaponEvents {
    /** Vanilla ignores a second hit while more than this many of a target's ticks of invulnerability are left. */
    private static final int PROTECTED_TICKS = 10;

    /** Whoever a dagger is hitting right now: the hit's knockback follows within the same call. */
    private static LivingEntity daggerTarget;

    private WeaponEvents() {}

    @SubscribeEvent
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        daggerTarget = null;
        DamageSource source = event.getSource();
        // ETE arrows, from any bow, crossbow or dispenser. (Not set on the arrow itself: vanilla rounds that up to a whole
        // number, which would make neighbouring tiers equal.)
        if (source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getPickupItemStackOrigin().is(ModItems.ARROW.get())) {
            event.setAmount(event.getAmount() * ToolBuilder.ammoMultiplier(arrow.getPickupItemStackOrigin()));
        }
        ItemStack weapon = source.getWeaponItem();
        if (weapon == null || weapon.isEmpty()) {
            return;
        }
        ToolType type = ToolType.of(weapon.getItem());
        EteMaterial material = type == null ? null : ToolBuilder.materialOf(weapon).orElse(null);
        if (material == null) {
            return;
        }
        if (type == ToolType.BOW) {
            if (source.getDirectEntity() instanceof AbstractArrow) {
                event.setAmount(event.getAmount() * ToolBuilder.arrowDamageMultiplier(weapon));
            }
            return;
        }
        // Melee traits: only for the swing itself (not thorns and the like), and not while Broken.
        if (!(source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK)) || ToolBuilder.isBroken(weapon)) {
            return;
        }
        if (type == ToolType.RAPIER) {
            event.addReductionModifier(DamageContainer.Reduction.ARMOR,
                    (container, reduction) -> reduction * (1.0F - ToolType.RAPIER_ARMOR_PIERCE));
        } else if (type == ToolType.DAGGER) {
            daggerTarget = event.getEntity();
            event.setInvulnerabilityTicks(PROTECTED_TICKS + WeaponMoves.DAGGER_HIT_GAP);
            if (isBehind(source.getEntity(), event.getEntity())) {
                event.setAmount(event.getAmount() * (1.0F + ToolType.DAGGER_BACKSTAB));
            }
        } else if (type == ToolType.LONGSWORD && source.getEntity() instanceof Player player && WeaponMoves.state(player).isOpeningCombo()) {
            event.setInvulnerabilityTicks(PROTECTED_TICKS + WeaponMoves.COMBO_HIT_GAP);
        }
    }

    /** Only a dagger hit's own knockback is softened; sprinting and enchantments still push in full. */
    @SubscribeEvent
    static void onKnockBack(LivingKnockBackEvent event) {
        if (event.getEntity() == daggerTarget) {
            daggerTarget = null;
            event.setStrength(event.getStrength() * WeaponMoves.DAGGER_KNOCKBACK);
        }
    }

    /** Whether the attacker stands in the 120 degrees behind the target's back. */
    private static boolean isBehind(Entity attacker, LivingEntity target) {
        if (attacker == null) {
            return false;
        }
        Vec3 facing = Vec3.directionFromRotation(0.0F, target.getYHeadRot());
        Vec3 toAttacker = new Vec3(attacker.getX() - target.getX(), 0.0, attacker.getZ() - target.getZ());
        return toAttacker.lengthSqr() > 1.0E-4 && facing.dot(toAttacker.normalize()) < -0.5;
    }
}
