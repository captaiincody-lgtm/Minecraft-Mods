package com.captaincody.easytoolsexpanded.tool;

import com.captaincody.easytoolsexpanded.registry.ModItems;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;

/**
 * The four armor pieces. Armor has no parts: it is crafted straight from material in the Tool Bench grid,
 * in the vanilla shapes, and its tier is its material.
 *
 * @param cost           material items in the recipe; a full repair costs the same
 * @param baseDurability vanilla's per-piece durability factor (times the material's multiplier)
 */
public enum ArmorPiece {
    HELMET("helmet", EquipmentSlot.HEAD, 5, 11),
    CHESTPLATE("chestplate", EquipmentSlot.CHEST, 8, 16),
    LEGGINGS("leggings", EquipmentSlot.LEGS, 7, 15),
    BOOTS("boots", EquipmentSlot.FEET, 4, 13);

    private final String id;
    private final EquipmentSlot slot;
    private final int cost;
    private final int baseDurability;

    ArmorPiece(String id, EquipmentSlot slot, int cost, int baseDurability) {
        this.id = id;
        this.slot = slot;
        this.cost = cost;
        this.baseDurability = baseDurability;
    }

    public String id() {
        return this.id;
    }

    public EquipmentSlot slot() {
        return this.slot;
    }

    public int cost() {
        return this.cost;
    }

    public int baseDurability() {
        return this.baseDurability;
    }

    public Item item() {
        return switch (this) {
            case HELMET -> ModItems.HELMET.get();
            case CHESTPLATE -> ModItems.CHESTPLATE.get();
            case LEGGINGS -> ModItems.LEGGINGS.get();
            case BOOTS -> ModItems.BOOTS.get();
        };
    }

    /** The piece worn in an equipment slot, or null for hands and other slots. */
    public static ArmorPiece forSlot(EquipmentSlot slot) {
        for (ArmorPiece piece : values()) {
            if (piece.slot == slot) {
                return piece;
            }
        }
        return null;
    }

    public static ArmorPiece of(Item item) {
        for (ArmorPiece piece : values()) {
            if (piece.item() == item) {
                return piece;
            }
        }
        return null;
    }
}
