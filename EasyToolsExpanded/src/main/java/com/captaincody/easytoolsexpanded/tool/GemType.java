package com.captaincody.easytoolsexpanded.tool;

import net.minecraft.network.chat.Component;

/**
 * The four kinds of gem. Everything is linear: a tier II gem does exactly what two tier I gems do, and a tier III
 * what three do, so an upgrade saves slots. The numbers below are per tier.
 */
public enum GemType {
    /** Mines, attacks and draws faster. */
    SPEED("speed", 0xFF7A5C),
    /** Extra levels of Fortune and Looting, on top of any enchantment. */
    LUCK("luck", 0x5C7CFF),
    /** More maximum durability. */
    DURABILITY("durability", 0x8CF4E2),
    /** Slowly repairs itself while a player carries it. */
    SELF_REPAIR("self_repair", 0x41F384);

    public static final int MAX_TIER = 3;

    public static final float SPEED_PER_TIER = 0.10F;
    public static final int LUCK_PER_TIER = 1;
    public static final float DURABILITY_PER_TIER = 0.25F;
    /** Durability points restored every {@link #REPAIR_INTERVAL_TICKS}. */
    public static final int REPAIR_PER_TIER = 1;
    public static final int REPAIR_INTERVAL_TICKS = 200;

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

    /** What this many tiers' worth of the gem does, e.g. "+20% speed". */
    public Component effect(int tiers) {
        int amount = switch (this) {
            case SPEED -> Math.round(tiers * SPEED_PER_TIER * 100);
            case LUCK -> tiers * LUCK_PER_TIER;
            case DURABILITY -> Math.round(tiers * DURABILITY_PER_TIER * 100);
            case SELF_REPAIR -> tiers * REPAIR_PER_TIER * 1200 / REPAIR_INTERVAL_TICKS;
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
