package com.captaincody.easytoolsexpanded.client.guide;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.block.WorkbenchBlockEntity;
import com.captaincody.easytoolsexpanded.item.EteSlingshotItem;
import com.captaincody.easytoolsexpanded.move.WeaponMoves;
import com.captaincody.easytoolsexpanded.tool.EteMaterial;
import com.captaincody.easytoolsexpanded.tool.GemType;
import com.captaincody.easytoolsexpanded.tool.Leveling;
import com.captaincody.easytoolsexpanded.tool.PartType;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;
import com.captaincody.easytoolsexpanded.tool.ToolType;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The numbers the guide's text can use. A chapter writes {@code {rapier_pierce}} and gets the value the mod really
 * uses, so retuning a constant never leaves the book out of date. To offer a new number, add a line to {@link #VALUES}.
 */
final class GuideValues {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-z0-9_.]+)}");
    private static final int HIGHLIGHT = 0x9A3F12;

    private static final Map<String, Supplier<String>> VALUES = Map.ofEntries(
            Map.entry("grams_per_item", () -> number(EteMaterial.GRAMS_PER_ITEM)),
            Map.entry("grams_per_nugget", () -> number(EteMaterial.GRAMS_PER_ITEM / 9.0)),
            Map.entry("grams_per_block", () -> number(EteMaterial.GRAMS_PER_ITEM * 9)),
            Map.entry("bench_capacity", () -> number(WorkbenchBlockEntity.BASE_CAPACITY)),
            Map.entry("upgrade_grams", () -> number(WorkbenchBlockEntity.UPGRADE_GRAMS)),
            Map.entry("drill_slower", () -> percent(1.0F - ToolBuilder.DRILL_SPEED)),
            Map.entry("longsword_reach", () -> number(ToolType.LONGSWORD_REACH)),
            Map.entry("polearm_reach", () -> number(ToolType.POLEARM_REACH)),
            Map.entry("claymore_sweep", () -> percent(ToolType.CLAYMORE_SWEEP)),
            Map.entry("rapier_pierce", () -> percent(ToolType.RAPIER_ARMOR_PIERCE)),
            Map.entry("dagger_backstab", () -> percent(ToolType.DAGGER_BACKSTAB)),
            Map.entry("pebbles", () -> number(EteSlingshotItem.PEBBLES)),
            Map.entry("max_level", () -> number(Leveling.MAX_LEVEL)),
            Map.entry("max_slots", () -> number(Leveling.MAX_SLOTS)),
            Map.entry("first_level_xp", () -> number(Leveling.xpAt(2))),
            Map.entry("xp_step", () -> number(Leveling.xpAt(3) - 2 * Leveling.xpAt(2))),
            Map.entry("armor_xp", () -> number(Leveling.ARMOR_XP_PER_DAMAGE)),
            Map.entry("tool_gem_types", () -> number(gemTypes(GemType.Home.TOOLS))),
            Map.entry("armor_gem_types", () -> number(gemTypes(GemType.Home.ARMOR))),
            Map.entry("claymore_block", () -> percent(WeaponMoves.CLAYMORE_BLOCK)),
            Map.entry("slam_damage", () -> percent(WeaponMoves.SLAM_DAMAGE)),
            Map.entry("slam_radius", () -> number(WeaponMoves.SLAM_RADIUS)),
            Map.entry("pebbles_per_craft", () -> number(PartType.PEBBLE.craftCount())),
            Map.entry("arrows_per_craft", () -> number(PartType.ARROW.craftCount())));

    private GuideValues() {}

    /** How many types of gem fit tools, or armor. */
    private static long gemTypes(GemType.Home home) {
        return Arrays.stream(GemType.values()).filter(type -> type.home() == home || type.home() == GemType.Home.ANY).count();
    }

    /** Text from a chapter file as a component: placeholders filled in, and *starred* words highlighted. */
    static Component text(String raw) {
        String[] parts = fill(raw).split("\\*", -1);
        MutableComponent text = Component.empty();
        for (int i = 0; i < parts.length; i++) {
            MutableComponent part = Component.literal(parts[i]);
            text.append(i % 2 == 0 ? part : part.withColor(HIGHLIGHT));
        }
        return text;
    }

    private static String fill(String raw) {
        return PLACEHOLDER.matcher(raw).replaceAll(match -> {
            Supplier<String> value = VALUES.get(match.group(1));
            if (value == null) {
                EasyToolsExpanded.LOGGER.warn("Guide book: unknown value {}", match.group());
                return Matcher.quoteReplacement(match.group());
            }
            return value.get();
        });
    }

    /** 1234.5 as "1,234.5"; at most two decimals, none if they're zero. */
    static String number(double value) {
        String text = String.format(Locale.ROOT, "%,.2f", value);
        return text.replaceAll("\\.?0+$", "");
    }

    static String percent(float share) {
        return Math.round(share * 100) + "%";
    }
}
