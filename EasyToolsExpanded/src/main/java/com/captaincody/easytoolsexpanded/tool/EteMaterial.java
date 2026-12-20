package com.captaincody.easytoolsexpanded.tool;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * One rung of the tier ladder. Inputs are matched by tags, so any mod's planks, cobblestone or iron work.
 * Milestone 2 has wood, stone and iron; the rest of the ladder (and moving this table into data files) comes in milestone 4.
 *
 * @param durability          head durability before the rod bonus (vanilla values)
 * @param miningSpeed         head mining speed before the rod bonus (vanilla values)
 * @param attackDamageBonus   vanilla material attack bonus, added to every tool type
 * @param axeDamage           vanilla axe base damage for this material (axes vary per material)
 * @param axeSpeed            vanilla axe attack-speed modifier for this material
 * @param rodDurabilityBonus  extra durability a rod of this material gives (0.2 = +20%)
 * @param rodSpeedBonus       extra mining/attack speed a rod of this material gives (0.1 = +10%)
 */
public record EteMaterial(
        String id,
        int tier,
        TagKey<Item> headIngredient,
        List<TagKey<Item>> rodIngredients,
        TagKey<Block> incorrectForDrops,
        int durability,
        float miningSpeed,
        float attackDamageBonus,
        float axeDamage,
        float axeSpeed,
        float rodDurabilityBonus,
        float rodSpeedBonus,
        List<ShredValue> shredValues) {

    /** Grams of material in one item (an ingot, gem, plank or cobblestone). */
    public static final int GRAMS_PER_ITEM = 90;

    /** How many grams one item of a tag adds to the material bank when shredded. */
    public record ShredValue(TagKey<Item> tag, int grams) {}

    public static final TagKey<Item> PLANKS = itemTag("minecraft", "planks");
    public static final TagKey<Item> STICKS = itemTag("c", "rods/wooden");
    public static final TagKey<Item> COBBLESTONES = itemTag("c", "cobblestones");
    public static final TagKey<Item> IRON_INGOTS = itemTag("c", "ingots/iron");
    public static final TagKey<Item> IRON_NUGGETS = itemTag("c", "nuggets/iron");
    public static final TagKey<Item> IRON_BLOCKS = itemTag("c", "storage_blocks/iron");

    public static final EteMaterial WOOD = new EteMaterial("wood", 1, PLANKS, List.of(STICKS, PLANKS),
            blockTag("incorrect_for_wooden_tool"), 59, 2.0F, 0.0F, 6.0F, -3.2F, 0.0F, 0.0F,
            List.of(new ShredValue(PLANKS, GRAMS_PER_ITEM)));
    public static final EteMaterial STONE = new EteMaterial("stone", 2, COBBLESTONES, List.of(COBBLESTONES),
            blockTag("incorrect_for_stone_tool"), 131, 4.0F, 1.0F, 7.0F, -3.2F, 0.0F, 0.0F,
            List.of(new ShredValue(COBBLESTONES, GRAMS_PER_ITEM)));
    public static final EteMaterial IRON = new EteMaterial("iron", 4, IRON_INGOTS, List.of(IRON_INGOTS),
            blockTag("incorrect_for_iron_tool"), 250, 6.0F, 2.0F, 6.0F, -3.1F, 0.20F, 0.10F,
            List.of(new ShredValue(IRON_NUGGETS, 10), new ShredValue(IRON_INGOTS, GRAMS_PER_ITEM), new ShredValue(IRON_BLOCKS, 810)));

    /** Every material, lowest tier first. */
    public static final List<EteMaterial> ALL = List.of(WOOD, STONE, IRON);

    public static Optional<EteMaterial> byId(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return ALL.stream().filter(m -> m.id.equals(id)).findFirst();
    }

    public boolean isHeadIngredient(ItemStack stack) {
        return stack.is(this.headIngredient);
    }

    public boolean isRodIngredient(ItemStack stack) {
        return this.rodIngredients.stream().anyMatch(stack::is);
    }

    /** Grams one of these items is worth to this material's bank, or 0. */
    public int shredGrams(ItemStack stack) {
        for (ShredValue value : this.shredValues) {
            if (stack.is(value.tag())) {
                return value.grams();
            }
        }
        return 0;
    }

    /** The material an item shreds into, if any. */
    public static Optional<EteMaterial> shreddableAs(ItemStack stack) {
        return ALL.stream().filter(m -> m.shredGrams(stack) > 0).findFirst();
    }

    public boolean hasRodBonus() {
        return this.rodDurabilityBonus > 0 || this.rodSpeedBonus > 0;
    }

    public Component displayName() {
        return Component.translatable("material.easytoolsexpanded." + this.id);
    }

    private static TagKey<Item> itemTag(String namespace, String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(namespace, path));
    }

    private static TagKey<Block> blockTag(String path) {
        return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("minecraft", path));
    }
}
