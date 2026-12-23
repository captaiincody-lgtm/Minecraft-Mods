package com.captaincody.easytoolsexpanded.tool;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;

import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * A material on the tier ladder, as loaded from data packs (see {@link MaterialData} for the file format).
 * Materials live in the {@code easytoolsexpanded:material} datapack registry, which the server sends to
 * every player, so packs can rebalance ETE's materials or add their own without code.
 *
 * <p>{@link #all()} is the current list, refreshed when a server starts and when a player joins one.
 *
 * @param id   "iron" for ETE's own materials, "namespace:name" for anyone else's
 * @param data the values from the material's file
 */
public record EteMaterial(String id, MaterialData data) {
    public static final ResourceKey<Registry<MaterialData>> REGISTRY_KEY =
            ResourceKey.createRegistryKey(EasyToolsExpanded.id("material"));

    /** Grams of material in one item (an ingot, gem, plank or cobblestone): the unit of every repair cost. */
    public static final int GRAMS_PER_ITEM = 90;

    // Ids the code refers to directly.
    public static final String WOOD_ID = "wood";
    public static final String IRON_ID = "iron";
    public static final String GOLD_ID = "gold";
    public static final String DIAMOND_ID = "diamond";

    private static volatile List<EteMaterial> current = List.of();

    // ---------------------------------------------------------------- the current list

    /** Reload the material list from a registry access (called on server start and on joining a server). */
    public static void load(RegistryAccess registries) {
        List<EteMaterial> loaded = new ArrayList<>();
        registries.lookup(REGISTRY_KEY).ifPresent(registry -> registry.listElements().forEach(holder -> loaded.add(
                new EteMaterial(MaterialData.idString(holder.key().identifier(), EasyToolsExpanded.MODID), holder.value()))));
        loaded.sort(Comparator.comparingInt((EteMaterial m) -> m.data.order()).thenComparing(EteMaterial::id));
        current = List.copyOf(loaded);
        EasyToolsExpanded.LOGGER.info("Loaded {} Easy Tools Expanded materials: {}", loaded.size(),
                loaded.stream().map(EteMaterial::id).toList());
    }

    /** Every material, in ladder order. */
    public static List<EteMaterial> all() {
        return current;
    }

    public static Optional<EteMaterial> byId(String id) {
        if (id == null) {
            return Optional.empty();
        }
        for (EteMaterial material : current) {
            if (material.id.equals(id)) {
                return Optional.of(material);
            }
        }
        return Optional.empty();
    }

    /** The material an item shreds into, if any. */
    public static Optional<EteMaterial> shreddableAs(ItemStack stack) {
        return current.stream().filter(m -> m.shredGrams(stack) > 0).findFirst();
    }

    // ---------------------------------------------------------------- values (shorthands for the data)

    public int tier() {
        return this.data.tier();
    }

    public int color() {
        return this.data.color();
    }

    public TagKey<Item> headIngredient() {
        return this.data.headIngredient();
    }

    public List<TagKey<Item>> rodIngredients() {
        return this.data.rod().ingredients();
    }

    public TagKey<Block> incorrectForDrops() {
        return this.data.incorrectForDrops();
    }

    public int durability() {
        return this.data.tool().durability();
    }

    public float miningSpeed() {
        return this.data.tool().miningSpeed();
    }

    public float attackDamageBonus() {
        return this.data.tool().attackDamageBonus();
    }

    public float axeDamage() {
        return this.data.tool().axeDamage();
    }

    public float axeSpeed() {
        return this.data.tool().axeSpeed();
    }

    public float rodDurabilityBonus() {
        return this.data.rod().durabilityBonus();
    }

    public float rodSpeedBonus() {
        return this.data.rod().speedBonus();
    }

    public int builtInBonus() {
        return this.data.builtInBonus();
    }

    public boolean fireproof() {
        return this.data.fireproof();
    }

    public boolean isHeadIngredient(ItemStack stack) {
        return stack.is(this.data.headIngredient());
    }

    public boolean isRodIngredient(ItemStack stack) {
        return this.rodIngredients().stream().anyMatch(stack::is);
    }

    /** How many rods one craft makes from these items: 2 if they're all "double yield" (planks), else 1. */
    public int rodYield(List<ItemStack> inputs) {
        return this.data.rod().doubleYield()
                .filter(tag -> inputs.stream().allMatch(s -> s.is(tag)))
                .map(tag -> 2).orElse(1);
    }

    /** Grams one of these items is worth to this material's bank, or 0. */
    public int shredGrams(ItemStack stack) {
        for (MaterialData.ShredValue value : this.data.shred()) {
            if (stack.is(value.tag())) {
                return value.grams();
            }
        }
        return 0;
    }

    /** What a plate of this material adds to armor. Without a "plate" entry: derived from the rod bonus and tier. */
    public MaterialData.PlateStats plateStats() {
        return this.data.plate().orElseGet(() -> new MaterialData.PlateStats(
                this.rodDurabilityBonus() * 1.5F, Math.max(1, this.tier()) * 0.4F, Math.max(0, this.tier() - 3) * 0.5F));
    }

    public boolean hasRodBonus() {
        return this.rodDurabilityBonus() > 0 || this.rodSpeedBonus() > 0;
    }

    /** Hoe attack-speed modifier: vanilla hoes get faster with tier (wood -3 ... diamond and up 0). */
    public float hoeSpeed() {
        int effectiveTier = this.tier() == 0 ? 2 : this.tier();
        return Math.min(0.0F, -3.0F + 0.6F * (effectiveTier - 1));
    }

    /** "material.<namespace>.<name>" from the lang files; falls back to the capitalised name. */
    public Component displayName() {
        Identifier full = this.id.contains(":") ? Identifier.parse(this.id) : EasyToolsExpanded.id(this.id);
        String path = full.getPath();
        String fallback = path.isEmpty() ? path : Character.toUpperCase(path.charAt(0)) + path.substring(1).replace('_', ' ');
        return Component.translatableWithFallback("material." + full.getNamespace() + "." + path, fallback);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof EteMaterial m && m.id.equals(this.id);
    }

    @Override
    public int hashCode() {
        return this.id.hashCode();
    }
}
