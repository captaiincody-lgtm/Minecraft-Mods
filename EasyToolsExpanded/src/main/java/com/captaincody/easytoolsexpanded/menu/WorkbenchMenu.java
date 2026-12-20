package com.captaincody.easytoolsexpanded.menu;

import com.captaincody.easytoolsexpanded.registry.ModBlocks;
import com.captaincody.easytoolsexpanded.registry.ModMenus;
import com.captaincody.easytoolsexpanded.tool.EteMaterial;
import com.captaincody.easytoolsexpanded.tool.PartRecipes;
import com.captaincody.easytoolsexpanded.tool.PartType;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Workbench container.
 * <p>Craft tab: a 3x3 grid that makes parts, and an assembly area (head + rod) that makes tools.
 * <p>Repair tab: arrives with the material bank (milestone 3). While it is shown, the craft slots are hidden.
 *
 * <pre>
 * Slot indexes
 *   0-8    crafting grid
 *   9      part result
 *   10     head
 *   11     rod
 *   12     tool result
 *   13-39  player inventory
 *   40-48  hotbar
 * </pre>
 */
public class WorkbenchMenu extends AbstractContainerMenu {
    public static final int GRID_START = 0;
    public static final int PART_RESULT = 9;
    public static final int HEAD = 10;
    public static final int ROD = 11;
    public static final int TOOL_RESULT = 12;
    public static final int INV_START = 13;
    public static final int INV_END = 49;

    // Layout (pixels from the panel's top-left corner).
    public static final int GRID_X = 8;
    public static final int GRID_Y = 17;
    public static final int PART_RESULT_X = 80;
    public static final int PART_RESULT_Y = 35;
    public static final int HEAD_X = 116;
    public static final int HEAD_Y = 17;
    public static final int ROD_X = 116;
    public static final int ROD_Y = 53;
    public static final int TOOL_RESULT_X = 152;
    public static final int TOOL_RESULT_Y = 35;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 84;
    public static final int HOTBAR_Y = 142;

    private final ContainerLevelAccess access;
    private final Player player;
    private final SimpleContainer grid = new NotifyingContainer(9);
    private final SimpleContainer partResult = new SimpleContainer(1);
    private final SimpleContainer assembly = new NotifyingContainer(2);
    private final SimpleContainer toolResult = new SimpleContainer(1);

    /** Client-side only: whether the Craft tab is showing. Hidden slots can't be clicked. */
    private boolean craftTabVisible = true;

    /** Client-side constructor (the client has no level position to check). */
    public WorkbenchMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, ContainerLevelAccess.NULL);
    }

    public WorkbenchMenu(int containerId, Inventory playerInventory, ContainerLevelAccess access) {
        super(ModMenus.WORKBENCH.get(), containerId);
        this.access = access;
        this.player = playerInventory.player;

        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 3; ++col) {
                this.addSlot(new CraftTabSlot(this.grid, col + row * 3, GRID_X + col * 18, GRID_Y + row * 18));
            }
        }
        this.addSlot(new OutputSlot(this.partResult, 0, PART_RESULT_X, PART_RESULT_Y, this::consumeGrid));
        this.addSlot(new CraftTabSlot(this.assembly, 0, HEAD_X, HEAD_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                PartType part = PartType.of(stack);
                return part != null && part.isHead();
            }
        });
        this.addSlot(new CraftTabSlot(this.assembly, 1, ROD_X, ROD_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return PartType.of(stack) == PartType.ROD;
            }
        });
        this.addSlot(new OutputSlot(this.toolResult, 0, TOOL_RESULT_X, TOOL_RESULT_Y, this::consumeAssembly));

        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; ++col) {
            this.addSlot(new Slot(playerInventory, col, INVENTORY_X + col * 18, HOTBAR_Y));
        }
    }

    // ---------------------------------------------------------------- results

    @Override
    public void slotsChanged(Container container) {
        if (container == this.grid) {
            this.partResult.setItem(0, PartRecipes.match(this.grid));
        } else if (container == this.assembly) {
            this.toolResult.setItem(0, this.assembledTool());
        }
        super.slotsChanged(container);
    }

    private ItemStack assembledTool() {
        ItemStack head = this.assembly.getItem(0);
        ItemStack rod = this.assembly.getItem(1);
        PartType headType = PartType.of(head);
        if (headType == null || !headType.isHead() || PartType.of(rod) != PartType.ROD) {
            return ItemStack.EMPTY;
        }
        EteMaterial headMaterial = ToolBuilder.materialOf(head).orElse(null);
        EteMaterial rodMaterial = ToolBuilder.materialOf(rod).orElse(null);
        if (headMaterial == null || rodMaterial == null) {
            return ItemStack.EMPTY;
        }
        return ToolBuilder.buildTool(headType.tool(), headMaterial, rodMaterial, this.player.level().registryAccess());
    }

    private void consumeGrid() {
        for (int i = 0; i < 9; i++) {
            if (!this.grid.getItem(i).isEmpty()) {
                this.grid.removeItem(i, 1);
            }
        }
    }

    private void consumeAssembly() {
        this.assembly.removeItem(0, 1);
        this.assembly.removeItem(1, 1);
    }

    // ---------------------------------------------------------------- tabs

    public boolean isCraftTabVisible() {
        return this.craftTabVisible;
    }

    public void setCraftTabVisible(boolean visible) {
        this.craftTabVisible = visible;
    }

    // ---------------------------------------------------------------- vanilla hooks

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index == PART_RESULT || index == TOOL_RESULT) {
            if (!this.moveItemStackTo(stack, INV_START, INV_END, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, original);
        } else if (index < INV_START) {
            if (!this.moveItemStackTo(stack, INV_START, INV_END, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            // From the player's inventory: heads and rods go to assembly, anything else to the grid.
            PartType part = PartType.of(stack);
            if (part != null && part.isHead()) {
                if (!this.moveItemStackTo(stack, HEAD, HEAD + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (part == PartType.ROD) {
                if (!this.moveItemStackTo(stack, ROD, ROD + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, GRID_START, GRID_START + 9, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, ModBlocks.WORKBENCH.get());
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        // Give back anything left in the grid or assembly slots.
        this.access.execute((level, pos) -> {
            this.clearContainer(player, this.grid);
            this.clearContainer(player, this.assembly);
        });
    }

    // ---------------------------------------------------------------- containers and slot types

    /** An input container that tells the menu whenever its contents change, so the result updates. */
    private class NotifyingContainer extends SimpleContainer {
        NotifyingContainer(int size) {
            super(size);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            WorkbenchMenu.this.slotsChanged(this);
        }
    }

    /** A slot that only exists while the Craft tab is showing. */
    private class CraftTabSlot extends Slot {
        CraftTabSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean isActive() {
            return WorkbenchMenu.this.craftTabVisible;
        }
    }

    /** A take-only result slot; taking from it uses up the inputs. */
    private class OutputSlot extends CraftTabSlot {
        private final Runnable consumeInputs;

        OutputSlot(Container container, int index, int x, int y, Runnable consumeInputs) {
            super(container, index, x, y);
            this.consumeInputs = consumeInputs;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            this.consumeInputs.run();
            super.onTake(player, stack);
        }
    }
}
