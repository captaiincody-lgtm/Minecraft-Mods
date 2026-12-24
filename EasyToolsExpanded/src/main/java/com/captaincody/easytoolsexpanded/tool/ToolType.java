package com.captaincody.easytoolsexpanded.tool;

import com.captaincody.easytoolsexpanded.registry.ModItems;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The finished tools. Base damage/speed are vanilla's per-type values. Axes and hoes take theirs from the
 * material, as in vanilla (hoes always hit for 1, and swing faster at higher tiers).
 */
public enum ToolType {
    PICKAXE("pickaxe", "mineable/pickaxe", 1.0F, -2.8F, 3),
    AXE("axe", "mineable/axe", 0.0F, 0.0F, 3),
    SHOVEL("shovel", "mineable/shovel", 1.5F, -3.0F, 1),
    SWORD("sword", null, 3.0F, -2.4F, 2),
    HOE("hoe", "mineable/hoe", 0.0F, 0.0F, 2),
    /** 3x3 mining tool for both stone/minerals and dirt/sand/gravel (head costs 6 items). */
    DRILL("drill", "mineable/pickaxe", 2.0F, -3.1F, 6),
    /** Pickaxe + axe + shovel + hoe in one (crafted from all four heads: 3+3+1+2 = 9 items). */
    COMBI("combi", "mineable/pickaxe", 3.0F, -2.8F, 9),

    // Weapons. Each has one trait of its own. The last number scales the material's damage (and the tier 8-10
    // bonus) to the swing speed, so slow and fast weapons stay about as strong as the sword at every tier.
    /** A bit more reach than the sword. Swings in pairs: a slow one, then a quick one. */
    LONGSWORD("longsword", 2.7F, -2.9F, 3, 0.92F),
    /** Quick, and ignores part of the target's armor. */
    RAPIER("rapier", 2.0F, -2.1F, 3, 0.8F),
    /** Twice as fast as the sword, half as strong; hits harder from behind. */
    DAGGER("dagger", 0.8F, -0.8F, 2, 0.5F),
    /** The slowest and heaviest; its sweep hits everything around the target hard. */
    CLAYMORE("claymore", 6.5F, -3.1F, 6, 1.75F),
    /** The longest reach. */
    POLEARM("polearm", 4.0F, -2.9F, 4, 1.3F),

    // Ranged weapons: a handle or frame plus string, no rod.
    BOW("bow", 3),
    /** Fires a spread of pebbles. */
    SLINGSHOT("slingshot", 4);

    /** Extra reach in blocks. */
    public static final float LONGSWORD_REACH = 0.5F;
    public static final float POLEARM_REACH = 1.5F;
    /** Share of a claymore's damage that its sweep deals to everything else it hits. */
    public static final float CLAYMORE_SWEEP = 0.75F;
    /** Share of the armor's protection that a rapier ignores. */
    public static final float RAPIER_ARMOR_PIERCE = 0.3F;
    /** Extra damage of a dagger hit from behind. */
    public static final float DAGGER_BACKSTAB = 0.5F;

    private enum Kind { TOOL, MELEE, RANGED }

    private final String id;
    private final TagKey<Block> mineable;
    private final float baseDamage;
    private final float baseAttackSpeed;
    private final int headCost;
    private final Kind kind;
    private final float damageScale;

