package com.captaincody.easytoolsexpanded.tool;

import java.util.Map;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

/**
 * Armor values per material. Vanilla materials keep vanilla numbers and vanilla looks; steel sits between
 * iron and diamond; Mithril, Adamant and Dragonsteel go past netherite. Wood and stone have no armor.
 *
 * @param durabilityMultiplier piece durability = piece factor (11/16/15/13) x this
 * @param defense              helmet, chestplate, leggings, boots
 */
public record ArmorStats(int durabilityMultiplier, int[] defense, float toughness, float knockbackResistance,
        ResourceKey<EquipmentAsset> asset) {

    private static final Map<String, ArmorStats> BY_MATERIAL = Map.of(
            "copper", new ArmorStats(11, new int[] {2, 4, 3, 1}, 0.0F, 0.0F, vanilla("copper")),
            "gold", new ArmorStats(7, new int[] {2, 5, 3, 1}, 0.0F, 0.0F, vanilla("gold")),
            "iron", new ArmorStats(15, new int[] {2, 6, 5, 2}, 0.0F, 0.0F, vanilla("iron")),
            "steel", new ArmorStats(24, new int[] {3, 7, 5, 2}, 1.0F, 0.0F, ete("steel")),
            "diamond", new ArmorStats(33, new int[] {3, 8, 6, 3}, 2.0F, 0.0F, vanilla("diamond")),
            "netherite", new ArmorStats(37, new int[] {3, 8, 6, 3}, 3.0F, 0.1F, vanilla("netherite")),
            "mithril", new ArmorStats(45, new int[] {4, 9, 7, 4}, 4.0F, 0.1F, ete("mithril")),
            "adamant", new ArmorStats(55, new int[] {4, 9, 7, 4}, 5.0F, 0.15F, ete("adamant")),
            "dragonsteel", new ArmorStats(66, new int[] {5, 10, 8, 5}, 6.0F, 0.2F, ete("dragonsteel")));

    public static ArmorStats of(EteMaterial material) {
        return BY_MATERIAL.get(material.id());
    }

    public static boolean hasArmor(EteMaterial material) {
        return BY_MATERIAL.containsKey(material.id());
    }

    public int defense(ArmorPiece piece) {
        return this.defense[piece.ordinal()];
    }

    public int durability(ArmorPiece piece) {
        return piece.baseDurability() * this.durabilityMultiplier;
    }

    private static ResourceKey<EquipmentAsset> vanilla(String name) {
        return ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath("minecraft", name));
    }

    private static ResourceKey<EquipmentAsset> ete(String name) {
        return ResourceKey.create(EquipmentAssets.ROOT_ID, EasyToolsExpanded.id(name));
    }
}
