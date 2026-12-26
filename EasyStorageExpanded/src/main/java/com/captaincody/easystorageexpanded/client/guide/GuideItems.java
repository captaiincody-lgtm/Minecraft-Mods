package com.captaincody.easystorageexpanded.client.guide;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Turns the item names used in chapter files into stacks: {@code minecraft:bucket}, or {@code #c:ingots/iron} for one item of a tag. */
public final class GuideItems {
    private final HolderLookup.Provider registries;

    public GuideItems(HolderLookup.Provider registries) {
        this.registries = registries;
    }

    /** The named stack, or an empty one (with a line in the log) if there is no such thing. */
    public ItemStack get(String name) {
        ItemStack stack = name.startsWith("#") ? this.fromTag(TagKey.create(Registries.ITEM, Identifier.parse(name.substring(1))))
                : this.registries.lookupOrThrow(Registries.ITEM).get(ResourceKey.create(Registries.ITEM, Identifier.parse(name)))
                        .map(ItemStack::new).orElse(ItemStack.EMPTY);
        if (stack.isEmpty()) {
            EasyStorageExpanded.LOGGER.warn("Guide book: no item for \"{}\"", name);
        }
        return stack;
    }

    /** One item of a tag: vanilla's or this mod's own if it has one, so big packs still show the familiar item. */
    public ItemStack fromTag(TagKey<Item> tag) {
        Optional<ItemStack> best = this.registries.lookupOrThrow(Registries.ITEM).get(tag).flatMap(items -> items.stream()
                .min(Comparator.comparingInt(holder -> holder.unwrapKey()
                        .map(key -> switch (key.identifier().getNamespace()) {
                            case "minecraft" -> 0;
                            case EasyStorageExpanded.MODID -> 1;
                            default -> 2;
                        }).orElse(3)))
                .map(holder -> new ItemStack(holder.value())));
        return best.orElse(ItemStack.EMPTY);
    }

    /** The nine cells of a recipe block. Letters are looked up in its "key"; "." and " " are empty. */
    public List<ItemStack> cells(JsonObject block) {
        JsonObject key = block.getAsJsonObject("key");
        JsonArray rows = block.getAsJsonArray("rows");
        List<ItemStack> cells = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            String row = i / 3 < rows.size() ? rows.get(i / 3).getAsString() : "";
            char c = i % 3 < row.length() ? row.charAt(i % 3) : '.';
            if (c == '.' || c == ' ') {
                cells.add(ItemStack.EMPTY);
                continue;
            }
            JsonElement name = key.get(String.valueOf(c));
            if (name == null) {
                throw new IllegalArgumentException("No key for " + c);
            }
            cells.add(this.get(name.getAsString()));
        }
        return cells;
    }
}
