package com.captaincody.easystorageexpanded.menu;

import com.captaincody.easystorageexpanded.block.ExtenderBlock;
import com.captaincody.easystorageexpanded.block.ExtenderBlockEntity;
import com.captaincody.easystorageexpanded.registry.ModMenus;
import com.captaincody.easystorageexpanded.storage.StoreItem;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The extender's 9 crystals, each with its upgrade slot. Slots 0-8 are crystals, 9-17 materials, then the player's inventory. */
public class ExtenderMenu extends AbstractContainerMenu {
    public static final int WIDTH = 178;
    public static final int HEIGHT = 200;
    public static final int CELL_WIDTH = 54;
    public static final int CELL_HEIGHT = 26;
    public static final int CELLS_X = 9;
    public static final int CELLS_Y = 32;
    public static final int INVENTORY_Y = 118;

    /** Null on the client. */
    private final ExtenderBlockEntity extender;
    private final SimpleContainer parts;
    private final ContainerData connected;

    public ExtenderMenu(int containerId, Inventory inventory, ExtenderBlockEntity extender) {
        super(ModMenus.EXTENDER.get(), containerId);
        this.extender = extender;
        this.parts = extender != null ? extender.parts() : new SimpleContainer(ExtenderBlockEntity.PARTS);
        for (int i = 0; i < ExtenderBlockEntity.PARTS; i++) {
            int cell = i % ExtenderBlockEntity.CRYSTALS;
            boolean material = i >= ExtenderBlockEntity.MATERIAL_START;
            this.addSlot(new Slot(this.parts, i, CELLS_X + cell % 3 * CELL_WIDTH + (material ? 20 : 0), CELLS_Y + cell / 3 * CELL_HEIGHT) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return ExtenderBlockEntity.fits(ExtenderMenu.this.parts, this.getContainerSlot(), stack);
                }

                /** The slot beside an empty socket or a top-tier crystal is hidden. */
                @Override
                public boolean isActive() {
                    return !material || this.hasItem() || ExtenderMenu.this.nextUpgrade(cell) != null;
                }

                /** A material slot takes just what the next upgrade costs. */
                @Override
                public int getMaxStackSize() {
                    StoreType.Upgrade next = material ? ExtenderMenu.this.nextUpgrade(cell) : null;
                    return next == null ? 1 : next.count();
                }
            });
        }
        this.addStandardInventorySlots(inventory, CELLS_X, INVENTORY_Y);
        this.connected = extender == null ? new SimpleContainerData(1) : new ContainerData() {
            @Override
            public int get(int index) {
                return ExtenderBlock.terminal(extender.getLevel(), extender.getBlockPos()) != null ? 1 : 0;
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return 1;
            }
        };
        this.addDataSlots(this.connected);
    }

    public SimpleContainer parts() {
        return this.parts;
    }

    /** What the crystal in a cell needs next, or null when there is none or it is at the top. */
    public StoreType.Upgrade nextUpgrade(int cell) {
        return StoreItem.nextUpgrade(this.parts.getItem(cell));
    }

    /** Whether the extender touches a terminal. */
    public boolean isConnected() {
        return this.connected.get(0) != 0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        // From the player, crystals go to a free socket and materials to the first crystal that needs them.
        boolean moved = index < ExtenderBlockEntity.PARTS
                ? this.moveItemStackTo(stack, ExtenderBlockEntity.PARTS, this.slots.size(), true)
                : this.moveItemStackTo(stack, 0, ExtenderBlockEntity.PARTS, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY, before);
        } else {
            slot.setChanged();
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.extender == null || Container.stillValidBlockEntity(this.extender, player);
    }
}
