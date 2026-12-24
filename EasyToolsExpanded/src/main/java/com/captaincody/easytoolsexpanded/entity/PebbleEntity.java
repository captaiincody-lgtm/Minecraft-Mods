package com.captaincody.easytoolsexpanded.entity;

import com.captaincody.easytoolsexpanded.registry.ModEntities;
import com.captaincody.easytoolsexpanded.registry.ModItems;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** One pebble of a slingshot's scatter shot. It looks like the ammo it was made from and vanishes where it lands. */
public class PebbleEntity extends ThrowableItemProjectile {
    /** Set by the slingshot that fired it. Not saved: a pebble only flies for a moment. */
    private float damage = 1.0F;

    public PebbleEntity(EntityType<? extends PebbleEntity> type, Level level) {
        super(type, level);
    }

    public PebbleEntity(Level level, LivingEntity owner, ItemStack ammo, float damage) {
        super(ModEntities.PEBBLE.get(), owner, level, ammo);
        this.damage = damage;
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.PEBBLE.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (this.level() instanceof ServerLevel level) {
            Entity target = hit.getEntity();
            // Every pebble of a burst counts. Without this, a mob would only take the first one that hits it.
            target.invulnerableTime = 0;
            target.hurtServer(level, this.damageSources().thrown(this, this.getOwner()), this.damage);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!this.level().isClientSide()) {
            this.discard();
        }
    }
}
