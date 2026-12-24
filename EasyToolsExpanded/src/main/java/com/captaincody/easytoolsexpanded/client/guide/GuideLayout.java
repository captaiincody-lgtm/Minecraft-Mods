package com.captaincody.easytoolsexpanded.client.guide;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.block.WorkbenchBlockEntity;
import com.captaincody.easytoolsexpanded.client.guide.GuideElement.Variant;
import com.captaincody.easytoolsexpanded.registry.ModItems;
import com.captaincody.easytoolsexpanded.tool.EteMaterial;
import com.captaincody.easytoolsexpanded.tool.Gem;
import com.captaincody.easytoolsexpanded.tool.GemType;
import com.captaincody.easytoolsexpanded.tool.Leveling;
import com.captaincody.easytoolsexpanded.tool.PartRecipes;
import com.captaincody.easytoolsexpanded.tool.ToolType;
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
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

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

    /** Every {@code assets/easytoolsexpanded/guide/<language>/<chapter>.json}; English fills in for missing ones. */
    private List<Chapter> loadChapters(ResourceManager resources, String language) {
        Map<String, Chapter> chapters = new TreeMap<>();
        for (String folder : List.of(DEFAULT_LANGUAGE, language)) {
            String prefix = FOLDER + "/" + folder;
            for (Map.Entry<Identifier, Resource> file : resources.listResources(prefix, id -> id.getPath().endsWith(".json")).entrySet()) {
                if (!file.getKey().getNamespace().equals(EasyToolsExpanded.MODID)) {
                    continue;
                }
                try (Reader reader = file.getValue().openAsReader()) {
                    JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                    chapters.put(file.getKey().getPath().substring(prefix.length()), new Chapter(json.get("order").getAsInt(),
                            json.get("title").getAsString(), this.items.get(json.get("icon").getAsString()), json.getAsJsonArray("content")));
                } catch (Exception e) {
                    EasyToolsExpanded.LOGGER.error("Guide book: can't read {}", file.getKey(), e);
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
                    EasyToolsExpanded.LOGGER.error("Guide book: bad block in \"{}\": {}", chapter.title(), block, e);
                }
            }
        }
        this.addFrontPages(chapters, starts);
        return new Book(this.pages, starts);
    }

    private void addFrontPages(List<Chapter> chapters, List<Integer> starts) {
        List<GuideElement> intro = this.pages.get(0);
        intro.add(new GuideElement.Heading(Component.translatable("itemGroup.easytoolsexpanded"),
                new ItemStack(ModItems.GUIDE_BOOK.get())));
        intro.addAll(this.wrap(GuideText.tr("intro"), 0));
        List<GuideElement> contents = this.pages.get(1);
        contents.add(new GuideElement.Heading(GuideText.tr("contents"), ItemStack.EMPTY));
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
            case "recipe" -> this.addTogether(this.recipe(block, null));
            case "tool" -> this.addTogether(this.tool(block));
            case "materials" -> this.addMaterials(block.getAsJsonObject("sources"));
            case "gems" -> this.addGems(block.getAsJsonObject("from"), block.has("armor") && block.get("armor").getAsBoolean());
            case "gem_slots" -> this.addTogether(this.gemSlots());
            case "bench_tiers" -> this.addTogether(this.benchTiers());
            case "page_break" -> this.newPage();
            default -> throw new IllegalArgumentException("Unknown block type");
        }
    }

    private List<GuideElement> wrap(Component text, int indent) {
        List<GuideElement> lines = new ArrayList<>();
        for (FormattedCharSequence line : this.font.split(text, PAGE_WIDTH - indent)) {
            lines.add(new GuideElement.Line(line, indent));
        }
        return lines;
    }

    private List<GuideElement> bullet(Component text) {
        List<GuideElement> lines = new ArrayList<>();
        for (FormattedCharSequence line : this.font.split(text, PAGE_WIDTH - LIST_INDENT)) {
            lines.add(lines.isEmpty() ? new GuideElement.Bullet(line, LIST_INDENT) : new GuideElement.Line(line, LIST_INDENT));
        }
        lines.add(new GuideElement.Gap(2));
        return lines;
    }

    private GuideElement itemLine(ItemStack icon, Component text) {
        return new GuideElement.ItemLine(icon, this.font.split(text, PAGE_WIDTH - ICON_INDENT));
    }

    /** A tool or weapon: name, recipe for its head with live stats, and a few words. */
    private List<GuideElement> tool(JsonObject block) {
        String id = block.get("tool").getAsString();
        ToolType tool = null;
        for (ToolType type : ToolType.values()) {
            if (type.id().equals(id)) {
                tool = type;
            }
        }
        if (tool == null) {
            throw new IllegalArgumentException("No tool called " + id);
        }
        List<GuideElement> elements = new ArrayList<>();
        elements.add(new GuideElement.Gap(3));
        elements.add(new GuideElement.Heading(Component.translatable("item.easytoolsexpanded." + id),
                this.items.get("tool:" + id + ":" + EteMaterial.IRON_ID)));
        elements.addAll(this.recipe(block, tool));
        return elements;
    }

    // ---------------------------------------------------------------- recipes

    /**
     * A recipe from its rows. With a "result" it is a crafting table recipe. Without one it is a Tool Bench recipe: it
     * cycles through every material, and the result comes from {@link PartRecipes}, so a shape the bench doesn't accept
     * can't end up in the book.
     */
    private List<GuideElement> recipe(JsonObject block, ToolType stats) {
        List<Variant> variants = new ArrayList<>();
        if (block.has("result")) {
            variants.add(new Variant(this.cells(block, null), this.items.get(block.get("result").getAsString()), List.of()));
        } else {
            for (EteMaterial material : EteMaterial.all()) {
                List<ItemStack> cells = this.cells(block, material);
                SimpleContainer grid = new SimpleContainer(9);
                for (int i = 0; i < 9; i++) {
                    grid.setItem(i, cells.get(i).copy());
                }
                ItemStack result = PartRecipes.match(grid, this.items.registries());
                if (!result.isEmpty()) {
                    variants.add(new Variant(cells, result, stats == null ? List.of(material.displayName()) : GuideText.toolStats(stats, material)));
                }
            }
        }
        if (variants.isEmpty()) {
            throw new IllegalArgumentException("The Tool Bench makes nothing from this shape");
        }
        List<GuideElement> elements = new ArrayList<>();
        elements.add(new GuideElement.Recipe(variants));
        if (block.has("text")) {
            elements.addAll(this.wrap(GuideValues.text(block.get("text").getAsString()), 0));
        }
        elements.add(new GuideElement.Gap(5));
        return elements;
    }

    /** The nine cells. "X" is the material itself unless "key" says otherwise; "." and " " are empty. */
    private List<ItemStack> cells(JsonObject block, EteMaterial material) {
        JsonObject key = block.has("key") ? block.getAsJsonObject("key") : new JsonObject();
        JsonArray rows = block.getAsJsonArray("rows");
        List<ItemStack> cells = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            String row = i / 3 < rows.size() ? rows.get(i / 3).getAsString() : "";
            char c = i % 3 < row.length() ? row.charAt(i % 3) : '.';
            if (c == '.' || c == ' ') {
                cells.add(ItemStack.EMPTY);
            } else {
                JsonElement name = key.get(String.valueOf(c));
                cells.add(this.items.get(name == null ? "head" : name.getAsString(), material));
            }
        }
        return cells;
    }

    // ---------------------------------------------------------------- pages made from the mod's data

    /** One entry per material, packs' own included. "sources" says where each comes from. */
    private void addMaterials(JsonObject sources) {
        for (EteMaterial material : EteMaterial.all()) {
            ItemStack icon = this.items.fromTag(material.headIngredient());
            Component title = material.tier() == 0 ? material.displayName()
                    : GuideText.tr("material.title", material.displayName(), material.tier());
            List<GuideElement> elements = new ArrayList<>();
            elements.add(new GuideElement.Gap(3));
            elements.add(new GuideElement.Heading(title, icon));
            if (sources.has(material.id())) {
                elements.addAll(this.wrap(GuideValues.text(sources.get(material.id()).getAsString()), 0));
                elements.add(new GuideElement.Gap(3));
            }
            for (Component line : GuideText.materialStats(material)) {
                elements.addAll(this.bullet(line));
            }
            this.addTogether(elements);
        }
    }

    /** One entry per type of gem: those that fit tools, or the ones only for armor. "from" says what each is crafted from. */
    private void addGems(JsonObject from, boolean armorOnly) {
        for (GemType type : GemType.values()) {
            if ((type.home() == GemType.Home.ARMOR) != armorOnly) {
                continue;
            }
            List<GuideElement> elements = new ArrayList<>();
            elements.add(new GuideElement.Gap(3));
            String fallback = Character.toUpperCase(type.id().charAt(0)) + type.id().substring(1).replace('_', ' ');
            elements.add(new GuideElement.Heading(Component.translatableWithFallback("guide.easytoolsexpanded.gem." + type.id(), fallback),
                    new ItemStack(ModItems.gem(new Gem(type, 1)))));
            if (from.has(type.id())) {
                ItemStack material = this.items.get(from.get(type.id()).getAsString());
                elements.add(this.itemLine(material, GuideText.tr("gem.from", material.getHoverName())));
            }
            for (int tier = 1; tier <= type.maxTier(); tier++) {
                elements.addAll(this.wrap(GuideText.tr("gem.tier", GuideText.roman(tier), type.effect(tier)), 0));
            }
            elements.add(new GuideElement.Gap(4));
            this.addTogether(elements);
        }
    }

    private List<GuideElement> gemSlots() {
        List<GuideElement> rows = new ArrayList<>();
        rows.add(row(true, GuideText.tr("table.level"), GuideText.tr("table.slots"), GuideText.tr("table.xp")));
        for (int slot = 0; slot < Leveling.MAX_SLOTS; slot++) {
            int level = Leveling.unlockLevel(slot);
            rows.add(row(false, number(level), number(slot + 1), number(Leveling.xpAt(level))));
        }
        rows.add(new GuideElement.Gap(5));
        return rows;
    }

    private List<GuideElement> benchTiers() {
        List<GuideElement> rows = new ArrayList<>();
        rows.add(row(true, GuideText.tr("table.tier"), GuideText.tr("table.holds"), GuideText.tr("table.cost")));
        Component cost = Component.literal("-");
        for (int tier = 0;; tier++) {
            rows.add(row(false, number(tier), number(WorkbenchBlockEntity.BASE_CAPACITY << tier), cost));
            WorkbenchBlockEntity.UpgradeCost next = WorkbenchBlockEntity.upgradeCost(tier);
            if (next == null) {
                break;
            }
            cost = next.material().displayName();
        }
        rows.add(new GuideElement.Gap(5));
        return rows;
    }

    private static GuideElement row(boolean header, Component... cells) {
        return new GuideElement.Row(List.of(cells), header);
    }

    private static Component number(int value) {
        return Component.literal(GuideValues.number(value));
    }
}
