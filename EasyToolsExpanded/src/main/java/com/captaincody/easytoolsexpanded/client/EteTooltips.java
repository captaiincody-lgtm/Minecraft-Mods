package com.captaincody.easytoolsexpanded.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.item.EteSlingshotItem;
import com.captaincody.easytoolsexpanded.move.WeaponMoves;
import com.captaincody.easytoolsexpanded.registry.ModDataComponents;
import com.captaincody.easytoolsexpanded.tool.ArmorPiece;
import com.captaincody.easytoolsexpanded.tool.Gem;
import com.captaincody.easytoolsexpanded.tool.GemType;
import com.captaincody.easytoolsexpanded.tool.Gems;
import com.captaincody.easytoolsexpanded.tool.Leveling;
import com.captaincody.easytoolsexpanded.tool.MaterialData;
import com.captaincody.easytoolsexpanded.tool.Plating;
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

        // A Workbench item that carries a saved tier and/or material bank.
        net.minecraft.world.item.component.BlockItemStateProperties blockState =
                stack.get(net.minecraft.core.component.DataComponents.BLOCK_STATE);
        Integer savedTier = blockState != null ? blockState.get(com.captaincody.easytoolsexpanded.block.WorkbenchBlock.TIER) : null;
        Map<String, Integer> bank = stack.get(ModDataComponents.BANK.get());
        if ((savedTier != null && savedTier > 0) || (bank != null && !bank.isEmpty())) {
            if (savedTier != null && savedTier > 0) {
                lines.add(Component.translatable("tooltip.easytoolsexpanded.bench_tier", savedTier)
                        .withStyle(ChatFormatting.GOLD));
            }
            if (bank != null) {
                for (EteMaterial m : EteMaterial.all()) {
                    int grams = bank.getOrDefault(m.id(), 0);
                    if (grams > 0) {
                        lines.add(Component.translatable("tooltip.easytoolsexpanded.bank", m.displayName(), grams)
                                .withStyle(ChatFormatting.GRAY));
                    }
                }
            }
            event.getToolTip().addAll(Math.min(1, event.getToolTip().size()), lines);
            return;
        }

        // Plated armor: vanilla, modded or ETE's own.
        EteMaterial plate = Plating.plateOf(stack).orElse(null);
        if (plate != null) {
            if (ToolBuilder.isBroken(stack)) {
                lines.add(Component.translatable("tooltip.easytoolsexpanded.broken_armor", plate.displayName())
                        .withStyle(ChatFormatting.RED));
            }
            ToolBuilder.materialOf(stack).ifPresent(own -> lines.add(tierLine(own)));
            lines.add(Component.translatable("tooltip.easytoolsexpanded.plated", plate.displayName(), wornPlateBonus(plate))
                    .withStyle(ChatFormatting.GRAY));
            if (plate.builtInBonus() > 0) {
                lines.add(Component.translatable("tooltip.easytoolsexpanded.bonus_health",
                        format(plate.builtInBonus() * ToolBuilder.BONUS_HEALTH_PER_PIECE_LEVEL)).withStyle(ChatFormatting.AQUA));
            }
            int max = stack.getMaxDamage();
            lines.add(Component.translatable("tooltip.easytoolsexpanded.durability",
                    max - stack.getDamageValue(), max).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("tooltip.easytoolsexpanded.repairs_with",
                    plate.displayName()).withStyle(ChatFormatting.DARK_GRAY));
            addLevelAndGems(lines, stack);
            event.getToolTip().addAll(Math.min(1, event.getToolTip().size()), lines);
            return;
        }
        // Unplated armor that could take a plate: say so.
        if (Plating.isPlateable(stack) && ToolBuilder.materialOf(stack).isEmpty()) {
            event.getToolTip().add(Math.min(1, event.getToolTip().size()),
                    Component.translatable("tooltip.easytoolsexpanded.plate_hint").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        Gem gem = Gem.of(stack);
        if (gem != null) {
            lines.add(gem.type().effect(gem.tier()).copy().withColor(gem.type().color()));
            if (gem.type() == GemType.REACH) {
                lines.add(Component.translatable("tooltip.easytoolsexpanded.gem_not_ranged").withStyle(ChatFormatting.GRAY));
            }
            lines.add(Component.translatable("tooltip.easytoolsexpanded.gem_hint."
                    + gem.type().home().name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.DARK_GRAY));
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
            EteMaterial rod = ToolBuilder.rodMaterialOf(stack).orElse(material);
            if (ToolBuilder.isBroken(stack)) {
                lines.add(Component.translatable("tooltip.easytoolsexpanded.broken", material.displayName())
                        .withStyle(ChatFormatting.RED));
            }
            lines.add(tierLine(material));
            if (tool.isRanged()) {
                addRangedLines(lines, stack, tool);
            } else {
                lines.add(rodLine(rod));
            }
            if (material.builtInBonus() > 0 && !tool.isRanged()) {
                lines.add(bonusLine(tool, material));
            }
            if (tool == ToolType.DRILL) {
                lines.add(Component.translatable("tooltip.easytoolsexpanded.drill_hint").withStyle(ChatFormatting.AQUA));
            } else if (tool == ToolType.COMBI) {
                lines.add(Component.translatable("tooltip.easytoolsexpanded.combi_hint").withStyle(ChatFormatting.AQUA));
            }
            Component trait = weaponTrait(tool);
            if (trait != null) {
                lines.add(trait.copy().withStyle(ChatFormatting.AQUA));
            }
            Component move = weaponMove(tool);
            if (move != null) {
                lines.add(move.copy().withStyle(ChatFormatting.YELLOW));
            }
            if (!tool.isMelee() && !tool.isRanged()) {
                float speed = ToolBuilder.miningSpeed(material, rod) * Gems.miningSpeedMultiplier(stack)
                        * (tool == ToolType.DRILL ? ToolBuilder.DRILL_SPEED : 1.0F);
                lines.add(Component.translatable("tooltip.easytoolsexpanded.mining_speed",
                        format(speed)).withStyle(ChatFormatting.GRAY));
            }
            int max = stack.getMaxDamage();
            lines.add(Component.translatable("tooltip.easytoolsexpanded.durability",
                    max - stack.getDamageValue(), max).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("tooltip.easytoolsexpanded.repairs_with",
                    material.displayName()).withStyle(ChatFormatting.DARK_GRAY));
            addLevelAndGems(lines, stack);
        } else if (part != null) {
            lines.add(tierLine(material));
            if (part == PartType.PLATE) {
                lines.add(plateBonus(material));
                if (material.builtInBonus() > 0) {
                    lines.add(Component.translatable("tooltip.easytoolsexpanded.bonus_health",
                            format(material.builtInBonus() * ToolBuilder.BONUS_HEALTH_PER_PIECE_LEVEL)).withStyle(ChatFormatting.AQUA));
                }
                lines.add(Component.translatable("tooltip.easytoolsexpanded.plate_part_hint").withStyle(ChatFormatting.DARK_GRAY));
            } else if (part.isAmmo()) {
                lines.add(Component.translatable("tooltip.easytoolsexpanded.ammo_damage",
                        Math.round((ToolBuilder.ammoMultiplier(stack) - 1.0F) * 100)).withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable("tooltip.easytoolsexpanded." + part.id() + "_hint").withStyle(ChatFormatting.DARK_GRAY));
            } else if (part == PartType.ROD) {
                lines.add(rodBonus(material));
                lines.add(Component.translatable("tooltip.easytoolsexpanded.rod_hint").withStyle(ChatFormatting.DARK_GRAY));
            } else {
                lines.add(Component.translatable(part.takesString() ? "tooltip.easytoolsexpanded.string_hint"
                        : "tooltip.easytoolsexpanded.head_hint").withStyle(ChatFormatting.DARK_GRAY));
            }
        } else {
            return;
        }

        // Right under the item name.
        List<Component> tooltip = event.getToolTip();
        tooltip.addAll(Math.min(1, tooltip.size()), lines);
    }

    /** Level, progress to the next one, and what the slotted gems add. */
    private static void addLevelAndGems(List<Component> lines, ItemStack stack) {
        int level = Leveling.level(stack);
        if (level >= Leveling.MAX_LEVEL) {
            lines.add(Component.translatable("tooltip.easytoolsexpanded.level_max", level).withStyle(ChatFormatting.GOLD));
        } else {
            int start = Leveling.xpAt(level);
            lines.add(Component.translatable("tooltip.easytoolsexpanded.level", level,
                    Leveling.xp(stack) - start, Leveling.xpAt(level + 1) - start).withStyle(ChatFormatting.GOLD));
        }
        lines.add(Component.translatable("tooltip.easytoolsexpanded.gems", Gems.count(stack), Leveling.slots(level))
                .withStyle(ChatFormatting.GRAY));
        for (GemType type : GemType.values()) {
            int tier = Gems.tier(stack, type);
            if (tier > 0) {
                lines.add(Component.literal(" ").append(type.effectOn(stack, tier)).withColor(type.color()));
            }
        }
    }

    /** Damage and draw speed; the tier 8-10 bonus is already in the damage. */
    private static void addRangedLines(List<Component> lines, ItemStack stack, ToolType tool) {
        if (tool == ToolType.BOW) {
            lines.add(Component.translatable("tooltip.easytoolsexpanded.arrow_damage",
                    Math.round((ToolBuilder.arrowDamageMultiplier(stack) - 1.0F) * 100)).withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("tooltip.easytoolsexpanded.pebble_damage",
                    EteSlingshotItem.PEBBLES, String.format(Locale.ROOT, "%.2f", ToolBuilder.pebbleDamage(stack)))
                    .withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("tooltip.easytoolsexpanded.draw_speed",
                Math.round((ToolBuilder.drawSpeed(stack) - 1.0F) * 100)).withStyle(ChatFormatting.GRAY));
    }

    /** The one thing that sets a weapon apart, or null (the sword is as in vanilla). Bows and slingshots say what they fire. */
    private static Component weaponTrait(ToolType tool) {
        String key = "tooltip.easytoolsexpanded.trait." + tool.id();
        return switch (tool) {
            case LONGSWORD -> Component.translatable(key, format(ToolType.LONGSWORD_REACH));
            case POLEARM -> Component.translatable(key, format(ToolType.POLEARM_REACH));
            case RAPIER -> Component.translatable(key, Math.round(ToolType.RAPIER_ARMOR_PIERCE * 100));
            case DAGGER -> Component.translatable(key, Math.round(ToolType.DAGGER_BACKSTAB * 100));
            case CLAYMORE -> Component.translatable(key, Math.round(ToolType.CLAYMORE_SWEEP * 100));
            case BOW, SLINGSHOT -> Component.translatable(key);
            default -> null;
        };
    }

    /** What the weapon's own move is and how to do it, or null. */
    private static Component weaponMove(ToolType tool) {
        String key = "tooltip.easytoolsexpanded.move." + tool.id();
        return switch (tool) {
            case LONGSWORD, RAPIER, DAGGER, POLEARM -> Component.translatable(key);
            case CLAYMORE -> Component.translatable(key, Math.round(WeaponMoves.CLAYMORE_BLOCK * 100));
            default -> null;
        };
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
            return Component.translatable("tooltip.easytoolsexpanded.bonus_damage", format(ToolBuilder.bonusDamage(tool, material)))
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

    /** What the plate on a finished piece adds. The durability line already includes its durability. */
    private static Component wornPlateBonus(EteMaterial material) {
        MaterialData.PlateStats plate = material.plateStats();
        return Component.translatable("tooltip.easytoolsexpanded.plate_bonus_worn", format(plate.armor()), format(plate.toughness()))
                .withStyle(ChatFormatting.GREEN);
    }

    private static Component plateBonus(EteMaterial material) {
        MaterialData.PlateStats plate = material.plateStats();
        return Component.translatable("tooltip.easytoolsexpanded.plate_bonus",
                Math.round(plate.durabilityBonus() * 100), Plating.minDurability(material), format(plate.armor()), format(plate.toughness()))
                .withStyle(ChatFormatting.GREEN);
    }

    private static String format(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
