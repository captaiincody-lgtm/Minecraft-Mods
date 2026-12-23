package com.captaincody.easytoolsexpanded.item;

import java.util.function.Consumer;

import com.captaincody.easytoolsexpanded.tool.Repairs;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A vanilla bow (any arrow, vanilla enchantments) whose handle material makes it draw faster. The extra arrow
 * damage is added in {@link com.captaincody.easytoolsexpanded.event.WeaponEvents}. A Broken bow can't be drawn.
 * Without ammo it can still be drawn and let go: that only makes a sound, with no wear and no experience.
 */
public class EteBowItem extends BowItem implements LeveledItem {
    /** The shortest pull that makes a sound, so a stray click stays quiet. */
    private static final int DRY_FIRE_TICKS = 3;

    public EteBowItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (ToolBuilder.isBroken(player.getItemInHand(hand))) {
            return InteractionResult.FAIL;
        }
        InteractionResult result = super.use(level, player, hand);
        if (result == InteractionResult.FAIL && player.getProjectile(player.getItemInHand(hand)).isEmpty()) {
            player.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }
        return result;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTime) {
        if (entity instanceof Player player && player.getProjectile(stack).isEmpty()) {
            return this.dryFire(stack, level, player, remainingTime);
        }
        // A faster draw counts as having held the string for longer.
        return super.releaseUsing(stack, level, entity, this.getUseDuration(stack, entity) - this.drawnTicks(stack, entity, remainingTime));
    }

    /** Let go of an empty string. */
    protected boolean dryFire(ItemStack stack, Level level, Player player, int remainingTime) {
        if (this.drawnTicks(stack, player, remainingTime) < DRY_FIRE_TICKS) {
            return false;
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), this.dryFireSound(), SoundSource.PLAYERS, 0.5F, 1.5F);
        return true;
    }

    protected SoundEvent dryFireSound() {
        return SoundEvents.ARROW_SHOOT;
    }

    /** Ticks of draw so far, sped up by the handle's material. */
    protected int drawnTicks(ItemStack stack, LivingEntity entity, int remainingTime) {
        int held = this.getUseDuration(stack, entity) - remainingTime;
        return Math.round(held * ToolBuilder.drawSpeed(stack));
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<Item> onBroken) {
        return Repairs.onDamage(stack, amount, entity);
    }
}
