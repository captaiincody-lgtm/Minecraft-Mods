package com.captaincody.easyenergyexpanded.reactor;

import com.captaincody.easyenergyexpanded.registry.ModMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The reactor's screen: one slot for boosters, and buttons. Everything else it shows comes from the synced block entity. */
public class ReactorMenu extends AbstractContainerMenu {
    public static final int WIDTH = 230;
    public static final int HEIGHT = 222;
    public static final int BOOSTER_X = 203;
    public static final int BOOSTER_Y = 45;
    public static final int INVENTORY_X = 35;
    public static final int INVENTORY_Y = 139;

    public static final int GROW = 0;
    public static final int BUILD = 1;
    public static final int PACK_UP = 2;
    public static final int OUTLINE = 3;

    private final BlockPos pos;
    /** Null on the client. */
    private final StarReactorBlockEntity reactor;

    /** The client's side. */
    public ReactorMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, pos, null);
    }

    public ReactorMenu(int containerId, Inventory inventory, StarReactorBlockEntity reactor) {
        this(containerId, inventory, reactor.getBlockPos(), reactor);
    }

    private ReactorMenu(int containerId, Inventory inventory, BlockPos pos, StarReactorBlockEntity reactor) {
        super(ModMenus.REACTOR.get(), containerId);
        this.pos = pos;
        this.reactor = reactor;
        Container slot = reactor == null ? new SimpleContainer(1) : reactor.boosterSlot();
        this.addSlot(new Slot(slot, 0, BOOSTER_X, BOOSTER_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return StarTier.boost(stack) != null;
            }
        });
        this.addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
    }

    public BlockPos pos() {
        return this.pos;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.reactor == null) {
            return false;
        }
        switch (id) {
            case GROW -> this.reactor.grow(player);
            case BUILD -> this.reactor.build(player);
            case PACK_UP -> this.reactor.packUp(player);
            case OUTLINE -> this.reactor.toggleOutline();
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (this.reactor != null && !this.reactor.isRemoved()) {
            this.reactor.viewed();
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (!(index == 0 ? this.moveItemStackTo(stack, 1, this.slots.size(), true) : this.moveItemStackTo(stack, 0, 1, false))) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY, before);
        } else {
            slot.setChanged();
        }
        return ItemStack.EMPTY;
    }

    /** Any part of a big casing opens the screen, so the reach grows with it. */
    @Override
    public boolean stillValid(Player player) {
        if (this.reactor == null) {
            return true;
        }
        double reach = 8 + this.reactor.shape().size() * 1.5;
        return !this.reactor.isRemoved() && player.level() == this.reactor.getLevel()
                && player.distanceToSqr(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) < reach * reach;
    }
}
