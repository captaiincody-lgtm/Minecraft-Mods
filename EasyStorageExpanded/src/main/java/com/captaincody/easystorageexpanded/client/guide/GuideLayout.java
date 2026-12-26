package com.captaincody.easystorageexpanded.client.guide;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.captaincody.easystorageexpanded.client.guide.GuideElement.Variant;
import com.captaincody.easystorageexpanded.registry.ModItems;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/**
 * Reads the chapter files and lays them out on pages. Text wraps and flows by itself, so chapters never say where a
 * page ends. The README describes the file format.
 */
final class GuideLayout {
    static final int PAGE_WIDTH = 130;
    static final int PAGE_HEIGHT = 168;
    static final int ICON_INDENT = 20;
    private static final int LIST_INDENT = 8;
    private static final String FOLDER = "guide";
    private static final String DEFAULT_LANGUAGE = "en_us";

    /** The laid out book. Page 0 is the introduction, page 1 the table of contents. */
    record Book(List<List<GuideElement>> pages, List<Integer> chapterPages) {}

    private record Chapter(int order, String title, ItemStack icon, JsonArray blocks) {}

    private final Font font;
    private final GuideItems items;
    private final List<List<GuideElement>> pages = new ArrayList<>();
    /** A heading waiting for the block under it, so that it never ends up alone at the bottom of a page. */
    private final List<GuideElement> heading = new ArrayList<>();
    private int used;

    private GuideLayout(Font font, HolderLookup.Provider registries) {
        this.font = font;
        this.items = new GuideItems(registries);
    }

    static Book build(Minecraft minecraft) {
        GuideLayout layout = new GuideLayout(minecraft.font, minecraft.level.registryAccess());
        return layout.layOut(layout.loadChapters(minecraft.getResourceManager(), minecraft.getLanguageManager().getSelected()));
    }

    // ---------------------------------------------------------------- reading

    /** Every {@code assets/easystorageexpanded/guide/<language>/<chapter>.json}; English fills in for missing ones. */
    private List<Chapter> loadChapters(ResourceManager resources, String language) {
        Map<String, Chapter> chapters = new TreeMap<>();
        for (String folder : List.of(DEFAULT_LANGUAGE, language)) {
            String prefix = FOLDER + "/" + folder;
            for (Map.Entry<Identifier, Resource> file : resources.listResources(prefix, id -> id.getPath().endsWith(".json")).entrySet()) {
                if (!file.getKey().getNamespace().equals(EasyStorageExpanded.MODID)) {
                    continue;
                }
                try (Reader reader = file.getValue().openAsReader()) {
                    JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                    chapters.put(file.getKey().getPath().substring(prefix.length()), new Chapter(json.get("order").getAsInt(),
                            json.get("title").getAsString(), this.items.get(json.get("icon").getAsString()), json.getAsJsonArray("content")));
                } catch (Exception e) {
                    EasyStorageExpanded.LOGGER.error("Guide book: can't read {}", file.getKey(), e);
                }
            }
        }
        return chapters.values().stream().sorted(Comparator.comparingInt(Chapter::order)).toList();
    }

    // ---------------------------------------------------------------- pages

    private Book layOut(List<Chapter> chapters) {
        this.newPage();
        this.newPage();
        List<Integer> starts = new ArrayList<>();
        for (Chapter chapter : chapters) {
            this.newPage();
            starts.add(this.pages.size() - 1);
            this.addTogether(List.of(new GuideElement.Heading(Component.literal(chapter.title()), chapter.icon())));
            for (JsonElement block : chapter.blocks()) {
                try {
                    this.addBlock(block);
                } catch (Exception e) {
                    EasyStorageExpanded.LOGGER.error("Guide book: bad block in \"{}\": {}", chapter.title(), block, e);
                }
            }
        }
        this.addFrontPages(chapters, starts);
        return new Book(this.pages, starts);
    }

    private void addFrontPages(List<Chapter> chapters, List<Integer> starts) {
        List<GuideElement> intro = this.pages.get(0);
        intro.add(new GuideElement.Heading(Component.translatable("item.easystorageexpanded.guide_book"),
                new ItemStack(ModItems.GUIDE_BOOK.get())));
        intro.addAll(this.wrap(GuideValues.tr("intro"), 0));
        List<GuideElement> contents = this.pages.get(1);
        contents.add(new GuideElement.Heading(GuideValues.tr("contents"), ItemStack.EMPTY));
        int rowHeight = Math.min(18, (PAGE_HEIGHT - 14) / Math.max(1, chapters.size()));
        for (int i = 0; i < chapters.size(); i++) {
            contents.add(new GuideElement.Contents(i, chapters.get(i).icon(), chapters.get(i).title(), starts.get(i) + 1, rowHeight));
        }
    }

