package com.captaincody.easytoolsexpanded.tool;

import java.util.Locale;

import net.minecraft.network.chat.Component;

/**
 * The types of gem. A tool holds one of each at most, so upgrading a gem is the only way to more of its effect.
 * The numbers below are per tier.
 */
public enum GemType {
    /** Mines, attacks and draws faster. */
    SPEED("speed", 0xFF7A5C),
    /** Extra levels of Fortune and Looting, on top of any enchantment. */
    LUCK("luck", 0x5C7CFF),
    /** More maximum durability. */
    DURABILITY("durability", 0x8CF4E2),
    /** Slowly repairs itself while a player carries it. */
    SELF_REPAIR("self_repair", 0x41F384),
    /** More damage: melee hits, arrows and pebbles. */
    POWER("power", 0xF3E3D8),
    /** Reach blocks and mobs from farther away. Does nothing for bows and slingshots, so they don't take it. */
    REACH("reach", 0xC77DFF);

    public static final int MAX_TIER = 3;

    public static final float SPEED_PER_TIER = 0.10F;
    public static final int LUCK_PER_TIER = 1;
    public static final float DURABILITY_PER_TIER = 0.25F;
    /** Durability points restored every {@link #REPAIR_INTERVAL_TICKS}. */
    public static final int REPAIR_PER_TIER = 1;
    public static final int REPAIR_INTERVAL_TICKS = 200;

    public static final float POWER_PER_TIER = 0.10F;
    /** Blocks. */
    public static final float REACH_PER_TIER = 0.5F;

    private final String id;
    private final int color;

    GemType(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public String id() {
        return this.id;
    }

    public int color() {
        return this.color;
    }

    /** Whether this gem does anything for that kind of tool. */
    public boolean worksOn(ToolType tool) {
        return this != REACH || !tool.isRanged();
    }

    /** What a gem of this tier does, e.g. "+20% speed". */
    public Component effect(int tier) {
        Object amount = switch (this) {
            case SPEED -> Math.round(tier * SPEED_PER_TIER * 100);
            case LUCK -> tier * LUCK_PER_TIER;
            case DURABILITY -> Math.round(tier * DURABILITY_PER_TIER * 100);
            case SELF_REPAIR -> tier * REPAIR_PER_TIER * 1200 / REPAIR_INTERVAL_TICKS;
            case POWER -> Math.round(tier * POWER_PER_TIER * 100);
            case REACH -> String.format(Locale.ROOT, "%.1f", tier * REACH_PER_TIER);
        };
        return Component.translatable("gem.easytoolsexpanded." + this.id + ".effect", amount);
    }

    static GemType byId(String id) {
        for (GemType type : values()) {
            if (type.id.equals(id)) {
                return type;
            }
        }
        return null;
    }
}
