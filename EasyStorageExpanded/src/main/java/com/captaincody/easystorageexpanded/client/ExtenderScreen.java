package com.captaincody.easystorageexpanded.client;

import static com.captaincody.easystorageexpanded.client.Ui.*;
import static com.captaincody.easystorageexpanded.menu.ExtenderMenu.*;

import com.captaincody.easystorageexpanded.block.ExtenderBlockEntity;
import com.captaincody.easystorageexpanded.menu.ExtenderMenu;
import com.captaincody.easystorageexpanded.registry.ModDataComponents;
import com.captaincody.easystorageexpanded.storage.StoreItem;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The extender's 9 crystals. The slot beside each one shows what upgrades it, and upgrades it when filled. */
public class ExtenderScreen extends AbstractContainerScreen<ExtenderMenu> {
    /** Laid over an item to show it as only a hint. */
    private static final int GHOST = 0xA010243C;

    public ExtenderScreen(ExtenderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int x = this.leftPos;
        int y = this.topPos;
        panel(graphics, x, y, WIDTH, HEIGHT);
        graphics.fill(x + WIDTH - 14, y + 8, x + WIDTH - 9, y + 13, this.menu.isConnected() ? EDGE : FLAME);
        fitted(graphics, this.font, tr(this.menu.isConnected() ? "extender.connected" : "extender.alone"), x + CELLS_X, y + 18, WIDTH - 18,
                this.menu.isConnected() ? HINT : FLAME);
        for (Slot slot : this.menu.slots) {
            boolean material = slot.index >= ExtenderBlockEntity.MATERIAL_START && slot.index < ExtenderBlockEntity.PARTS;
            StoreType.Upgrade next = material ? this.menu.nextUpgrade(slot.index - ExtenderBlockEntity.MATERIAL_START) : null;
            if (material && next == null && !slot.hasItem()) {
                continue;
            }
            slot(graphics, x + slot.x - 1, y + slot.y - 1, slot.index < ExtenderBlockEntity.CRYSTALS ? EDGE : material ? EDGE_DIM : SLOT_EDGE);
            if (next != null && !slot.hasItem()) {
                ItemStack example = new ItemStack(next.example(), next.count());
                graphics.fakeItem(example, x + slot.x, y + slot.y);
                graphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, GHOST);
                graphics.itemDecorations(this.font, example, x + slot.x, y + slot.y);
            }
            if (slot.index < ExtenderBlockEntity.CRYSTALS && slot.getItem().getItem() instanceof StoreItem crystal) {
                ModDataComponents.Summary summary = slot.getItem().get(ModDataComponents.SUMMARY.get());
                bar(graphics, x + slot.x - 1, y + slot.y + 18, 38, 2,
                        summary == null ? 0 : (double) summary.types() / StoreType.maxTypes(StoreType.ITEM, crystal.tier()));
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(this.font, this.title, CELLS_X, 7, TEXT, false);
        graphics.text(this.font, this.playerInventoryTitle, CELLS_X, INVENTORY_Y - 11, TEXT, false);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        if (this.hoveredSlot != null && !this.hoveredSlot.hasItem() && this.menu.getCarried().isEmpty()
                && this.hoveredSlot.index >= ExtenderBlockEntity.MATERIAL_START && this.hoveredSlot.index < ExtenderBlockEntity.PARTS) {
            StoreType.Upgrade next = this.menu.nextUpgrade(this.hoveredSlot.index - ExtenderBlockEntity.MATERIAL_START);
            if (next != null) {
                graphics.setTooltipForNextFrame(this.font, tr("extender.upgrade", next.count(), new ItemStack(next.example()).getHoverName()), mouseX, mouseY);
            }
        }
    }
}
