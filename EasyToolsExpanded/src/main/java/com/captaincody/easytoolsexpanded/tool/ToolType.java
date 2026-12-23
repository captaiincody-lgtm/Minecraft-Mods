package com.captaincody.easytoolsexpanded.tool;

import com.captaincody.easytoolsexpanded.registry.ModItems;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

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
    COMBI("combi", "mineable/pickaxe", 3.0F, -2.8F, 9);

    private final String id;
    private final TagKey<Block> mineable;
    private final float baseDamage;
    private final float baseAttackSpeed;
    private final int headCost;

    ToolType(String id, String mineablePath, float baseDamage, float baseAttackSpeed, int headCost) {
        this.id = id;
        this.mineable = mineablePath == null ? null
                : TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("minecraft", mineablePath));
        this.baseDamage = baseDamage;
        this.baseAttackSpeed = baseAttackSpeed;
        this.headCost = headCost;
    }

    /** How many material items the head took to craft; a full repair costs the same. */
    public int headCost() {
        return this.headCost;
    }

    public String id() {
        return this.id;
    }

    /** Blocks this tool mines quickly; null for the sword. */
    public TagKey<Block> mineable() {
        return this.mineable;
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
        return this == SWORD || this == AXE;
    }

    /** Whether tier 8-10 bonuses add mining speed. */
    public boolean bonusIsMining() {
        return this != SWORD;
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
