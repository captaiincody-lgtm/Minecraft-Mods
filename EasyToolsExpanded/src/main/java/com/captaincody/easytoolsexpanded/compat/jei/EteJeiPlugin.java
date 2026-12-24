package com.captaincody.easytoolsexpanded.compat.jei;

import java.util.ArrayList;
import java.util.List;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.registry.ModItems;
import com.captaincody.easytoolsexpanded.tool.ArmorPiece;
import com.captaincody.easytoolsexpanded.tool.ArmorStats;
import com.captaincody.easytoolsexpanded.tool.EteMaterial;
import com.captaincody.easytoolsexpanded.tool.PartType;
import com.captaincody.easytoolsexpanded.tool.Plating;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;
import com.captaincody.easytoolsexpanded.tool.ToolType;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;

/**
 * JEI support: every Tool Bench recipe is browsable. Two categories:
 * <ul>
 *   <li>Parts &amp; armor: the 3x3 grid shapes and what they make, in every material.</li>
 *   <li>Assembly: head + rod = tool. The rod cycles through every material, and the result follows it.</li>
 * </ul>
 * The Tool Bench is the catalyst for both, and has an info page explaining the bank and repairs.
 * This class is only loaded when JEI is installed.
 */
@JeiPlugin
public class EteJeiPlugin implements IModPlugin {
    public static final IRecipeType<PartDisplay> PARTS = IRecipeType.create(EasyToolsExpanded.MODID, "parts", PartDisplay.class);
    public static final IRecipeType<AssemblyDisplay> ASSEMBLY = IRecipeType.create(EasyToolsExpanded.MODID, "assembly", AssemblyDisplay.class);

    /** Grid shapes, top row first ('X' = material). Shapes that can sit anywhere are shown in one spot. */
    private record Shape(String[] rows, PartType part, ArmorPiece armor) {}

    private static final List<Shape> SHAPES = List.of(
            new Shape(new String[] {"XXX", "...", "..."}, PartType.PICKAXE_HEAD, null),
            new Shape(new String[] {"XX.", "X..", "..."}, PartType.AXE_HEAD, null),
            new Shape(new String[] {"...", ".X.", "..."}, PartType.SHOVEL_HEAD, null),
            new Shape(new String[] {".X.", ".X.", "..."}, PartType.SWORD_BLADE, null),
            new Shape(new String[] {"XX.", "...", "..."}, PartType.HOE_HEAD, null),
            new Shape(new String[] {".X.", "XXX", "X.X"}, PartType.DRILL_HEAD, null),
            new Shape(new String[] {".X.", ".X.", ".X."}, PartType.LONGSWORD_BLADE, null),
            new Shape(new String[] {"..X", ".X.", "X.."}, PartType.RAPIER_BLADE, null),
            new Shape(new String[] {".X.", "X..", "..."}, PartType.DAGGER_BLADE, null),
            new Shape(new String[] {"XX.", "XX.", "XX."}, PartType.CLAYMORE_BLADE, null),
            new Shape(new String[] {".X.", "XXX", "..."}, PartType.POLEARM_HEAD, null),
            new Shape(new String[] {".X.", "X..", ".X."}, PartType.BOW_HANDLE, null),
            new Shape(new String[] {"X.X", ".X.", ".X."}, PartType.SLINGSHOT_FRAME, null),
            new Shape(new String[] {".X.", "X.X", "..."}, PartType.PEBBLE, null),
            new Shape(new String[] {"...", ".X.", ".X."}, PartType.ROD, null),
            new Shape(new String[] {"XX.", "XX.", "..."}, PartType.PLATE, null),
            new Shape(new String[] {"XXX", "X.X", "..."}, null, ArmorPiece.HELMET),
            new Shape(new String[] {"X.X", "XXX", "XXX"}, null, ArmorPiece.CHESTPLATE),
            new Shape(new String[] {"XXX", "X.X", "X.X"}, null, ArmorPiece.LEGGINGS),
            new Shape(new String[] {"...", "X.X", "X.X"}, null, ArmorPiece.BOOTS));

    @Override
    public Identifier getPluginUid() {
        return EasyToolsExpanded.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new PartsCategory(gui), new AssemblyCategory(gui));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        HolderLookup.Provider registries = minecraft.level.registryAccess();
        HolderGetter<Item> items = registries.lookupOrThrow(Registries.ITEM);

