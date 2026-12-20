package com.captaincody.easytoolsexpanded.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.registry.ModDataComponents;
import com.captaincody.easytoolsexpanded.tool.ArmorPiece;
import com.captaincody.easytoolsexpanded.tool.EteMaterial;
import com.captaincody.easytoolsexpanded.tool.PartType;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;
import com.captaincody.easytoolsexpanded.tool.ToolType;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Tooltips for parts and tools: tier, rod bonus, final stats and what repairs it.
 * Attack damage and speed come from vanilla's own attribute lines.
 */
@EventBusSubscriber(modid = EasyToolsExpanded.MODID, value = Dist.CLIENT)
public final class EteTooltips {
    private EteTooltips() {}

    @SubscribeEvent
    static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> lines = new ArrayList<>();

        // A Workbench item that carries a material bank.
        Map<String, Integer> bank = stack.get(ModDataComponents.BANK.get());
        if (bank != null && !bank.isEmpty()) {
            for (EteMaterial m : EteMaterial.ALL) {
                int grams = bank.getOrDefault(m.id(), 0);
                if (grams > 0) {
                    lines.add(Component.translatable("tooltip.easytoolsexpanded.bank", m.displayName(), grams)
                            .withStyle(ChatFormatting.GRAY));
                }
            }
            event.getToolTip().addAll(Math.min(1, event.getToolTip().size()), lines);
            return;
        }

        ToolType tool = ToolType.of(stack.getItem());
        PartType part = PartType.of(stack);
        EteMaterial material = ToolBuilder.materialOf(stack).orElse(null);
        if (material == null) {
            return;
        }

        if (tool != null) {
            EteMaterial rod = ToolBuilder.rodMaterialOf(stack).orElse(EteMaterial.WOOD);
            if (ToolBuilder.isBroken(stack)) {
                lines.add(Component.translatable("tooltip.easytoolsexpanded.broken", material.displayName())
                        .withStyle(ChatFormatting.RED));
            }
            lines.add(tierLine(material));
            lines.add(rodLine(rod));
            if (material.builtInBonus() > 0) {
                lines.add(bonusLine(tool, material));
            }
            if (tool != ToolType.SWORD) {
                lines.add(Component.translatable("tooltip.easytoolsexpanded.mining_speed",
                        format(ToolBuilder.miningSpeed(material, rod))).withStyle(ChatFormatting.GRAY));
            }
            int max = stack.getMaxDamage();
            lines.add(Component.translatable("tooltip.easytoolsexpanded.durability",
                    max - stack.getDamageValue(), max).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("tooltip.easytoolsexpanded.repairs_with",
                    material.displayName()).withStyle(ChatFormatting.DARK_GRAY));
        } else if (ArmorPiece.of(stack.getItem()) != null) {
            if (ToolBuilder.isBroken(stack)) {
                lines.add(Component.translatable("tooltip.easytoolsexpanded.broken_armor", material.displayName())
                        .withStyle(ChatFormatting.RED));
            }
            lines.add(tierLine(material));
            if (material.builtInBonus() > 0) {
                lines.add(Component.translatable("tooltip.easytoolsexpanded.bonus_health",
                        format(material.builtInBonus() * ToolBuilder.BONUS_HEALTH_PER_PIECE_LEVEL)).withStyle(ChatFormatting.AQUA));
            }
            int max = stack.getMaxDamage();
            lines.add(Component.translatable("tooltip.easytoolsexpanded.durability",
                    max - stack.getDamageValue(), max).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("tooltip.easytoolsexpanded.repairs_with",
                    material.displayName()).withStyle(ChatFormatting.DARK_GRAY));
        } else if (part != null) {
            lines.add(tierLine(material));
            if (part == PartType.ROD) {
                lines.add(rodBonus(material));
                lines.add(Component.translatable("tooltip.easytoolsexpanded.rod_hint").withStyle(ChatFormatting.DARK_GRAY));
            } else {
                lines.add(Component.translatable("tooltip.easytoolsexpanded.head_hint").withStyle(ChatFormatting.DARK_GRAY));
            }
        } else {
            return;
        }

        // Right under the item name.
        List<Component> tooltip = event.getToolTip();
        tooltip.addAll(Math.min(1, tooltip.size()), lines);
    }

    private static Component tierLine(EteMaterial material) {
        if (material.tier() == 0) {
            return Component.translatable("tooltip.easytoolsexpanded.tier_side", material.displayName())
                    .withStyle(ChatFormatting.GOLD);
        }
        return Component.translatable("tooltip.easytoolsexpanded.tier", material.tier(), material.displayName())
                .withStyle(ChatFormatting.GOLD);
    }

    private static Component bonusLine(ToolType tool, EteMaterial material) {
        int level = material.builtInBonus();
        if (tool.bonusIsDamage() && tool.bonusIsMining()) {
            return Component.translatable("tooltip.easytoolsexpanded.bonus_both",
                    Math.round(level * ToolBuilder.BONUS_MINING_PER_LEVEL * 100), format(level * ToolBuilder.BONUS_DAMAGE_PER_LEVEL))
                    .withStyle(ChatFormatting.AQUA);
        }
        if (tool.bonusIsDamage()) {
            return Component.translatable("tooltip.easytoolsexpanded.bonus_damage", format(level * ToolBuilder.BONUS_DAMAGE_PER_LEVEL))
                    .withStyle(ChatFormatting.AQUA);
        }
        return Component.translatable("tooltip.easytoolsexpanded.bonus_mining", Math.round(level * ToolBuilder.BONUS_MINING_PER_LEVEL * 100))
                .withStyle(ChatFormatting.AQUA);
    }

    private static Component rodLine(EteMaterial rod) {
        return Component.translatable("tooltip.easytoolsexpanded.rod", rod.displayName(), rodBonus(rod))
                .withStyle(ChatFormatting.GRAY);
    }

    private static Component rodBonus(EteMaterial rod) {
        if (!rod.hasRodBonus()) {
            return Component.translatable("tooltip.easytoolsexpanded.rod_bonus_none").withStyle(ChatFormatting.GRAY);
        }
        return Component.translatable("tooltip.easytoolsexpanded.rod_bonus",
                Math.round(rod.rodDurabilityBonus() * 100), Math.round(rod.rodSpeedBonus() * 100)).withStyle(ChatFormatting.GREEN);
    }

    private static String format(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
