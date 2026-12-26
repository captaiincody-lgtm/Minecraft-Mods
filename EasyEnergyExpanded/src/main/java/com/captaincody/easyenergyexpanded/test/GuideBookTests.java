package com.captaincody.easyenergyexpanded.test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.captaincody.easyenergyexpanded.EasyEnergyExpanded;
import com.captaincody.easyenergyexpanded.client.guide.GuideItems;
import com.captaincody.easyenergyexpanded.client.guide.GuideValues;
import com.captaincody.easyenergyexpanded.registry.ModItems;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.fml.ModList;

/** Checks the guide book against the game: every recipe in it works, and every item and number in it exists. */
final class GuideBookTests {
    /** A new chapter goes in here too. */
    private static final List<String> CHAPTERS = List.of("getting_started", "water", "heat", "casing", "stars", "ports", "crystals", "crystal_sizes", "moving_power", "good_to_know");

    static void check(GameTestHelper test) {
        GuideItems items = new GuideItems(test.getLevel().registryAccess());
        for (String name : CHAPTERS) {
            JsonObject chapter = read(test, name);
            test.assertFalse(items.get(chapter.get("icon").getAsString()).isEmpty(), name + ": no such icon");
            for (JsonElement element : chapter.getAsJsonArray("content")) {
                checkNumbers(test, name, element);
                if (element.isJsonObject()) {
                    checkBlock(test, items, name, element.getAsJsonObject());
                }
            }
        }
        test.succeed();
    }

    private static JsonObject read(GameTestHelper test, String name) {
        try (InputStream file = EasyEnergyExpanded.class.getResourceAsStream("/assets/easyenergyexpanded/guide/en_us/" + name + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            throw new IllegalStateException("Can't read chapter " + name, e);
        }
    }

    private static void checkNumbers(GameTestHelper test, String chapter, JsonElement element) {
        if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(part -> checkNumbers(test, chapter, part));
        } else if (element.isJsonObject()) {
            element.getAsJsonObject().asMap().values().forEach(part -> checkNumbers(test, chapter, part));
        } else if (element.getAsJsonPrimitive().isString()) {
            String text = GuideValues.fill(element.getAsString());
            test.assertFalse(text.contains("{"), chapter + ": unknown number in " + text);
        }
    }

    private static void checkBlock(GameTestHelper test, GuideItems items, String chapter, JsonObject block) {
        if (block.has("requires") && !ModList.get().isLoaded(block.get("requires").getAsString())) {
            return;
        }
        for (String key : List.of("item", "icon")) {
            test.assertTrue(!block.has(key) || !items.get(block.get(key).getAsString()).isEmpty(), chapter + ": no such item in " + block);
        }
        switch (block.get("type").getAsString()) {
            case "recipe" -> {
                ItemStack made = craft(test, items.cells(block));
                test.assertTrue(made.is(items.get(block.get("result").getAsString()).getItem()), chapter + ": makes " + made + ", not " + block.get("result"));
            }
            case "crystals" -> block.getAsJsonObject("from").entrySet().forEach(from -> {
                int tier = Integer.parseInt(from.getKey());
                List<ItemStack> grid = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
                grid.set(4, new ItemStack(ModItems.CRYSTALS.get(tier - 2).get()));
                for (int slot = 1; slot < 9; slot += 2) {
                    grid.set(slot, items.get(from.getValue().getAsString()));
                }
                test.assertTrue(craft(test, grid).is(ModItems.CRYSTALS.get(tier - 1).get()), chapter + ": wrong material for crystal " + tier);
            });
            default -> {}
        }
    }

    private static ItemStack craft(GameTestHelper test, List<ItemStack> grid) {
        CraftingInput input = CraftingInput.of(3, 3, grid);
        return test.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, test.getLevel())
                .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    private GuideBookTests() {}
}
