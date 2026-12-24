package com.captaincody.easytoolsexpanded.tool;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The types of gem. A tool or armor piece holds one of each at most, so upgrading a gem is the only way to more of its
 * effect. The numbers below are per tier, or one per tier starting at tier I; for armor also per piece, and the pieces
 * worn add up.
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

    /** Mining gains much more than attacking: mobs are briefly immune after a hit, so very fast swings are wasted. */
    private static final float[] MINING_SPEED = {0.25F, 0.50F, 0.80F, 1.15F, 1.50F};
    /** Attack speed, and the draw speed of bows and slingshots. */
    public static final float ATTACK_SPEED_PER_TIER = 0.10F;
    public static final int LUCK_PER_TIER = 1;
    private static final float[] DURABILITY_BONUS = {0.25F, 0.50F, 1.00F, 1.50F, 2.00F};
    /** Self-repair restores this many points a minute, or this share of the maximum durability if that is more. */
    public static final int REPAIR_PER_TIER = 6;
    public static final float REPAIR_SHARE_PER_TIER = 0.0025F;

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

    /** The best tier of this gem. */
    public int maxTier() {
        return switch (this) {
            case SPEED, DURABILITY, SELF_REPAIR, POWER -> 5;
            default -> 3;
        };
    }

    /** Extra mining speed of a speed gem: 0.25 = 25% faster. Tier 0 (no gem) gives 0. */
    public static float miningSpeedBonus(int tier) {
        return perTier(MINING_SPEED, tier);
    }

    /** Extra maximum durability of a durability gem: 0.25 = 25% more. Tier 0 (no gem) gives 0. */
    public static float durabilityBonus(int tier) {
        return perTier(DURABILITY_BONUS, tier);
    }

    private static float perTier(float[] bonuses, int tier) {
        return tier <= 0 ? 0.0F : bonuses[Math.min(tier, bonuses.length) - 1];
    }

    /** Durability points a self-repair gem restores in a minute on something with this much maximum durability. */
    public static int repairPerMinute(int tier, int maxDurability) {
        return Math.max(tier * REPAIR_PER_TIER, Math.round(tier * REPAIR_SHARE_PER_TIER * maxDurability));
    }

    /** What a gem of this tier does, e.g. "+20% damage". */
    public Component effect(int tier) {
        if (this == SPEED) {
            return Component.translatable("gem.easytoolsexpanded.speed.effect",
                    Math.round(miningSpeedBonus(tier) * 100), Math.round(tier * ATTACK_SPEED_PER_TIER * 100));
        }
        if (this == SELF_REPAIR) {
            return Component.translatable("gem.easytoolsexpanded.self_repair.effect", tier * REPAIR_PER_TIER,
                    new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(tier * REPAIR_SHARE_PER_TIER * 100));
        }
        Object amount = switch (this) {
            case LUCK -> tier * LUCK_PER_TIER;
            case DURABILITY -> Math.round(durabilityBonus(tier) * 100);
            case POWER -> Math.round(tier * POWER_PER_TIER * 100);
            case REACH -> String.format(Locale.ROOT, "%.1f", tier * REACH_PER_TIER);
            case VITALITY -> Math.round(tier * VITALITY_PER_TIER);
            case GUARD -> Math.round(tier * GUARD_PER_TIER * 100);
            case THORNS -> Math.round(tier * THORNS_PER_TIER * 100);
            case SWIFTNESS -> Math.round(tier * SWIFTNESS_PER_TIER * 100);
            case FIRE_WARD -> Math.round(tier * FIRE_WARD_PER_TIER * 100);
            case FEATHER -> Math.round(tier * FEATHER_PER_TIER * 100);
            default -> "";
        };
        return Component.translatable("gem.easytoolsexpanded." + this.id + ".effect", amount);
    }

    /** What a gem of this tier does for this tool: the part of a speed gem that matters most, and the exact repair rate. */
    public Component effectOn(ItemStack stack, int tier) {
        ToolType tool = ToolType.of(stack.getItem());
        if (this == SPEED && tool != null) {
            if (tool.isRanged()) {
                return Component.translatable("gem.easytoolsexpanded.speed.draw", Math.round(tier * ATTACK_SPEED_PER_TIER * 100));
            }
            return tool.isMelee()
                    ? Component.translatable("gem.easytoolsexpanded.speed.attack", Math.round(tier * ATTACK_SPEED_PER_TIER * 100))
                    : Component.translatable("gem.easytoolsexpanded.speed.mining", Math.round(miningSpeedBonus(tier) * 100));
        }
        if (this == SELF_REPAIR) {
            return Component.translatable("gem.easytoolsexpanded.self_repair.exact", repairPerMinute(tier, stack.getMaxDamage()));
        }
        return this.effect(tier);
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
