package com.captaincody.easytoolsexpanded.client;

import static com.captaincody.easytoolsexpanded.menu.WorkbenchMenu.*;

import com.captaincody.easytoolsexpanded.block.WorkbenchBlockEntity;
import com.captaincody.easytoolsexpanded.menu.WorkbenchMenu;
import com.captaincody.easytoolsexpanded.tool.EteMaterial;
import com.captaincody.easytoolsexpanded.tool.Repairs;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The Tool Bench screen (272 x 230) with two tabs. All text is drawn without a shadow, for readability.
 * <ul>
 *   <li>Craft: "Make parts" (3x3 grid -> part or armor) on the left, "Assemble" (head + rod -> tool) on the right.</li>
 *   <li>Repair: shred and repair on the left; the material bank on the right, one bar per material with its
 *       grams; the Upgrade button in the bank's header.</li>
 * </ul>
 * The panel is drawn in code; a texture can replace it later.
 */
public class WorkbenchScreen extends AbstractContainerScreen<WorkbenchMenu> {
    private enum Tab { CRAFT, REPAIR }

    private static final int PANEL = 0xFFC6C6C6;
    private static final int LIGHT_EDGE = 0xFFFFFFFF;
    private static final int DARK_EDGE = 0xFF555555;
    private static final int SLOT_FILL = 0xFF8B8B8B;
    private static final int TEXT = 0xFF404040;
    private static final int HINT = 0xFF707070;
    private static final int ARROW = 0xFF8B8B8B;
    private static final int GOOD = 0xFF2E7D32;
    private static final int BAD = 0xFFB71C1C;
    private static final int BAR_BACK = 0xFF3A3A3A;
    private static final int TAB_MARK = 0xFF3B7BD4;

    private static final int TAB_WIDTH = 70;
    private static final int TAB_HEIGHT = 20;

    // Repair tab: left column up to x = 96, divider at 100, bank panel from 108 to 264.
    private static final int DIVIDER_X = 100;
    private static final int BANK_X = 108;
    private static final int BANK_ROWS_Y = 31;
    private static final int BANK_ROW_HEIGHT = 9;
    private static final int MAX_BANK_ROWS = 11;
    private static final int BAR_X = 174;
    private static final int BAR_WIDTH = 44;
    private static final int BANK_RIGHT = 264;

    private Tab tab = Tab.CRAFT;
    private int bankScroll = 0;
    private Button craftTabButton;
    private Button repairTabButton;
    private Button shredButton;
    private Button repairButton;
    private Button repairArmorButton;
    private Button upgradeButton;