        registration.addRecipes(PARTS, partRecipes(items, registries));
        registration.addRecipes(ASSEMBLY, assemblyRecipes(registries));
        registration.addItemStackInfo(new ItemStack(ModItems.WORKBENCH.get()),
                Component.translatable("jei.easytoolsexpanded.bench_info"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(PARTS, ModItems.WORKBENCH.get());
        registration.addCraftingStation(ASSEMBLY, ModItems.WORKBENCH.get());
    }

    // ---------------------------------------------------------------- recipe lists

    private static List<PartDisplay> partRecipes(HolderGetter<Item> items, HolderLookup.Provider registries) {
        List<PartDisplay> recipes = new ArrayList<>();
        for (EteMaterial material : EteMaterial.all()) {
            List<ItemStack> headInputs = stacksFor(items, List.of(material.headIngredient()));
            List<ItemStack> rodInputs = stacksFor(items, material.rodIngredients());
            for (Shape shape : SHAPES) {
                List<ItemStack> inputs = shape.part() == PartType.ROD ? rodInputs : headInputs;
                if (inputs.isEmpty()) {
                    continue;
                }
                ItemStack output;
                if (shape.armor() != null) {
                    if (!ArmorStats.hasArmor(material)) {
                        continue;
                    }
                    output = ToolBuilder.buildArmor(shape.armor(), material, registries);
                } else {
                    output = ToolBuilder.buildPart(shape.part(), material, shape.part().craftCount());
                }
                List<List<ItemStack>> cells = new ArrayList<>();
                for (String row : shape.rows()) {
                    for (char c : row.toCharArray()) {
                        cells.add(c == 'X' ? inputs : List.of());
                    }
                }
                recipes.add(new PartDisplay(cells, output));
            }
            // Arrows: any material on a stick and a feather.
            if (!headInputs.isEmpty()) {
                List<List<ItemStack>> arrowCells = List.of(
                        List.of(), headInputs, List.of(),
                        List.of(), stacksFor(items, List.of(Tags.Items.RODS_WOODEN)), List.of(),
                        List.of(), stacksFor(items, List.of(Tags.Items.FEATHERS)), List.of());
                recipes.add(new PartDisplay(arrowCells, ToolBuilder.buildPart(PartType.ARROW, material, PartType.ARROW.craftCount())));
            }
            // Combi-Tool head: all 4 basic heads of the same material.
            List<List<ItemStack>> combiCells = List.of(
                    List.of(ToolBuilder.buildPart(PartType.PICKAXE_HEAD, material, 1)),
                    List.of(ToolBuilder.buildPart(PartType.AXE_HEAD, material, 1)),
                    List.of(),
                    List.of(ToolBuilder.buildPart(PartType.SHOVEL_HEAD, material, 1)),
                    List.of(ToolBuilder.buildPart(PartType.HOE_HEAD, material, 1)),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of());
            recipes.add(new PartDisplay(combiCells, ToolBuilder.buildPart(PartType.COMBI_HEAD, material, 1)));
        }
        return recipes;
    }

    private static List<AssemblyDisplay> assemblyRecipes(HolderLookup.Provider registries) {
        List<AssemblyDisplay> recipes = new ArrayList<>();
        for (ToolType tool : ToolType.values()) {
            PartType headPart = headFor(tool);
            for (EteMaterial head : EteMaterial.all()) {
                if (tool.isRanged()) {
                    recipes.add(new AssemblyDisplay(ToolBuilder.buildPart(headPart, head, 1),
                            List.of(new ItemStack(Items.STRING)), List.of(ToolBuilder.buildTool(tool, head, head, registries))));
                    continue;
                }
                List<ItemStack> rods = new ArrayList<>();
                List<ItemStack> results = new ArrayList<>();
                for (EteMaterial rod : EteMaterial.all()) {
                    rods.add(ToolBuilder.buildPart(PartType.ROD, rod, 1));
                    results.add(ToolBuilder.buildTool(tool, head, rod, registries));
                }
                recipes.add(new AssemblyDisplay(ToolBuilder.buildPart(headPart, head, 1), rods, results));
            }
        }
        // Armor + plate: shown on vanilla iron armor, but any armor works.
        for (ItemStack armor : List.of(new ItemStack(Items.IRON_HELMET), new ItemStack(Items.IRON_CHESTPLATE),
                new ItemStack(Items.IRON_LEGGINGS), new ItemStack(Items.IRON_BOOTS))) {
            List<ItemStack> plates = new ArrayList<>();
            List<ItemStack> results = new ArrayList<>();
            for (EteMaterial plate : EteMaterial.all()) {
                plates.add(ToolBuilder.buildPart(PartType.PLATE, plate, 1));
                results.add(Plating.plated(armor, plate, registries));
            }
            recipes.add(new AssemblyDisplay(armor, plates, results));
        }
        return recipes;
    }

    private static PartType headFor(ToolType tool) {
        // (Plates and ammo have no tool, so they never match here.)
        for (PartType part : PartType.values()) {
            if (part.tool() == tool) {
                return part;
            }
        }
        throw new IllegalStateException("No head part for " + tool);
    }

    /** Every item in any of the given tags (empty if none of them has items). */
    private static List<ItemStack> stacksFor(HolderGetter<Item> items, List<TagKey<Item>> tags) {
        List<ItemStack> stacks = new ArrayList<>();
        for (TagKey<Item> tag : tags) {
            items.get(tag).ifPresent(set -> set.forEach(holder -> stacks.add(new ItemStack(holder.value()))));
        }
        return stacks;
    }
}
