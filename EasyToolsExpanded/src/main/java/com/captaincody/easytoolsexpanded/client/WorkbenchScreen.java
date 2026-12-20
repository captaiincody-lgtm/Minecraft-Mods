package com.captaincody.easytoolsexpanded.client;

import static com.captaincody.easytoolsexpanded.menu.WorkbenchMenu.HEAD_X;
import static com.captaincody.easytoolsexpanded.menu.WorkbenchMenu.PART_RESULT_Y;
import static com.captaincody.easytoolsexpanded.menu.WorkbenchMenu.TOOL_RESULT_Y;

import com.captaincody.easytoolsexpanded.menu.WorkbenchMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * The Workbench screen with two tabs.
 * Craft: 3x3 grid -> part, and head + rod -> tool. Repair: placeholder until the material bank (milestone 3).
 * The panel is drawn in code for now; a proper texture can replace it later.
 */
public class WorkbenchScreen extends AbstractContainerScreen<WorkbenchMenu> {
    private enum Tab { CRAFT, REPAIR }

    private static final int PANEL = 0xFFC6C6C6;
    private static final int LIGHT_EDGE = 0xFFFFFFFF;
    private static final int DARK_EDGE = 0xFF555555;
    private static final int SLOT_FILL = 0xFF8B8B8B;
    private static final int TEXT = 0xFF404040;
    private static final int ARROW = 0xFF8B8B8B;

    private static final int TAB_WIDTH = 60;
    private static final int TAB_HEIGHT = 20;

    private Tab tab = Tab.CRAFT;
    private Button craftTabButton;
    private Button repairTabButton;

    public WorkbenchScreen(WorkbenchMenu menu, Inventory playerInventory, Component title) {
        // Default container size (176 x 166) and label positions match the vanilla layout we use.
        super(menu, playerInventory, title);
    }

    @Override
    protected void init() {
        super.init();
        this.craftTabButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("gui.easytoolsexpanded.tab.craft"), b -> this.setTab(Tab.CRAFT))
                .pos(this.leftPos, this.topPos - TAB_HEIGHT)
                .size(TAB_WIDTH, TAB_HEIGHT)
                .build());
        this.repairTabButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("gui.easytoolsexpanded.tab.repair"), b -> this.setTab(Tab.REPAIR))
                .pos(this.leftPos + TAB_WIDTH + 2, this.topPos - TAB_HEIGHT)
                .size(TAB_WIDTH, TAB_HEIGHT)
                .build());
        this.setTab(this.tab);
    }

    private void setTab(Tab newTab) {
        this.tab = newTab;
        this.menu.setCraftTabVisible(newTab == Tab.CRAFT);
        // The selected tab's button is greyed out, so it reads as "you are here".
        this.craftTabButton.active = newTab != Tab.CRAFT;
        this.repairTabButton.active = newTab != Tab.REPAIR;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int x = this.leftPos;
        int y = this.topPos;

        // Panel with a simple bevelled border.
        graphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, PANEL);
        graphics.fill(x, y, x + this.imageWidth, y + 1, LIGHT_EDGE);
        graphics.fill(x, y, x + 1, y + this.imageHeight, LIGHT_EDGE);
        graphics.fill(x, y + this.imageHeight - 1, x + this.imageWidth, y + this.imageHeight, DARK_EDGE);
        graphics.fill(x + this.imageWidth - 1, y, x + this.imageWidth, y + this.imageHeight, DARK_EDGE);

        // Slot backgrounds for every slot that is showing.
        for (Slot slot : this.menu.slots) {
            if (slot.isActive()) {
                drawSlot(graphics, x + slot.x - 1, y + slot.y - 1);
            }
        }

        if (this.tab == Tab.CRAFT) {
            // grid -> part
            drawArrow(graphics, x + 64, y + PART_RESULT_Y + 4);
            // head + rod -> tool
            graphics.text(this.font, "+", x + HEAD_X + 5, y + 39, TEXT);
            drawArrow(graphics, x + 134, y + TOOL_RESULT_Y + 4);
        } else {
            int textX = x + 8;
            int textY = y + 22;
            graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.repair.line1"), textX, textY, TEXT);
            graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.repair.line2"), textX, textY + 12, TEXT);
        }
    }

    private static void drawSlot(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, DARK_EDGE);
        graphics.fill(x + 1, y + 1, x + 18, y + 18, LIGHT_EDGE);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_FILL);
    }

    /** A small right-pointing arrow, 13 x 9, top-left at (x, y). */
    private static void drawArrow(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x, y + 3, x + 9, y + 6, ARROW);
        for (int i = 0; i < 5; i++) {
            graphics.fill(x + 8 + i, y + i, x + 9 + i, y + 9 - i, ARROW);
        }
    }
}