    public WorkbenchScreen(WorkbenchMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, WIDTH, HEIGHT);
        this.inventoryLabelX = INVENTORY_X;
        this.inventoryLabelY = INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        int x = this.leftPos;
        int y = this.topPos;
        this.craftTabButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("gui.easytoolsexpanded.tab.craft"), b -> this.setTab(Tab.CRAFT))
                .pos(x, y - TAB_HEIGHT).size(TAB_WIDTH, TAB_HEIGHT).build());
        this.repairTabButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("gui.easytoolsexpanded.tab.repair"), b -> this.setTab(Tab.REPAIR))
                .pos(x + TAB_WIDTH + 2, y - TAB_HEIGHT).size(TAB_WIDTH, TAB_HEIGHT).build());

        this.shredButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("gui.easytoolsexpanded.shred"), b -> this.press(BUTTON_SHRED))
                .pos(x + SHRED_X + 22, y + SHRED_Y - 1).size(56, 18).build());
        this.repairButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("gui.easytoolsexpanded.repair"), b -> this.press(BUTTON_REPAIR))
                .pos(x + REPAIR_X + 22, y + REPAIR_Y - 1).size(56, 18).build());
        this.repairArmorButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("gui.easytoolsexpanded.repair_armor"), b -> this.press(BUTTON_REPAIR_ARMOR))
                .pos(x + 10, y + 110).size(84, 16).build());
        this.upgradeButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("gui.easytoolsexpanded.upgrade"), b -> this.press(BUTTON_UPGRADE))
                .pos(x + 216, y + 15).size(50, 14).build());
        this.setTab(this.tab);
    }

    /** Tell the server a button was pressed (it does the shredding / repairing). */
    private void press(int buttonId) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, buttonId);
        }
    }

    private void setTab(Tab newTab) {
        this.tab = newTab;
        this.menu.setCraftTabVisible(newTab == Tab.CRAFT);
        this.press(newTab == Tab.CRAFT ? BUTTON_CRAFT_TAB : BUTTON_REPAIR_TAB);
        // Both tab buttons stay clickable; the selected one gets a coloured bar (drawn in extractBackground).
        boolean repair = newTab == Tab.REPAIR;
        this.shredButton.visible = repair;
        this.repairButton.visible = repair;
        this.repairArmorButton.visible = repair;
        this.upgradeButton.visible = repair;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (this.tab != Tab.REPAIR) {
            return;
        }
        this.shredButton.active = !this.menu.getSlot(SHRED).getItem().isEmpty();
        this.repairButton.active = this.menu.repairPlan().possible();

        boolean armorNeedsRepair = !this.menu.wornArmorNeedingRepair().isEmpty();
        this.repairArmorButton.active = armorNeedsRepair;
        this.repairArmorButton.setTooltip(Tooltip.create(armorNeedsRepair
                ? Component.translatable("gui.easytoolsexpanded.repair_armor_cost", this.menu.wornArmorRepairCost())
                : Component.translatable("gui.easytoolsexpanded.repair_armor_none")));

        this.upgradeButton.active = this.menu.canUpgrade();
        this.upgradeButton.setTooltip(Tooltip.create(this.upgradeTooltip()));
    }

    private Component upgradeTooltip() {
        int tier = this.menu.getBenchTier();
        WorkbenchBlockEntity.UpgradeCost cost = WorkbenchBlockEntity.upgradeCost(tier);
        if (cost == null) {
            return Component.translatable("gui.easytoolsexpanded.upgrade_max", tier);
        }
        return Component.translatable("gui.easytoolsexpanded.upgrade_cost", tier + 1, cost.grams(),
                cost.material().displayName(), this.menu.getGrams(cost.material()), this.menu.getCapacity() * 2);
    }

    // ---------------------------------------------------------------- drawing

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
        // Selected tab: a coloured bar along the panel's top edge, under its button.
        int tabX = x + (this.tab == Tab.CRAFT ? 0 : TAB_WIDTH + 2);
        graphics.fill(tabX, y, tabX + TAB_WIDTH, y + 2, TAB_MARK);
        // Separator above the inventory.
        drawHorizontalGroove(graphics, x + 6, x + this.imageWidth - 6, y + INVENTORY_Y - 15);

        // Slot backgrounds for every slot that is showing (result slots get a bigger frame).
        for (int index = 0; index < this.menu.slots.size(); index++) {
            Slot slot = this.menu.slots.get(index);
            if (!slot.isActive()) {
                continue;
            }
            if (index == PART_RESULT || index == TOOL_RESULT) {
                drawBigSlot(graphics, x + slot.x - 5, y + slot.y - 5);
            } else {
                drawSlot(graphics, x + slot.x - 1, y + slot.y - 1);
            }
        }

        if (this.tab == Tab.CRAFT) {
            this.drawCraftTab(graphics, x, y);
        } else {
            this.drawRepairTab(graphics, x, y);
        }
    }

    private void drawCraftTab(GuiGraphicsExtractor graphics, int x, int y) {
        // Left: make parts (and armor).
        graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.make_parts"), x + GRID_X, y + 22, TEXT, false);
        drawArrow(graphics, x + 76, y + PART_RESULT_Y + 4);
        graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.make_parts_hint"), x + GRID_X, y + GRID_Y + 60, HINT, false);

        drawVerticalGroove(graphics, x + 140, y + 18, y + 128);

        // Right: assemble.
        graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.assemble"), x + 150, y + 22, TEXT, false);
        graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.head"), x + HEAD_X + 20, y + HEAD_Y + 4, HINT, false);
        graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.rod"), x + ROD_X + 20, y + ROD_Y + 4, HINT, false);
        graphics.text(this.font, "+", x + HEAD_X + 5, y + 66, TEXT, false);
        drawArrow(graphics, x + 206, y + TOOL_RESULT_Y + 4);
    }

    private void drawRepairTab(GuiGraphicsExtractor graphics, int x, int y) {
        // Left: shred, then repair.
        graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.shred_title"), x + 10, y + 20, TEXT, false);
        graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.repair_title"), x + 10, y + 62, TEXT, false);
        this.drawRepairCost(graphics, x + 10, y + 96);

        drawVerticalGroove(graphics, x + DIVIDER_X, y + 18, y + 130);

        // Right: the bank, one bar per material (scrollable if a pack adds more than 11 materials).
        Component title = Component.translatable("gui.easytoolsexpanded.bank_title", this.menu.getCapacity());
        graphics.text(this.font, title, x + BANK_X, y + 19, TEXT, false);
        int capacity = Math.max(1, this.menu.getCapacity());
        java.util.List<EteMaterial> materials = EteMaterial.all();
        int maxScroll = Math.max(0, materials.size() - MAX_BANK_ROWS);
        this.bankScroll = Math.max(0, Math.min(this.bankScroll, maxScroll));
        int visibleEnd = Math.min(materials.size(), this.bankScroll + MAX_BANK_ROWS);
        int rowY = y + BANK_ROWS_Y;
        for (int i = this.bankScroll; i < visibleEnd; i++) {
            EteMaterial material = materials.get(i);
            int grams = this.menu.getGrams(material);
            graphics.text(this.font, material.displayName(), x + BANK_X, rowY, TEXT, false);
            // XP-bar style in the material's own colour: dark track, coloured fill, a lighter top line.
            int barTop = rowY + 1;
            int colour = 0xFF000000 | material.color();
            graphics.fill(x + BAR_X, barTop, x + BAR_X + BAR_WIDTH, barTop + 6, BAR_BACK);
            int filled = BAR_WIDTH * Math.min(grams, capacity) / capacity;
            if (filled > 0) {
                graphics.fill(x + BAR_X, barTop + 1, x + BAR_X + filled, barTop + 5, shade(colour, 0.8F));
                graphics.fill(x + BAR_X, barTop + 1, x + BAR_X + filled, barTop + 2, shade(colour, 1.25F));
            }
            // A small swatch before the name makes each row easy to pick out.
            graphics.fill(x + BANK_X - 6, rowY + 1, x + BANK_X - 2, rowY + 5, colour);
            String amount = grams + " g";
            graphics.text(this.font, amount, x + BANK_RIGHT - this.font.width(amount), rowY, grams > 0 ? TEXT : HINT, false);
            rowY += BANK_ROW_HEIGHT;
        }
        if (maxScroll > 0) {
            int trackTop = y + BANK_ROWS_Y;
            int trackHeight = MAX_BANK_ROWS * BANK_ROW_HEIGHT;
            int trackX = x + BANK_RIGHT + 2;
            graphics.fill(trackX, trackTop, trackX + 3, trackTop + trackHeight, BAR_BACK);
            int thumbHeight = Math.max(12, trackHeight * MAX_BANK_ROWS / materials.size());
            int thumbY = trackTop + (trackHeight - thumbHeight) * this.bankScroll / maxScroll;
            graphics.fill(trackX, thumbY, trackX + 3, thumbY + thumbHeight, LIGHT_EDGE);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.tab == Tab.REPAIR && scrollY != 0) {
            int maxScroll = Math.max(0, EteMaterial.all().size() - MAX_BANK_ROWS);
            if (maxScroll > 0) {
                this.bankScroll = Math.max(0, Math.min(maxScroll, this.bankScroll - (scrollY > 0 ? 1 : -1)));
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void drawRepairCost(GuiGraphicsExtractor graphics, int textX, int textY) {
        ItemStack stack = this.menu.getRepairItem();
        EteMaterial material = ToolBuilder.repairMaterialOf(stack).orElse(null);
        if (material == null) {
            graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.repair_hint"), textX, textY, HINT, false);
            return;
        }
        Repairs.Plan plan = this.menu.repairPlan();
        Component line;
        int color;
        if (stack.getDamageValue() == 0) {
            line = Component.translatable("gui.easytoolsexpanded.repair_full");
            color = GOOD;
        } else if (plan.full()) {
            line = Component.translatable("gui.easytoolsexpanded.repair_cost", plan.grams());
            color = GOOD;
        } else if (plan.possible()) {
            line = Component.translatable("gui.easytoolsexpanded.repair_partial", plan.grams());
            color = TEXT;
        } else {
            line = Component.translatable("gui.easytoolsexpanded.repair_need", plan.grams());
            color = BAD;
        }
        graphics.text(this.font, line, textX, textY, color, false);
    }

    private static int shade(int argb, float factor) {
        int r = Math.min(255, (int) (((argb >> 16) & 0xFF) * factor));
        int g = Math.min(255, (int) (((argb >> 8) & 0xFF) * factor));
        int b = Math.min(255, (int) ((argb & 0xFF) * factor));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static void drawSlot(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, DARK_EDGE);
        graphics.fill(x + 1, y + 1, x + 18, y + 18, LIGHT_EDGE);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_FILL);
    }

    /** A 26 x 26 frame for result slots, like the vanilla crafting table's output. */
    private static void drawBigSlot(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x, y, x + 26, y + 26, DARK_EDGE);
        graphics.fill(x + 1, y + 1, x + 26, y + 26, LIGHT_EDGE);
        graphics.fill(x + 1, y + 1, x + 25, y + 25, SLOT_FILL);
    }

    private static void drawHorizontalGroove(GuiGraphicsExtractor graphics, int x1, int x2, int y) {
        graphics.fill(x1, y, x2, y + 1, DARK_EDGE);
        graphics.fill(x1, y + 1, x2, y + 2, LIGHT_EDGE);
    }

    private static void drawVerticalGroove(GuiGraphicsExtractor graphics, int x, int y1, int y2) {
        graphics.fill(x, y1, x + 1, y2, DARK_EDGE);
        graphics.fill(x + 1, y1, x + 2, y2, LIGHT_EDGE);
    }

    /** A right-pointing arrow, 13 x 9, top-left at (x, y). */
    private static void drawArrow(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x, y + 3, x + 9, y + 6, ARROW);
        for (int i = 0; i < 5; i++) {
            graphics.fill(x + 8 + i, y + i, x + 9 + i, y + 9 - i, ARROW);
        }
    }
}
