package com.captaincody.easytoolsexpanded.tool;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

/**
 * Armor values for a material (the optional "armor" object in a material file).
 *
 * <pre>
 * "armor": {
 *   "durability_multiplier": 15,        // piece durability = 11 / 16 / 15 / 13 x this
 *   "defense": [2, 6, 5, 2],            // helmet, chestplate, leggings, boots
 *   "toughness": 0.0,
 *   "knockback_resistance": 0.0,
 *   "asset": "minecraft:iron"           // equipment model: assets/<ns>/equipment/<name>.json
 * }
 * </pre>
 */
public record ArmorStats(int durabilityMultiplier, List<Integer> defense, float toughness, float knockbackResistance,
        Identifier assetId) {

    public static final Codec<ArmorStats> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("durability_multiplier").forGetter(ArmorStats::durabilityMultiplier),
            Codec.INT.listOf(4, 4).fieldOf("defense").forGetter(ArmorStats::defense),
            Codec.FLOAT.optionalFieldOf("toughness", 0.0F).forGetter(ArmorStats::toughness),
            Codec.FLOAT.optionalFieldOf("knockback_resistance", 0.0F).forGetter(ArmorStats::knockbackResistance),
            Identifier.CODEC.fieldOf("asset").forGetter(ArmorStats::assetId)
    ).apply(i, ArmorStats::new));

    public static ArmorStats of(EteMaterial material) {
        return material.data().armor().orElse(null);
    }

    public static boolean hasArmor(EteMaterial material) {
        return material.data().armor().isPresent();
    }

    public ResourceKey<EquipmentAsset> asset() {
        return ResourceKey.create(EquipmentAssets.ROOT_ID, this.assetId);
    }

    public int defense(ArmorPiece piece) {
        return this.defense.get(piece.ordinal());
    }

    public int durability(ArmorPiece piece) {
        return piece.baseDurability() * this.durabilityMultiplier;
    }
}
