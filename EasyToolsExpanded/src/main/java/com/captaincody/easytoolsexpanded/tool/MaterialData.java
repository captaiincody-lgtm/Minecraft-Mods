package com.captaincody.easytoolsexpanded.tool;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * One material as written in a data pack: {@code data/<namespace>/easytoolsexpanded/material/<name>.json}.
 * The file name is the material's id. ETE ships its own materials this way; packs can override them
 * (same path) or add new ones (any namespace).
 *
 * <pre>
 * {
 *   "tier": 4,                         // shown in tooltips; 0 = beside the ladder (like gold)
 *   "order": 40,                       // sort position in lists and the bank (low first)
 *   "color": "#DCDCDC",                // tints the generic textures if no dedicated model exists
 *   "head_ingredient": "c:ingots/iron",
 *   "incorrect_for_drops": "minecraft:incorrect_for_iron_tool",
 *   "tool": { "durability": 250, "mining_speed": 6.0, "attack_damage_bonus": 2.0, "axe_damage": 6.0, "axe_speed": -3.1 },
 *   "rod": { "ingredients": ["c:ingots/iron"], "durability_bonus": 0.2, "speed_bonus": 0.1 },
 *   "built_in_bonus": 0,               // 1-3 for tiers 8-10
 *   "fireproof": false,
 *   "shred": [ { "tag": "c:ingots/iron", "grams": 90 } ],
 *   "plate": { "durability_bonus": 0.3, "armor": 1.5, "toughness": 0.5 },   // what a plate adds to armor
 *   "armor": { ... }                   // optional: ETE makes armor of this material (only for materials
 *                                      // vanilla and other mods don't already cover)
 * }
 * </pre>
 */
public record MaterialData(
        int tier,
        int order,
        int color,
        TagKey<Item> headIngredient,
        TagKey<Block> incorrectForDrops,
        ToolStats tool,
        RodStats rod,
        int builtInBonus,
        boolean fireproof,
        List<ShredValue> shred,
        Optional<PlateStats> plate,
        Optional<ArmorStats> armor) {

    /**
     * What a plate of this material adds to a piece of armor (any armor, vanilla or modded).
     *
     * @param durabilityBonus extra durability (0.3 = +30%)
     * @param armor           extra armor points per piece
     * @param toughness       extra armor toughness per piece
     */
    public record PlateStats(float durabilityBonus, float armor, float toughness) {
        public static final Codec<PlateStats> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.optionalFieldOf("durability_bonus", 0.0F).forGetter(PlateStats::durabilityBonus),
                Codec.FLOAT.optionalFieldOf("armor", 0.0F).forGetter(PlateStats::armor),
                Codec.FLOAT.optionalFieldOf("toughness", 0.0F).forGetter(PlateStats::toughness)
        ).apply(i, PlateStats::new));
    }

    public record ToolStats(int durability, float miningSpeed, float attackDamageBonus, float axeDamage, float axeSpeed) {
        public static final Codec<ToolStats> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("durability").forGetter(ToolStats::durability),
                Codec.FLOAT.fieldOf("mining_speed").forGetter(ToolStats::miningSpeed),
                Codec.FLOAT.fieldOf("attack_damage_bonus").forGetter(ToolStats::attackDamageBonus),
                Codec.FLOAT.optionalFieldOf("axe_damage", 5.0F).forGetter(ToolStats::axeDamage),
                Codec.FLOAT.optionalFieldOf("axe_speed", -3.0F).forGetter(ToolStats::axeSpeed)
        ).apply(i, ToolStats::new));
    }

    /**
     * @param doubleYield items of this tag make 2 rods instead of 1 (planks, for wooden rods)
     */
    public record RodStats(List<TagKey<Item>> ingredients, float durabilityBonus, float speedBonus,
            Optional<TagKey<Item>> doubleYield) {
        public static final Codec<RodStats> CODEC = RecordCodecBuilder.create(i -> i.group(
                TagKey.codec(Registries.ITEM).listOf().fieldOf("ingredients").forGetter(RodStats::ingredients),
                Codec.FLOAT.optionalFieldOf("durability_bonus", 0.0F).forGetter(RodStats::durabilityBonus),
                Codec.FLOAT.optionalFieldOf("speed_bonus", 0.0F).forGetter(RodStats::speedBonus),
                TagKey.codec(Registries.ITEM).optionalFieldOf("double_yield").forGetter(RodStats::doubleYield)
        ).apply(i, RodStats::new));
    }

    /** How many grams one item of a tag adds to the bank when shredded. */
    public record ShredValue(TagKey<Item> tag, int grams) {
        public static final Codec<ShredValue> CODEC = RecordCodecBuilder.create(i -> i.group(
                TagKey.codec(Registries.ITEM).fieldOf("tag").forGetter(ShredValue::tag),
                Codec.INT.fieldOf("grams").forGetter(ShredValue::grams)
        ).apply(i, ShredValue::new));
    }

    /** Tags written without a leading '#', e.g. "c:ingots/iron". */
    private static final Codec<TagKey<Item>> ITEM_TAG = TagKey.codec(Registries.ITEM);
    private static final Codec<TagKey<Block>> BLOCK_TAG = TagKey.codec(Registries.BLOCK);

    /** "#RRGGBB" or "RRGGBB". */
    private static final Codec<Integer> COLOR = Codec.STRING.comapFlatMap(text -> {
        String hex = text.startsWith("#") ? text.substring(1) : text;
        try {
            return DataResult.success(Integer.parseInt(hex, 16) & 0xFFFFFF);
        } catch (NumberFormatException e) {
            return DataResult.error(() -> "Not a colour: " + text);
        }
    }, value -> String.format("#%06X", value & 0xFFFFFF));

    public static final Codec<MaterialData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("tier").forGetter(MaterialData::tier),
            Codec.INT.optionalFieldOf("order", 0).forGetter(MaterialData::order),
            COLOR.optionalFieldOf("color", 0xAAAAAA).forGetter(MaterialData::color),
            ITEM_TAG.fieldOf("head_ingredient").forGetter(MaterialData::headIngredient),
            BLOCK_TAG.fieldOf("incorrect_for_drops").forGetter(MaterialData::incorrectForDrops),
            ToolStats.CODEC.fieldOf("tool").forGetter(MaterialData::tool),
            RodStats.CODEC.fieldOf("rod").forGetter(MaterialData::rod),
            Codec.INT.optionalFieldOf("built_in_bonus", 0).forGetter(MaterialData::builtInBonus),
            Codec.BOOL.optionalFieldOf("fireproof", false).forGetter(MaterialData::fireproof),
            ShredValue.CODEC.listOf().optionalFieldOf("shred", List.of()).forGetter(MaterialData::shred),
            PlateStats.CODEC.optionalFieldOf("plate").forGetter(MaterialData::plate),
            ArmorStats.CODEC.optionalFieldOf("armor").forGetter(MaterialData::armor)
    ).apply(i, MaterialData::new));

    /** Identifier text for a material: ETE's own are stored by name ("iron"); others with their namespace. */
    public static String idString(Identifier id, String defaultNamespace) {
        return id.getNamespace().equals(defaultNamespace) ? id.getPath() : id.toString();
    }
}
