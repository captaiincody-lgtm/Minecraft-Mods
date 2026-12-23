package com.captaincody.easytoolsexpanded.tool;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.Tags;

/**
 * Part recipes for the Workbench's 3x3 grid. Shapes copy the vanilla tool recipes, minus the sticks:
 * <pre>
 *   Pickaxe head   XXX      (any row)
 *   Axe head       XX       (or mirrored; anywhere in the grid)
 *                  X.
 *   Shovel head    X        (one item, anywhere)
 *   Hoe head       XX       (two side by side, anywhere)
 *   Armor plate    XX       (a 2x2 square, anywhere)
 *                  XX
 *   Sword blade    X        (top and middle row of a column)
 *                  X
 *   Longsword      X        (a full column)
 *                  X
 *                  X
 *   Rapier         ..X      (a diagonal of three, either way)
 *                  .X.
 *                  X..
 *   Dagger         .X       (a diagonal of two, either way)
 *                  X.
 *   Claymore       XX       (two full columns)
 *                  XX
 *                  XX
 *   Polearm head   .X.      (anywhere)
 *                  XXX
 *   Bow handle     .X       (the vanilla bow without its string, either way round)
 *                  X.
 *                  .X
 *   Slingshot      X.X
 *                  .X.
 *                  .X.
 *   Pebbles        .X.      (a small pile, anywhere; makes 24)
 *                  X.X
 *   Arrows         X        (the vanilla arrow, with any material as the head; makes 8)
 *                  stick
 *                  feather
 *   Rod            .        (middle and bottom row of a column)
 *                  X
 *                  X
 * </pre>
 * Armor uses the vanilla armor shapes (helmet XXX/X.X, chestplate X.X/XXX/XXX, leggings XXX/X.X/X.X,
 * boots X.X/X.X) and comes out finished, from copper up.
 * Every filled cell must be the same material (apart from an arrow's stick and feather). Each craft uses one item per filled cell.
 */
