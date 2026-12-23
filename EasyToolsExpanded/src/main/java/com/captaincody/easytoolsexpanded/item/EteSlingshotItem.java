package com.captaincody.easytoolsexpanded.item;

import java.util.function.Predicate;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.entity.PebbleEntity;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Slingshot: pulled and released like a bow, but one piece of ammo bursts into a fan of pebbles. Up close they can
 * all hit one mob; further out they spread over a group.
 */
public class EteSlingshotItem extends EteBowItem {
    /** What a slingshot can fire (cobblestone and flint by default; packs can add more). */
    public static final TagKey<Item> AMMO = TagKey.create(Registries.ITEM, EasyToolsExpanded.id("slingshot_ammo"));

    /** Ticks for a full pull before the material's draw speed. */
    private static final float FULL_PULL_TICKS = 12.0F;
    private static final float MIN_POWER = 0.25F;
    private static final float VELOCITY = 1.8F;
    /** Sideways angle of each pebble. Closer together in the middle, so a nearby mob takes most of them. */
    private static final float[] FAN_DEGREES = {-17.0F, -9.0F, -4.0F, 0.0F, 4.0F, 9.0F, 17.0F};
    public static final int PEBBLES = FAN_DEGREES.length;
    /** A little randomness on top, so it looks like a scatter and not a comb. */
    private static final float INACCURACY = 2.0F;

    public EteSlingshotItem(Properties properties) {
        super(properties);
    }

    @Override
    public Predicate<ItemStack> getAllSupportedProjectiles() {
        return stack -> stack.is(AMMO);
    }

    @Override
    public ItemStack getDefaultCreativeAmmo(Player player, ItemStack weapon) {
        return Items.COBBLESTONE.getDefaultInstance();
    }

    @Override
    public int getDefaultProjectileRange() {
        return 10;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTime) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        ItemStack ammo = player.getProjectile(stack);
        float power = Math.min(1.0F, this.drawnTicks(stack, entity, remainingTime) / FULL_PULL_TICKS);
        if (ammo.isEmpty() || power < MIN_POWER) {
            return false;
        }
        if (level instanceof ServerLevel serverLevel) {
            float damage = ToolBuilder.materialOf(stack).map(ToolBuilder::pebbleDamage).orElse(1.0F) * power;
            for (float angle : FAN_DEGREES) {
                PebbleEntity pebble = new PebbleEntity(serverLevel, player, ammo.copyWithCount(1), damage);
                pebble.shootFromRotation(player, player.getXRot(), player.getYRot() + angle, 0.0F, VELOCITY * power, INACCURACY);
                serverLevel.addFreshEntity(pebble);
            }
            ammo.consume(1, player);
            stack.hurtAndBreak(1, player, player.getUsedItemHand().asEquipmentSlot());
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS,
                0.8F, 0.7F + 0.4F * power);
        player.awardStat(Stats.ITEM_USED.get(this));
        return true;
    }
}