    private void newPage() {
        this.pages.add(new ArrayList<>());
        this.used = 0;
    }

    private void add(GuideElement element) {
        boolean fits = this.used + element.height() <= PAGE_HEIGHT;
        if (element instanceof GuideElement.Gap && (this.used == 0 || !fits)) {
            return;
        }
        if (!fits) {
            this.newPage();
        }
        this.pages.getLast().add(element);
        this.used += element.height();
    }

    /** Add elements that belong on one page: they start a new one if they don't fit on this one (and run on if they're taller). */
    private void addTogether(List<GuideElement> block) {
        List<GuideElement> elements = new ArrayList<>(this.heading);
        this.heading.clear();
        elements.addAll(block);
        int height = elements.stream().mapToInt(GuideElement::height).sum();
        if (this.used > 0 && this.used + height > PAGE_HEIGHT) {
            this.newPage();
        }
        elements.forEach(this::add);
    }

    // ---------------------------------------------------------------- blocks

    private void addBlock(JsonElement element) {
        // A bare string is a paragraph.
        if (element.isJsonPrimitive()) {
            this.addTogether(this.wrap(GuideValues.text(element.getAsString()), 0));
            this.add(new GuideElement.Gap(5));
            return;
        }
        JsonObject block = element.getAsJsonObject();
        if (block.has("requires") && !ModList.get().isLoaded(block.get("requires").getAsString())) {
            return;
        }
        switch (block.get("type").getAsString()) {
            case "heading" -> {
                ItemStack icon = block.has("icon") ? this.items.get(block.get("icon").getAsString()) : ItemStack.EMPTY;
                this.heading.add(new GuideElement.Gap(3));
                this.heading.add(new GuideElement.Heading(GuideValues.text(block.get("text").getAsString()), icon));
            }
            case "list" -> {
                for (JsonElement entry : block.getAsJsonArray("entries")) {
                    this.addTogether(this.bullet(GuideValues.text(entry.getAsString())));
                }
                this.add(new GuideElement.Gap(5));
            }
            case "item" -> this.addTogether(List.of(this.itemLine(this.items.get(block.get("item").getAsString()),
                    GuideValues.text(block.get("text").getAsString())), new GuideElement.Gap(4)));
            case "recipe" -> this.addTogether(this.recipe(block));
            case "page_break" -> this.newPage();
            default -> {
                // The tables made from the mod's own numbers.
                for (List<GuideElement> part : GuideTables.build(block, this)) {
                    this.addTogether(part);
                }
            }
        }
    }

    List<GuideElement> wrap(Component text, int indent) {
        List<GuideElement> lines = new ArrayList<>();
        for (FormattedCharSequence line : this.font.split(text, PAGE_WIDTH - indent)) {
            lines.add(new GuideElement.Line(line, indent));
        }
        return lines;
    }

    List<GuideElement> bullet(Component text) {
        List<GuideElement> lines = new ArrayList<>();
        for (FormattedCharSequence line : this.font.split(text, PAGE_WIDTH - LIST_INDENT)) {
            lines.add(lines.isEmpty() ? new GuideElement.Bullet(line, LIST_INDENT) : new GuideElement.Line(line, LIST_INDENT));
        }
        lines.add(new GuideElement.Gap(2));
        return lines;
    }

    GuideItems items() {
        return this.items;
    }

    GuideElement itemLine(ItemStack icon, Component text) {
        return new GuideElement.ItemLine(icon, this.font.split(text, PAGE_WIDTH - ICON_INDENT));
    }

    // ---------------------------------------------------------------- recipes

    /** A crafting table recipe from its rows and "result". */
    private List<GuideElement> recipe(JsonObject block) {
        Variant variant = new Variant(this.items.cells(block), this.items.get(block.get("result").getAsString()), List.of());
        List<GuideElement> elements = new ArrayList<>();
        elements.add(new GuideElement.Recipe(List.of(variant)));
        if (block.has("text")) {
            elements.addAll(this.wrap(GuideValues.text(block.get("text").getAsString()), 0));
        }
        elements.add(new GuideElement.Gap(5));
        return elements;
    }
}