public final class PartRecipes {
    private static final Set<Cell> PICKAXE_SHAPE = Set.of(new Cell(0, 0), new Cell(0, 1), new Cell(0, 2));
    private static final Set<Cell> AXE_SHAPE = Set.of(new Cell(0, 0), new Cell(0, 1), new Cell(1, 0));
    private static final Set<Cell> AXE_SHAPE_MIRRORED = Set.of(new Cell(0, 0), new Cell(0, 1), new Cell(1, 1));
    private static final Set<Cell> HOE_SHAPE = Set.of(new Cell(0, 0), new Cell(0, 1));
    private static final Set<Cell> PLATE_SHAPE = Set.of(new Cell(0, 0), new Cell(0, 1), new Cell(1, 0), new Cell(1, 1));
    private static final Set<Cell> DRILL_SHAPE = Set.of(new Cell(0, 1), new Cell(1, 0), new Cell(1, 1), new Cell(1, 2),
            new Cell(2, 0), new Cell(2, 2));
    private static final Set<Cell> LONGSWORD_SHAPE = Set.of(new Cell(0, 0), new Cell(1, 0), new Cell(2, 0));
    private static final Set<Cell> RAPIER_SHAPE = Set.of(new Cell(0, 2), new Cell(1, 1), new Cell(2, 0));
    private static final Set<Cell> RAPIER_SHAPE_MIRRORED = Set.of(new Cell(0, 0), new Cell(1, 1), new Cell(2, 2));
    private static final Set<Cell> DAGGER_SHAPE = Set.of(new Cell(0, 1), new Cell(1, 0));
    private static final Set<Cell> DAGGER_SHAPE_MIRRORED = Set.of(new Cell(0, 0), new Cell(1, 1));
    private static final Set<Cell> CLAYMORE_SHAPE = Set.of(new Cell(0, 0), new Cell(0, 1), new Cell(1, 0), new Cell(1, 1),
            new Cell(2, 0), new Cell(2, 1));
    private static final Set<Cell> POLEARM_SHAPE = Set.of(new Cell(0, 1), new Cell(1, 0), new Cell(1, 1), new Cell(1, 2));
    private static final Set<Cell> BOW_SHAPE = Set.of(new Cell(0, 1), new Cell(1, 0), new Cell(2, 1));
    private static final Set<Cell> BOW_SHAPE_MIRRORED = Set.of(new Cell(0, 0), new Cell(1, 1), new Cell(2, 0));
    private static final Set<Cell> SLINGSHOT_SHAPE = Set.of(new Cell(0, 0), new Cell(0, 2), new Cell(1, 1), new Cell(2, 1));
    /** Weapon heads by shape (none of them overlaps a tool, plate or armor shape). */
    private static final Map<Set<Cell>, PartType> WEAPON_SHAPES = Map.of(
            LONGSWORD_SHAPE, PartType.LONGSWORD_BLADE,
            RAPIER_SHAPE, PartType.RAPIER_BLADE,
            RAPIER_SHAPE_MIRRORED, PartType.RAPIER_BLADE,
            DAGGER_SHAPE, PartType.DAGGER_BLADE,
            DAGGER_SHAPE_MIRRORED, PartType.DAGGER_BLADE,
            CLAYMORE_SHAPE, PartType.CLAYMORE_BLADE,
            POLEARM_SHAPE, PartType.POLEARM_HEAD,
            BOW_SHAPE, PartType.BOW_HANDLE,
            BOW_SHAPE_MIRRORED, PartType.BOW_HANDLE,
            SLINGSHOT_SHAPE, PartType.SLINGSHOT_FRAME);
    private static final Set<Cell> PEBBLE_SHAPE = Set.of(new Cell(0, 1), new Cell(1, 0), new Cell(1, 2));
    private static final Set<Cell> HELMET_SHAPE = Set.of(new Cell(0, 0), new Cell(0, 1), new Cell(0, 2), new Cell(1, 0), new Cell(1, 2));
    private static final Set<Cell> CHESTPLATE_SHAPE = Set.of(new Cell(0, 0), new Cell(0, 2), new Cell(1, 0), new Cell(1, 1),
            new Cell(1, 2), new Cell(2, 0), new Cell(2, 1), new Cell(2, 2));
    private static final Set<Cell> LEGGINGS_SHAPE = Set.of(new Cell(0, 0), new Cell(0, 1), new Cell(0, 2), new Cell(1, 0),
            new Cell(1, 2), new Cell(2, 0), new Cell(2, 2));
    private static final Set<Cell> BOOTS_SHAPE = Set.of(new Cell(0, 0), new Cell(0, 2), new Cell(1, 0), new Cell(1, 2));
    private static final Set<PartType> COMBI_PARTS = Set.of(PartType.PICKAXE_HEAD, PartType.AXE_HEAD, PartType.SHOVEL_HEAD, PartType.HOE_HEAD);

    private record Cell(int row, int col) {}

    private PartRecipes() {}

    /** The part or armor piece the grid makes, or {@link ItemStack#EMPTY}. The grid container must have 9 slots. */
    public static ItemStack match(Container grid, HolderLookup.Provider registries) {
        List<Cell> cells = new ArrayList<>();
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            ItemStack stack = grid.getItem(i);
            if (!stack.isEmpty()) {
                cells.add(new Cell(i / 3, i % 3));
                stacks.add(stack);
            }
        }
        if (cells.isEmpty()) {
            return ItemStack.EMPTY;
        }

        // Combi-Tool head: all 4 basic heads (pickaxe, axe, shovel, hoe) of the same material, anywhere in the grid.
        if (stacks.size() == 4) {
            Set<PartType> foundParts = new HashSet<>();
            EteMaterial shared = null;
            boolean sameMaterial = true;
            for (ItemStack s : stacks) {
                PartType pt = PartType.of(s);
                EteMaterial mat = ToolBuilder.materialOf(s).orElse(null);
                if (pt == null || mat == null) {
                    sameMaterial = false;
                    break;
                }
                if (shared == null) {
                    shared = mat;
                } else if (!shared.equals(mat)) {
                    sameMaterial = false;
                    break;
                }
                foundParts.add(pt);
            }
            if (sameMaterial && shared != null && foundParts.equals(COMBI_PARTS)) {
                return ToolBuilder.buildPart(PartType.COMBI_HEAD, shared, 1);
            }
        }

