package com.captaincody.easytoolsexpanded.tool;

import java.util.List;
import java.util.Optional;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * One rung of the tier ladder. Inputs are matched by tags, so any mod's copper, steel, diamonds etc. work.
 * The table lives in code for now; moving it to data files (so packs can rebalance it) is planned with the
 * JEI/EMI work in milestone 6.
 *
 * @param tier                ladder position shown in tooltips (0 = gold, which sits beside the ladder)
 * @param durability          head durability before the rod bonus (vanilla values where vanilla has the material)
 * @param miningSpeed         head mining speed before the rod bonus
 * @param attackDamageBonus   material attack bonus, added to every tool type
 * @param axeDamage           axe base damage for this material (axes vary per material in vanilla)
 * @param axeSpeed            axe attack-speed modifier for this material
 * @param rodDurabilityBonus  extra durability a rod of this material gives (0.2 = +20%)
 * @param rodSpeedBonus       extra mining/attack speed a rod of this material gives (0.1 = +10%)
 * @param builtInBonus        tiers 8-10: 1-3; adds mining speed (tools) or attack damage (sword, axe)
 * @param fireproof           tools don't burn in lava or fire (netherite and up)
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
        int builtInBonus,
        boolean fireproof,
        List<ShredValue> shredValues) {

    /** Grams of material in one item (an ingot, gem, plank or cobblestone). */
    public static final int GRAMS_PER_ITEM = 90;
    public static final int GRAMS_PER_NUGGET = 10;
    public static final int GRAMS_PER_BLOCK = 810;

    /** How many grams one item of a tag adds to the material bank when shredded. */
    public record ShredValue(TagKey<Item> tag, int grams) {}

    public static final TagKey<Item> PLANKS = itemTag("minecraft", "planks");
    public static final TagKey<Item> STICKS = itemTag("c", "rods/wooden");
    public static final TagKey<Item> COBBLESTONES = itemTag("c", "cobblestones");

    // Lowest tier first. Vanilla numbers for vanilla materials; steel and tiers 8-10 are ETE's.
    public static final EteMaterial WOOD = new EteMaterial("wood", 1, PLANKS, List.of(STICKS, PLANKS),
            vanillaTag("incorrect_for_wooden_tool"), 59, 2.0F, 0.0F, 6.0F, -3.2F, 0.0F, 0.0F, 0, false,
            List.of(new ShredValue(PLANKS, GRAMS_PER_ITEM)));
    public static final EteMaterial STONE = new EteMaterial("stone", 2, COBBLESTONES, List.of(COBBLESTONES),
            vanillaTag("incorrect_for_stone_tool"), 131, 4.0F, 1.0F, 7.0F, -3.2F, 0.0F, 0.0F, 0, false,
            List.of(new ShredValue(COBBLESTONES, GRAMS_PER_ITEM)));
    public static final EteMaterial COPPER = metal("copper", "ingots", 3, vanillaTag("incorrect_for_copper_tool"),
            190, 5.0F, 1.0F, 7.0F, -3.2F, 0.10F, 0.05F, 0, false);
    public static final EteMaterial IRON = metal("iron", "ingots", 4, vanillaTag("incorrect_for_iron_tool"),
            250, 6.0F, 2.0F, 6.0F, -3.1F, 0.20F, 0.10F, 0, false);
    public static final EteMaterial STEEL = metal("steel", "ingots", 5, vanillaTag("incorrect_for_iron_tool"),
            800, 7.0F, 2.5F, 6.0F, -3.1F, 0.30F, 0.15F, 0, false);
    public static final EteMaterial DIAMOND = metal("diamond", "gems", 6, vanillaTag("incorrect_for_diamond_tool"),
            1561, 8.0F, 3.0F, 5.0F, -3.0F, 0.40F, 0.20F, 0, false);
    public static final EteMaterial NETHERITE = metal("netherite", "ingots", 7, vanillaTag("incorrect_for_netherite_tool"),
            2031, 9.0F, 4.0F, 5.0F, -3.0F, 0.50F, 0.25F, 0, true);
    public static final EteMaterial MITHRIL = metal("mithril", "ingots", 8, eteTag("incorrect_for_mithril_tool"),
            3000, 10.0F, 5.0F, 5.0F, -3.0F, 0.60F, 0.30F, 1, true);
    public static final EteMaterial ADAMANT = metal("adamant", "ingots", 9, eteTag("incorrect_for_adamant_tool"),
            4500, 11.0F, 6.0F, 5.0F, -3.0F, 0.70F, 0.35F, 2, true);
    public static final EteMaterial DRAGONSTEEL = metal("dragonsteel", "ingots", 10, eteTag("incorrect_for_dragonsteel_tool"),
            6500, 12.0F, 7.0F, 5.0F, -3.0F, 0.80F, 0.40F, 3, true);
    /** Gold sits beside the ladder: very fast, very fragile. A gold rod trades nothing for speed. */
    public static final EteMaterial GOLD = metal("gold", "ingots", 0, vanillaTag("incorrect_for_gold_tool"),
            32, 12.0F, 0.0F, 6.0F, -3.0F, 0.0F, 0.20F, 0, false);

    /** Every material: the ladder in order, then gold. */
    public static final List<EteMaterial> ALL = List.of(WOOD, STONE, COPPER, IRON, STEEL, DIAMOND, NETHERITE,
            MITHRIL, ADAMANT, DRAGONSTEEL, GOLD);

    /** A material whose items follow the c: tag convention (c:ingots/x, c:nuggets/x, c:storage_blocks/x). */
    private static EteMaterial metal(String id, String form, int tier, TagKey<Block> incorrect, int durability,
            float speed, float attack, float axeDamage, float axeSpeed, float rodDurability, float rodSpeed,
            int builtInBonus, boolean fireproof) {
        TagKey<Item> main = itemTag("c", form + "/" + id);
        return new EteMaterial(id, tier, main, List.of(main), incorrect, durability, speed, attack, axeDamage, axeSpeed,
                rodDurability, rodSpeed, builtInBonus, fireproof, List.of(
                        new ShredValue(itemTag("c", "nuggets/" + id), GRAMS_PER_NUGGET),
                        new ShredValue(main, GRAMS_PER_ITEM),
                        new ShredValue(itemTag("c", "storage_blocks/" + id), GRAMS_PER_BLOCK)));
    }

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

    /** Hoe attack-speed modifier: vanilla hoes get faster with tier (wood -3 ... diamond and up 0). */
    public float hoeSpeed() {
        int effectiveTier = this.tier == 0 ? 2 : this.tier;
        return Math.min(0.0F, -3.0F + 0.6F * (effectiveTier - 1));
    }

    public Component displayName() {
        return Component.translatable("material.easytoolsexpanded." + this.id);
    }

    private static TagKey<Item> itemTag(String namespace, String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(namespace, path));
    }

    private static TagKey<Block> vanillaTag(String path) {
        return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("minecraft", path));
    }

    private static TagKey<Block> eteTag(String path) {
        return TagKey.create(Registries.BLOCK, EasyToolsExpanded.id(path));
    }
}
