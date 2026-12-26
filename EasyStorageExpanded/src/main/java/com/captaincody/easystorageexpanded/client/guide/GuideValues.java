package com.captaincody.easystorageexpanded.client.guide;

import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.captaincody.easystorageexpanded.block.ExtenderBlockEntity;
import com.captaincody.easystorageexpanded.block.TerminalBlockEntity;
import com.captaincody.easystorageexpanded.storage.StoreItem;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The numbers the guide's text can use. A chapter writes {@code {crystal_types}} and gets the value the mod really uses, so
 * retuning a constant never leaves the book out of date. To offer a new number, add a line to {@link #VALUES}.
 */
public final class GuideValues {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-z0-9_.]+)}");
    /** The colour of *starred* words and of the chapter under the mouse. */
    static final int HIGHLIGHT = 0x1F5F9E;

    private static final Map<String, Supplier<String>> VALUES = Map.ofEntries(
            Map.entry("crystal_types", () -> number(StoreType.maxTypes(StoreType.ITEM, 1))),
            Map.entry("crystal_stacks", () -> number(StoreType.unitsPerType(StoreType.ITEM, 1))),
            Map.entry("top_types", () -> number(StoreType.maxTypes(StoreType.ITEM, StoreType.MAX_TIER))),
            Map.entry("top_stacks", () -> number(StoreType.unitsPerType(StoreType.ITEM, StoreType.MAX_TIER))),
            Map.entry("tank_types", () -> number(StoreType.maxTypes(StoreType.FLUID, 1))),
            Map.entry("tank_buckets", () -> number(StoreType.unitsPerType(StoreType.FLUID, 1))),
            Map.entry("extender_crystals", () -> number(ExtenderBlockEntity.CRYSTALS)),
            Map.entry("upgrade_slots", () -> number(TerminalBlockEntity.UPGRADES)),
            Map.entry("name_length", () -> number(StoreItem.MAX_NAME)));

    private GuideValues() {}

    static Component tr(String key, Object... args) {
        return Component.translatable("guide.easystorageexpanded." + key, args);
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
                EasyStorageExpanded.LOGGER.warn("Guide book: unknown value {}", match.group());
                return Matcher.quoteReplacement(match.group());
            }
            return Matcher.quoteReplacement(value.get());
        });
    }

    static String roman(int tier) {
        String[] numerals = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI"};
        return tier <= numerals.length ? numerals[tier - 1] : String.valueOf(tier);
    }

    /** 16384 as "16,384", 8388608 as "8.4 M" and 4294967296 as "4.3 B". */
    static String number(long value) {
        if (value < 1_000_000) {
            return String.format(Locale.ROOT, "%,d", value);
        }
        boolean billions = value >= 1_000_000_000;
        return String.format(Locale.ROOT, "%.1f", value / (billions ? 1e9 : 1e6)).replace(".0", "") + (billions ? " B" : " M");
    }
}