        // Arrows: material, stick and feather down one column. (The stacks are in reading order, so top to bottom.)
        if (normalise(cells).equals(LONGSWORD_SHAPE) && stacks.get(1).is(Tags.Items.RODS_WOODEN) && stacks.get(2).is(Tags.Items.FEATHERS)) {
            for (EteMaterial material : EteMaterial.all()) {
                if (material.isHeadIngredient(stacks.get(0))) {
                    return ToolBuilder.buildPart(PartType.ARROW, material, PartType.ARROW.craftCount());
                }
            }
            return ItemStack.EMPTY;
        }

        for (EteMaterial material : EteMaterial.all()) {
            // Rod: two items in the middle and bottom of one column.
            if (isColumn(cells, 1) && stacks.stream().allMatch(material::isRodIngredient)) {
                // Some inputs are generous: 2 planks make 2 wooden rods (2 sticks make 1).
                return ToolBuilder.buildPart(PartType.ROD, material, material.rodYield(stacks));
            }

            if (!stacks.stream().allMatch(material::isHeadIngredient)) {
                continue;
            }
            if (cells.size() == 1) {
                return ToolBuilder.buildPart(PartType.SHOVEL_HEAD, material, 1);
            }
            if (isColumn(cells, 0)) {
                return ToolBuilder.buildPart(PartType.SWORD_BLADE, material, 1);
            }
            Set<Cell> shape = normalise(cells);
            if (ArmorStats.hasArmor(material)) {
                ArmorPiece piece = shape.equals(HELMET_SHAPE) ? ArmorPiece.HELMET
                        : shape.equals(CHESTPLATE_SHAPE) ? ArmorPiece.CHESTPLATE
                        : shape.equals(LEGGINGS_SHAPE) ? ArmorPiece.LEGGINGS
                        : shape.equals(BOOTS_SHAPE) ? ArmorPiece.BOOTS : null;
                if (piece != null) {
                    return ToolBuilder.buildArmor(piece, material, registries);
                }
            }
            PartType weapon = WEAPON_SHAPES.get(shape);
            if (weapon != null) {
                return ToolBuilder.buildPart(weapon, material, 1);
            }
            if (shape.equals(PEBBLE_SHAPE)) {
                return ToolBuilder.buildPart(PartType.PEBBLE, material, PartType.PEBBLE.craftCount());
            }
            if (shape.equals(DRILL_SHAPE)) {
                return ToolBuilder.buildPart(PartType.DRILL_HEAD, material, 1);
            }
            if (shape.equals(PICKAXE_SHAPE)) {
                return ToolBuilder.buildPart(PartType.PICKAXE_HEAD, material, 1);
            }
            if (shape.equals(PLATE_SHAPE)) {
                return ToolBuilder.buildPart(PartType.PLATE, material, 1);
            }
            if (shape.equals(HOE_SHAPE)) {
                return ToolBuilder.buildPart(PartType.HOE_HEAD, material, 1);
            }
            if (shape.equals(AXE_SHAPE) || shape.equals(AXE_SHAPE_MIRRORED)) {
                return ToolBuilder.buildPart(PartType.AXE_HEAD, material, 1);
            }
        }
        return ItemStack.EMPTY;
    }

    /** Exactly two cells, stacked in one column, starting at {@code topRow}. */
    private static boolean isColumn(List<Cell> cells, int topRow) {
        if (cells.size() != 2) {
            return false;
        }
        Cell a = cells.get(0);
        Cell b = cells.get(1);
        return a.col() == b.col() && a.row() == topRow && b.row() == topRow + 1;
    }

    /** Shift the shape so its top-left corner is at (0, 0), so it can be placed anywhere. */
    private static Set<Cell> normalise(List<Cell> cells) {
        int minRow = cells.stream().mapToInt(Cell::row).min().orElse(0);
        int minCol = cells.stream().mapToInt(Cell::col).min().orElse(0);
        Set<Cell> shape = new HashSet<>();
        for (Cell cell : cells) {
            shape.add(new Cell(cell.row() - minRow, cell.col() - minCol));
        }
        return shape;
    }
}
