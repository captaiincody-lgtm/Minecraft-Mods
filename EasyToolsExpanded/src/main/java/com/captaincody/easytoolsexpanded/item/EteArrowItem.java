package com.captaincody.easytoolsexpanded.item;

import com.captaincody.easytoolsexpanded.tool.ToolBuilder;

import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** An arrow whose head material adds damage. It flies like a vanilla arrow and works in any bow or crossbow. */
public class EteArrowItem extends ArrowItem {
    /** What a vanilla arrow starts with. */
    private static final double BASE_DAMAGE = 2.0;

    public EteArrowItem(Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack ammo, LivingEntity shooter, ItemStack weapon) {
        AbstractArrow arrow = super.createArrow(level, ammo, shooter, weapon);
        arrow.setBaseDamage(BASE_DAMAGE * ToolBuilder.ammoMultiplier(ammo));
        return arrow;
    }

    @Override
    public Projectile asProjectile(Level level, Position position, ItemStack ammo, Direction direction) {
        Projectile projectile = super.asProjectile(level, position, ammo, direction);
        if (projectile instanceof AbstractArrow arrow) {
            arrow.setBaseDamage(BASE_DAMAGE * ToolBuilder.ammoMultiplier(ammo));
        }
        return projectile;
    }
}
