package com.captaincody.easyenergyexpanded.reactor;

import java.util.function.Consumer;

import com.captaincody.easyenergyexpanded.registry.ModDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** A picked up reactor shows how far its star has grown. */
public class StarReactorItem extends BlockItem {
    public StarReactorItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        ModDataComponents.Star star = stack.get(ModDataComponents.STAR.get());
        if (star != null) {
            lines.accept(star(star.heat(), star.tier()).withStyle(ChatFormatting.GOLD));
        }
        lines.accept(Component.translatable("tooltip.easyenergyexpanded.star_reactor").withStyle(ChatFormatting.GRAY));
    }

    /** "Tier 3: Yellow Sun", or the heat of a single block. */
    public static MutableComponent star(int heat, int tier) {
        Component name = Component.translatable("star.easyenergyexpanded." + tier);
        return tier == 1 ? Component.translatable("star.easyenergyexpanded.heat", name, heat, StarTier.MAX_HEAT)
                : Component.translatable("star.easyenergyexpanded.tier", tier, name);
    }
}
