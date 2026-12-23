package com.captaincody.easytoolsexpanded.item;

import java.util.function.Predicate;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.entity.PebbleEntity;
import com.captaincody.easytoolsexpanded.registry.ModItems;
import com.captaincody.easytoolsexpanded.tool.EteMaterial;
import com.captaincody.easytoolsexpanded.tool.PartType;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Slingshot: pulled and released like a bow, but one pebble bursts into a scatter of them. Up close they can all hit
 * one mob; further out they spread over a group. Better pebbles hit harder (see {@link ToolBuilder#ammoMultiplier}).
 */
public class EteSlingshotItem extends EteBowItem {
    /** What a slingshot can fire (ETE pebbles by default; packs can add more). */
    public static final TagKey<Item> AMMO = TagKey.create(Registries.ITEM, EasyToolsExpanded.id("slingshot_ammo"));

    /** Ticks for a full pull before the material's draw speed. */
    private static final float FULL_PULL_TICKS = 12.0F;
    private static final float MIN_POWER = 0.25F;
    private static final float VELOCITY = 1.8F;
    /**
     * Each pebble's angle from the crosshair, {sideways, up/down}: a wide row, and two above and below it. Closer
     * together in the middle, so a nearby mob takes most of them.
     */
    private static final float[][] SPREAD_DEGREES = {
            {-17.0F, 0.0F}, {-9.0F, 0.0F}, {-4.0F, 0.0F}, {0.0F, 0.0F}, {4.0F, 0.0F}, {9.0F, 0.0F}, {17.0F, 0.0F},
            {-6.0F, -6.0F}, {6.0F, -6.0F}, {-6.0F, 6.0F}, {6.0F, 6.0F}};
    public static final int PEBBLES = SPREAD_DEGREES.length;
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
        return EteMaterial.byId("stone").map(stone -> ToolBuilder.buildPart(PartType.PEBBLE, stone, 1))
                .orElseGet(() -> ModItems.PEBBLE.get().getDefaultInstance());
    }

    @Override
    protected SoundEvent dryFireSound() {
        return SoundEvents.SNOWBALL_THROW;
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
        if (ammo.isEmpty()) {
            return this.dryFire(stack, level, player, remainingTime);
        }
        if (power < MIN_POWER) {
            return false;
        }
        if (level instanceof ServerLevel serverLevel) {
            float damage = ToolBuilder.pebbleDamage(stack) * ToolBuilder.ammoMultiplier(ammo) * power;
            for (float[] angle : SPREAD_DEGREES) {
                PebbleEntity pebble = new PebbleEntity(serverLevel, player, ammo.copyWithCount(1), damage);
                pebble.shootFromRotation(player, player.getXRot() + angle[1], player.getYRot() + angle[0], 0.0F,
                        VELOCITY * power, INACCURACY);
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
