package com.captaincody.easyenergyexpanded.crystal;

import java.util.function.Consumer;

import com.captaincody.easyenergyexpanded.registry.ModDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** An energy crystal. A tier 3 crystal needs 3x3 holders, and so on. Crafting it up a tier keeps its charge. */
public class EnergyCrystalItem extends Item {
    public static final int MAX_TIER = 7;
    /** 4 million FE for the first, and 16 times as much for each one after. */
    private static final long FIRST_CAPACITY = 4_000_000L;

    private final int tier;

    public EnergyCrystalItem(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
    }

    /** The tier of a crystal, and also how many holders wide it is. 0 for anything else. */
    public static int tier(ItemStack stack) {
        return stack.getItem() instanceof EnergyCrystalItem item ? item.tier : 0;
    }

    public static long capacity(int tier) {
        return tier <= 0 ? 0 : FIRST_CAPACITY << 4 * (tier - 1);
    }

    public static long charge(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(ModDataComponents.CHARGE.get(), 0L), 0, capacity(tier(stack)));
    }

    public static ItemStack withCharge(ItemStack stack, long charge) {
        if (charge > 0) {
            stack.set(ModDataComponents.CHARGE.get(), charge);
        } else {
            stack.remove(ModDataComponents.CHARGE.get());
        }
        return stack;
    }

    public static ItemStack charged(ItemStack stack) {
        return withCharge(stack, capacity(tier(stack)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("tooltip.easyenergyexpanded.crystal.charge", Fe.amount(charge(stack)), Fe.amount(capacity(this.tier)))
                .withStyle(ChatFormatting.AQUA));
        lines.accept(Component.translatable("tooltip.easyenergyexpanded.crystal.holders", this.tier, this.tier).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return charge(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.max(1, (int) Math.round((double) MAX_BAR_WIDTH * charge(stack) / capacity(this.tier)));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x52E0FF;
    }
}
