package com.captaincody.easytoolsexpanded.item;

import java.util.function.Consumer;

import com.captaincody.easytoolsexpanded.tool.Repairs;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;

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
 */
public class EteBowItem extends BowItem {
    public EteBowItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (ToolBuilder.isBroken(player.getItemInHand(hand))) {
            return InteractionResult.FAIL;
        }
        return super.use(level, player, hand);
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTime) {
        // A faster draw counts as having held the string for longer.
        return super.releaseUsing(stack, level, entity, this.getUseDuration(stack, entity) - this.drawnTicks(stack, entity, remainingTime));
    }

    /** Ticks of draw so far, sped up by the handle's material. */
    protected int drawnTicks(ItemStack stack, LivingEntity entity, int remainingTime) {
        int held = this.getUseDuration(stack, entity) - remainingTime;
        return Math.round(held * ToolBuilder.materialOf(stack).map(ToolBuilder::drawSpeed).orElse(1.0F));
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<Item> onBroken) {
        return Repairs.onDamage(stack, amount, entity);
    }
}