    /** A mining tool, or the sword (no mineable tag). */
    ToolType(String id, String mineablePath, float baseDamage, float baseAttackSpeed, int headCost) {
        this.id = id;
        this.mineable = mineablePath == null ? null
                : TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("minecraft", mineablePath));
        this.baseDamage = baseDamage;
        this.baseAttackSpeed = baseAttackSpeed;
        this.headCost = headCost;
        this.kind = mineablePath == null ? Kind.MELEE : Kind.TOOL;
        this.damageScale = 1.0F;
    }

    /** A melee weapon. */
    ToolType(String id, float baseDamage, float baseAttackSpeed, int headCost, float damageScale) {
        this.id = id;
        this.mineable = null;
        this.baseDamage = baseDamage;
        this.baseAttackSpeed = baseAttackSpeed;
        this.headCost = headCost;
        this.kind = Kind.MELEE;
        this.damageScale = damageScale;
    }

    /** A ranged weapon. */
    ToolType(String id, int headCost) {
        this.id = id;
        this.mineable = null;
        this.baseDamage = 0.0F;
        this.baseAttackSpeed = 0.0F;
        this.headCost = headCost;
        this.kind = Kind.RANGED;
        this.damageScale = 1.0F;
    }

    /** Swords and the other close-combat weapons (not axes, which are tools). */
    public boolean isMelee() {
        return this.kind == Kind.MELEE;
    }

    /** Bows and slingshots: assembled with string, no rod. */
    public boolean isRanged() {
        return this.kind == Kind.RANGED;
    }

    /** How much of the material's attack damage (and tier 8-10 damage bonus) this weapon gets per hit. */
    public float damageScale() {
        return this.damageScale;
    }

    /** Weapons whose full-strength swing also hits mobs next to the target. */
    public boolean sweeps() {
        return this == SWORD || this == LONGSWORD || this == CLAYMORE;
    }

    /** Extra entity reach in blocks. */
    public float extraReach() {
        return switch (this) {
            case LONGSWORD -> LONGSWORD_REACH;
            case POLEARM -> POLEARM_REACH;
            default -> 0.0F;
        };
    }

    /** How many material items the head took to craft; a full repair costs the same. */
    public int headCost() {
        return this.headCost;
    }

    public String id() {
        return this.id;
    }

    /** Blocks this tool mines quickly; null for weapons. */
    public TagKey<Block> mineable() {
        return this.mineable;
    }

    /** Whether working this block is what the tool is made for. Weapons have no such blocks. */
    public boolean isJob(BlockState state) {
        return switch (this) {
            case DRILL -> state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL);
            case COMBI -> state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_AXE)
                    || state.is(BlockTags.MINEABLE_WITH_SHOVEL) || state.is(BlockTags.MINEABLE_WITH_HOE);
            default -> this.mineable != null && state.is(this.mineable);
        };
    }

    public float baseDamage(EteMaterial head) {
        return switch (this) {
            case AXE -> head.axeDamage();
            case HOE -> -head.attackDamageBonus();
            default -> this.baseDamage;
        };
    }

    public float baseAttackSpeed(EteMaterial head) {
        return switch (this) {
            case AXE -> head.axeSpeed();
            case HOE -> head.hoeSpeed();
            default -> this.baseAttackSpeed;
        };
    }

    /** Whether tier 8-10 bonuses add attack damage (weapons) rather than mining speed. */
    public boolean bonusIsDamage() {
        return this.isMelee() || this == AXE;
    }

    /** Whether tier 8-10 bonuses add mining speed. */
    public boolean bonusIsMining() {
        return this.kind == Kind.TOOL;
    }

    public Item item() {
        return switch (this) {
            case PICKAXE -> ModItems.PICKAXE.get();
            case AXE -> ModItems.AXE.get();
            case SHOVEL -> ModItems.SHOVEL.get();
            case SWORD -> ModItems.SWORD.get();
            case HOE -> ModItems.HOE.get();
            case DRILL -> ModItems.DRILL.get();
            case COMBI -> ModItems.COMBI.get();
            case LONGSWORD -> ModItems.LONGSWORD.get();
            case RAPIER -> ModItems.RAPIER.get();
            case DAGGER -> ModItems.DAGGER.get();
            case CLAYMORE -> ModItems.CLAYMORE.get();
            case POLEARM -> ModItems.POLEARM.get();
            case BOW -> ModItems.BOW.get();
            case SLINGSHOT -> ModItems.SLINGSHOT.get();
        };
    }

    public static ToolType of(Item item) {
        for (ToolType type : values()) {
            if (type.item() == item) {
                return type;
            }
        }
        return null;
    }
}
