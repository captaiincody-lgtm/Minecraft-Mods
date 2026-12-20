package com.captaincody.easytoolsexpanded.client;

import static com.captaincody.easytoolsexpanded.menu.WorkbenchMenu.HEAD_X;
import static com.captaincody.easytoolsexpanded.menu.WorkbenchMenu.PART_RESULT_Y;
import static com.captaincody.easytoolsexpanded.menu.WorkbenchMenu.SHRED_X;
import static com.captaincody.easytoolsexpanded.menu.WorkbenchMenu.SHRED_Y;
import static com.captaincody.easytoolsexpanded.menu.WorkbenchMenu.TOOL_RESULT_Y;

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
 * The Workbench screen with two tabs.
 * Craft: 3x3 grid -> part, and head + rod -> tool.
 * Repair: a shred slot with a Shred button, one bank meter (for the material in use, or picked with the arrows),
 * a repair slot with a Repair button that shows its cost, and the bench Upgrade button.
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
    private static final int GOOD = 0xFF2E7D32;
    private static final int BAD = 0xFFB71C1C;

    private static final int TAB_WIDTH = 60;
    private static final int TAB_HEIGHT = 20;

    private Tab tab = Tab.CRAFT;
    private Button craftTabButton;
    private Button repairTabButton;
    private Button shredButton;
    private Button repairButton;
    private Button upgradeButton;
    private Button prevMaterialButton;
    private Button nextMaterialButton;
    /** Material shown on the meter when nothing in the slots decides it. */
    private int pickedMaterial = EteMaterial.ALL.indexOf(EteMaterial.IRON);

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
        this.shredButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("gui.easytoolsexpanded.shred"), b -> this.press(WorkbenchMenu.BUTTON_SHRED))
                .pos(this.leftPos + SHRED_X + 22, this.topPos + SHRED_Y - 1)
                .size(50, 18)
                .build());
        this.repairButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("gui.easytoolsexpanded.repair"), b -> this.press(WorkbenchMenu.BUTTON_REPAIR))
                .pos(this.leftPos + 98, this.topPos + 38)
                .size(70, 18)
                .build());
        this.upgradeButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("gui.easytoolsexpanded.upgrade"), b -> this.press(WorkbenchMenu.BUTTON_UPGRADE))
                .pos(this.leftPos + 98, this.topPos + 68)
                .size(70, 14)
                .build());
        this.prevMaterialButton = this.addRenderableWidget(Button.builder(Component.literal("<"), b -> this.cycleMaterial(-1))
                .pos(this.leftPos + 8, this.topPos + 40)
                .size(12, 12)
                .build());
        this.nextMaterialButton = this.addRenderableWidget(Button.builder(Component.literal(">"), b -> this.cycleMaterial(1))
                .pos(this.leftPos + 80, this.topPos + 40)
                .size(12, 12)
                .build());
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
        this.press(newTab == Tab.CRAFT ? WorkbenchMenu.BUTTON_CRAFT_TAB : WorkbenchMenu.BUTTON_REPAIR_TAB);
        // The selected tab's button is greyed out, so it reads as "you are here".
        this.craftTabButton.active = newTab != Tab.CRAFT;
        this.repairTabButton.active = newTab != Tab.REPAIR;
        boolean repair = newTab == Tab.REPAIR;
        this.shredButton.visible = repair;
        this.repairButton.visible = repair;
        this.upgradeButton.visible = repair;
        this.prevMaterialButton.visible = repair;
        this.nextMaterialButton.visible = repair;
    }

    private void cycleMaterial(int step) {
        int n = EteMaterial.ALL.size();
        this.pickedMaterial = ((this.pickedMaterial + step) % n + n) % n;
    }

    /** The material the meter shows: the tool being repaired, else the item being shredded, else the picked one. */
    private EteMaterial meterMaterial() {
        EteMaterial repairing = ToolBuilder.materialOf(this.menu.getRepairItem()).orElse(null);
        if (repairing != null) {
            return repairing;
        }
        EteMaterial shredding = EteMaterial.shreddableAs(this.menu.getSlot(WorkbenchMenu.SHRED).getItem()).orElse(null);
        return shredding != null ? shredding : EteMaterial.ALL.get(this.pickedMaterial);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (this.tab == Tab.REPAIR) {
            this.shredButton.active = !this.menu.getSlot(WorkbenchMenu.SHRED).getItem().isEmpty();
            this.repairButton.active = this.menu.repairPlan().possible();
            this.upgradeButton.active = this.menu.canUpgrade();
            this.upgradeButton.setTooltip(Tooltip.create(this.upgradeTooltip()));
        }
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
            this.drawRepairTab(graphics, x, y);
        }
    }

    private void drawRepairTab(GuiGraphicsExtractor graphics, int x, int y) {
        // One bank meter, between the arrow buttons: material name, then grams / capacity and a fill bar.
        EteMaterial shown = this.meterMaterial();
        int grams = this.menu.getGrams(shown);
        int capacity = Math.max(1, this.menu.getCapacity());
        Component name = shown.displayName();
        graphics.text(this.font, name, x + 50 - this.font.width(name) / 2, y + 42, TEXT);
        Component amount = Component.translatable("gui.easytoolsexpanded.bank_amount", grams, capacity);
        graphics.text(this.font, amount, x + 50 - this.font.width(amount) / 2, y + 55, TEXT);
        graphics.fill(x + 8, y + 65, x + 92, y + 68, DARK_EDGE);
        graphics.fill(x + 8, y + 65, x + 8 + 84 * Math.min(grams, capacity) / capacity, y + 68, GOOD);

        // Repair cost under the Repair button.
        ItemStack stack = this.menu.getRepairItem();
        EteMaterial material = ToolBuilder.materialOf(stack).orElse(null);
        if (material == null) {
            graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.repair_hint"), x + 98, y + 58, TEXT);
            return;
        }
        Repairs.Plan plan = this.menu.repairPlan();
        Component costLine;
        int color;
        if (stack.getDamageValue() == 0) {
            costLine = Component.translatable("gui.easytoolsexpanded.repair_full");
            color = GOOD;
        } else if (plan.full()) {
            costLine = Component.translatable("gui.easytoolsexpanded.repair_cost", plan.grams(), material.displayName());
            color = GOOD;
        } else if (plan.possible()) {
            costLine = Component.translatable("gui.easytoolsexpanded.repair_partial", plan.grams(), material.displayName());
            color = TEXT;
        } else {
            costLine = Component.translatable("gui.easytoolsexpanded.repair_need", plan.grams(), material.displayName());
            color = BAD;
        }
        graphics.text(this.font, costLine, x + 98, y + 58, color);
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
