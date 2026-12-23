package com.captaincody.easytoolsexpanded.tool;

import java.util.Locale;

import net.minecraft.network.chat.Component;

/**
 * The types of gem. A tool or armor piece holds one of each at most, so upgrading a gem is the only way to more of its
 * effect. The numbers below are per tier; for armor also per piece, and the pieces worn add up.
 */
public enum GemType {
    /** Mines, attacks and draws faster. */
    SPEED("speed", 0xFF7A5C, Home.TOOLS),
    /** Extra levels of Fortune and Looting, on top of any enchantment. */
    LUCK("luck", 0x5C7CFF, Home.TOOLS),
    /** More maximum durability. */
    DURABILITY("durability", 0x8CF4E2, Home.ANY),
    /** Slowly repairs itself while a player carries it. */
    SELF_REPAIR("self_repair", 0x41F384, Home.ANY),
    /** More damage: melee hits, arrows and pebbles. */
    POWER("power", 0xF3E3D8, Home.TOOLS),
    /** Reach blocks and mobs from farther away. Does nothing for bows and slingshots, so they don't take it. */
    REACH("reach", 0xC77DFF, Home.TOOLS),

    /** More maximum health. */
    VITALITY("vitality", 0xFF7FB0, Home.ARMOR),
    /** Less damage from everything the Resistance effect works on. */
    GUARD("guard", 0x9DB4CC, Home.ARMOR),
    /** Sends part of each hit back to whoever dealt it. */
    THORNS("thorns", 0xA5D64B, Home.ARMOR),
    /** Walk and run faster. */
    SWIFTNESS("swiftness", 0xFFE45C, Home.ARMOR),
    /** Less damage from fire and lava; none with a tier III gem in all four pieces. */
    FIRE_WARD("fire_ward", 0xFF9A3C, Home.ARMOR),
    /** Less fall damage; none with a tier III gem in all four pieces. */
    FEATHER("feather", 0xDCEBFF, Home.ARMOR);

    /** What a gem can be slotted into. */
    public enum Home { TOOLS, ARMOR, ANY }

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

    // Armor gems, per piece.
    /** Health points (2 = one heart). */
    public static final float VITALITY_PER_TIER = 1.0F;
    public static final float GUARD_PER_TIER = 0.02F;
    /** Share of the hit, before armor, that is sent back. */
    public static final float THORNS_PER_TIER = 0.05F;
    public static final float SWIFTNESS_PER_TIER = 0.02F;
    public static final float FIRE_WARD_PER_TIER = 0.25F / 3;
    public static final float FEATHER_PER_TIER = 0.25F / 3;

    private final String id;
    private final int color;
    private final Home home;

    GemType(String id, int color, Home home) {
        this.id = id;
        this.color = color;
        this.home = home;
    }

    public String id() {
        return this.id;
    }

    public int color() {
        return this.color;
    }

    /** Whether this gem does anything for that kind of tool. */
    public boolean worksOn(ToolType tool) {
        return this.home != Home.ARMOR && (this != REACH || !tool.isRanged());
    }

    public boolean worksOnArmor() {
        return this.home != Home.TOOLS;
    }

    public Home home() {
        return this.home;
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
            case VITALITY -> Math.round(tier * VITALITY_PER_TIER);
            case GUARD -> Math.round(tier * GUARD_PER_TIER * 100);
            case THORNS -> Math.round(tier * THORNS_PER_TIER * 100);
            case SWIFTNESS -> Math.round(tier * SWIFTNESS_PER_TIER * 100);
            case FIRE_WARD -> Math.round(tier * FIRE_WARD_PER_TIER * 100);
            case FEATHER -> Math.round(tier * FEATHER_PER_TIER * 100);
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
