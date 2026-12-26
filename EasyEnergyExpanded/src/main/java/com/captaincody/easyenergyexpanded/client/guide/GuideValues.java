package com.captaincody.easyenergyexpanded.client.guide;

import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.captaincody.easyenergyexpanded.EasyEnergyExpanded;
import com.captaincody.easyenergyexpanded.crystal.EnergyCrystalItem;
import com.captaincody.easyenergyexpanded.crystal.Fe;
import com.captaincody.easyenergyexpanded.reactor.StarTier;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The numbers the guide's text can use. A chapter writes {@code {first_power}} and gets the value the mod really uses, so
 * retuning a constant never leaves the book out of date. To offer a new number, add a line to {@link #VALUES}.
 */
public final class GuideValues {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-z0-9_.]+)}");
    /** The colour of *starred* words and of the chapter under the mouse. */
    static final int HIGHLIGHT = 0x7A3AA8;

    private static final Map<String, Supplier<String>> VALUES = Map.ofEntries(
            Map.entry("first_power", () -> Fe.amount(StarTier.power(1, 1))),
            Map.entry("max_heat", () -> number(StarTier.MAX_HEAT)),
            Map.entry("star_tiers", () -> number(StarTier.MAX_TIER)),
            Map.entry("water_minutes", () -> number(1000 * StarTier.TICKS_PER_MILLIBUCKET / 1200.0)),
            Map.entry("water_buckets", () -> number(StarTier.WATER_CAPACITY / 1000.0)),
            Map.entry("buffer_seconds", () -> number(StarTier.BUFFER_TICKS / 20.0)),
            Map.entry("first_crystal", () -> Fe.amount(EnergyCrystalItem.capacity(1))),
            Map.entry("crystal_growth", () -> number((double) EnergyCrystalItem.capacity(2) / EnergyCrystalItem.capacity(1))),
            Map.entry("top_size", () -> number(EnergyCrystalItem.MAX_TIER)));

    private GuideValues() {}

    static Component tr(String key, Object... args) {
        return Component.translatable("guide.easyenergyexpanded." + key, args);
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

    /** The text with its numbers. A name that isn't in {@link #VALUES} stays as it is, with a line in the log. */
    public static String fill(String raw) {
        return PLACEHOLDER.matcher(raw).replaceAll(match -> {
            Supplier<String> value = VALUES.get(match.group(1));
            if (value == null) {
                EasyEnergyExpanded.LOGGER.warn("Guide book: unknown value {}", match.group());
                return Matcher.quoteReplacement(match.group());
            }
            return Matcher.quoteReplacement(value.get());
        });
    }

    /** 1234.5 as "1,234.5"; at most two decimals, none if they're zero. */
    static String number(double value) {
        return String.format(Locale.ROOT, "%,.2f", value).replaceAll("\\.?0+$", "");
    }
}
