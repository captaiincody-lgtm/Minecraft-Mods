package com.captaincody.easytoolsexpanded.client.guide;

import java.util.Optional;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.registry.ModItems;
import com.captaincody.easytoolsexpanded.tool.ArmorPiece;
import com.captaincody.easytoolsexpanded.tool.ArmorStats;
import com.captaincody.easytoolsexpanded.tool.EteMaterial;
import com.captaincody.easytoolsexpanded.tool.Gem;
import com.captaincody.easytoolsexpanded.tool.GemType;
import com.captaincody.easytoolsexpanded.tool.PartType;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;
import com.captaincody.easytoolsexpanded.tool.ToolType;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Turns the item names used in chapter files into stacks:
 * <ul>
 *   <li>{@code minecraft:flint}, or {@code #c:ingots/iron} for one item of a tag;</li>
 *   <li>{@code tool:drill:iron}, {@code part:rod:steel}, {@code armor:helmet:mithril}, {@code gem:speed:1};</li>
 *   <li>inside a recipe that cycles through the materials, the last part can be left out ({@code part:axe_head}), and
 *       {@code head} / {@code rod} are the items that make a head or rod of that material.</li>
 * </ul>
 */
final class GuideItems {
    private final HolderLookup.Provider registries;

    GuideItems(HolderLookup.Provider registries) {
        this.registries = registries;
    }

    HolderLookup.Provider registries() {
        return this.registries;
    }

    ItemStack get(String name) {
        return this.get(name, null);
    }

    /** The named stack, or an empty one (with a line in the log) if there is no such thing. */
    ItemStack get(String name, EteMaterial current) {
        ItemStack stack = this.find(name, current);
        if (stack.isEmpty()) {
            EasyToolsExpanded.LOGGER.warn("Guide book: no item for \"{}\"", name);
        }
        return stack;
    }

    private ItemStack find(String name, EteMaterial current) {
        if (name.startsWith("#")) {
            return this.fromTag(TagKey.create(Registries.ITEM, Identifier.parse(name.substring(1))));
        }
        if (current != null && name.equals("head")) {
            return this.fromTag(current.headIngredient());
        }
        if (current != null && name.equals("rod")) {
            return current.rodIngredients().stream().map(this::fromTag).filter(s -> !s.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
        }
        String[] words = name.split(":", 3);
        if (words[0].equals("gem") && words.length == 3) {
            for (GemType type : GemType.values()) {
                int tier = Integer.parseInt(words[2]);
                if (type.id().equals(words[1]) && tier >= 1 && tier <= GemType.MAX_TIER) {
                    return new ItemStack(ModItems.gem(new Gem(type, tier)));
                }
            }
            return ItemStack.EMPTY;
        }
        EteMaterial material = words.length == 3 ? EteMaterial.byId(words[2]).orElse(null) : current;
        switch (words[0]) {
            case "tool" -> {
                for (ToolType type : ToolType.values()) {
                    if (type.id().equals(words[1]) && material != null) {
                        EteMaterial rod = EteMaterial.byId(EteMaterial.WOOD_ID).orElse(material);
                        return ToolBuilder.buildTool(type, material, rod, this.registries);
                    }
                }
                return ItemStack.EMPTY;
            }
            case "part" -> {
                for (PartType type : PartType.values()) {
                    if (type.id().equals(words[1]) && material != null) {
                        return ToolBuilder.buildPart(type, material, 1);
                    }
                }
                return ItemStack.EMPTY;
            }
            case "armor" -> {
                for (ArmorPiece piece : ArmorPiece.values()) {
                    if (piece.id().equals(words[1]) && material != null && ArmorStats.hasArmor(material)) {
                        return ToolBuilder.buildArmor(piece, material, this.registries);
                    }
                }
                return ItemStack.EMPTY;
            }
            default -> {
                ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.parse(name));
                return this.registries.lookupOrThrow(Registries.ITEM).get(key).map(ItemStack::new).orElse(ItemStack.EMPTY);
            }
        }
    }

    /** One item of a tag: vanilla's or ETE's own if it has one, so big packs still show the familiar item. */
    ItemStack fromTag(TagKey<Item> tag) {
        Optional<ItemStack> best = this.registries.lookupOrThrow(Registries.ITEM).get(tag).flatMap(items -> items.stream()
                .min(java.util.Comparator.comparingInt(holder -> holder.unwrapKey()
                        .map(key -> switch (key.identifier().getNamespace()) {
                            case "minecraft" -> 0;
                            case EasyToolsExpanded.MODID -> 1;
                            default -> 2;
                        }).orElse(3)))
                .map(holder -> new ItemStack(holder.value())));
        return best.orElse(ItemStack.EMPTY);
    }
}
