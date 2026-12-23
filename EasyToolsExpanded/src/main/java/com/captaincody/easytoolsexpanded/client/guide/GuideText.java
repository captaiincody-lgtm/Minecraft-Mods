package com.captaincody.easytoolsexpanded.client.guide;

import java.util.ArrayList;
import java.util.List;

import com.captaincody.easytoolsexpanded.tool.EteMaterial;
import com.captaincody.easytoolsexpanded.tool.MaterialData;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;
import com.captaincody.easytoolsexpanded.tool.ToolType;

import net.minecraft.network.chat.Component;

/** Stat lines the guide builds from the mod's own data. */
final class GuideText {
    private GuideText() {}

    static Component tr(String key, Object... args) {
        return Component.translatable("guide.easytoolsexpanded." + key, args);
    }

    static String roman(int tier) {
        return switch (tier) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(tier);
        };
    }

    /** Short lines beside a tool's recipe: the stats with this head and a plain rod. */
    static List<Component> toolStats(ToolType tool, EteMaterial head) {
        EteMaterial rod = EteMaterial.byId(EteMaterial.WOOD_ID).orElse(head);
        List<Component> lines = new ArrayList<>();
        lines.add(head.displayName());
        if (tool == ToolType.BOW) {
            lines.add(tr("stat.arrows", Math.round((ToolBuilder.arrowDamageMultiplier(head) - 1.0F) * 100)));
        } else if (tool == ToolType.SLINGSHOT) {
            lines.add(tr("stat.pebble", GuideValues.number(ToolBuilder.pebbleDamage(head))));
        } else if (tool.isMelee()) {
            lines.add(tr("stat.damage", GuideValues.number(
                    1.0F + ToolBuilder.attackDamage(tool, head) + ToolBuilder.bonusDamage(tool, head))));
            lines.add(tr("stat.swings", GuideValues.number(4.0F + ToolBuilder.attackSpeedModifier(tool, head, rod))));
        } else {
            float speed = ToolBuilder.miningSpeed(head, rod) * (tool == ToolType.DRILL ? ToolBuilder.DRILL_SPEED : 1.0F);
            lines.add(tr("stat.mining", GuideValues.number(
                    speed * (1.0F + head.builtInBonus() * ToolBuilder.BONUS_MINING_PER_LEVEL))));
        }
        lines.add(tr("stat.uses", GuideValues.number(
                tool.isRanged() ? ToolBuilder.rangedDurability(head) : ToolBuilder.durability(head, rod))));
        return lines;
    }

    /** A material's page: what it does as a head, a rod and a plate. */
    static List<Component> materialStats(EteMaterial material) {
        List<Component> lines = new ArrayList<>();
        lines.add(tr("material.head", GuideValues.number(material.durability()), GuideValues.number(material.miningSpeed()),
                GuideValues.number(material.attackDamageBonus())));
        lines.add(material.hasRodBonus()
                ? tr("material.rod", Math.round(material.rodDurabilityBonus() * 100), Math.round(material.rodSpeedBonus() * 100))
                : tr("material.rod_none"));
        MaterialData.PlateStats plate = material.plateStats();
        Component plateLine = tr(plate.toughness() > 0 ? "material.plate" : "material.plate_no_toughness",
                Math.round(plate.durabilityBonus() * 100), GuideValues.number(plate.armor()), GuideValues.number(plate.toughness()));
        lines.add(plateLine);
        int bonus = material.builtInBonus();
        if (bonus > 0) {
            lines.add(tr("material.built_in", Math.round(bonus * ToolBuilder.BONUS_MINING_PER_LEVEL * 100),
                    GuideValues.number(bonus * ToolBuilder.BONUS_DAMAGE_PER_LEVEL),
                    GuideValues.number(bonus * ToolBuilder.BONUS_HEALTH_PER_PIECE_LEVEL)));
        }
        if (material.fireproof()) {
            lines.add(tr("material.fireproof"));
        }
        return lines;
    }
}
