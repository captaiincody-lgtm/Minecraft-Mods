package com.captaincody.easytoolsexpanded.client;

import static com.captaincody.easytoolsexpanded.menu.WorkbenchMenu.*;

import com.captaincody.easytoolsexpanded.block.WorkbenchBlockEntity;
import com.captaincody.easytoolsexpanded.menu.WorkbenchMenu;
import com.captaincody.easytoolsexpanded.tool.EteMaterial;
import com.captaincody.easytoolsexpanded.tool.GemType;
import com.captaincody.easytoolsexpanded.tool.Gems;
import com.captaincody.easytoolsexpanded.tool.Leveling;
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
 * The Tool Bench screen (272 x 230) with three tabs. All text is drawn without a shadow, for readability.
 * <ul>
 *   <li>Craft: "Make parts" (3x3 grid -> part or armor) on the left, "Assemble" (head + rod -> tool) on the right.</li>
 *   <li>Repair: shred and repair on the left; the material bank on the right, one bar per material with its
 *       grams; the Upgrade button in the bank's header.</li>
 *   <li>Gems: a tool or weapon, its level and experience, and its five gem slots.</li>
 * </ul>
 * The panel is drawn in code; a texture can replace it later.
 */
public class WorkbenchScreen extends AbstractContainerScreen<WorkbenchMenu> {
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

    private static final int XP_BAR = 0xFF66B82E;
    private static final int LOCKED = 0xFF5E5E5E;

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
    private Button gemsTabButton;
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

        this.gemsTabButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("gui.easytoolsexpanded.tab.gems"), b -> this.setTab(Tab.GEMS))
                .pos(x + 2 * (TAB_WIDTH + 2), y - TAB_HEIGHT).size(TAB_WIDTH, TAB_HEIGHT).build());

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
        this.menu.setTab(newTab);
        this.press(switch (newTab) {
            case CRAFT -> BUTTON_CRAFT_TAB;
            case REPAIR -> BUTTON_REPAIR_TAB;
            case GEMS -> BUTTON_GEMS_TAB;
        });
        // The tab buttons stay clickable; the selected one gets a coloured bar (drawn in extractBackground).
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

        // Vanilla-style rounded container frame (black outer border, white top-left bevel, dark bottom-right bevel).
        drawVanillaPanel(graphics, x, y, this.imageWidth, this.imageHeight);

        // Selected tab indicator bar along the panel's top edge, under its button.
        int tabX = x + (this.tab == Tab.CRAFT ? 3 : this.tab.ordinal() * (TAB_WIDTH + 2));
        int tabW = this.tab == Tab.CRAFT ? TAB_WIDTH - 3 : TAB_WIDTH;
        graphics.fill(tabX, y + 1, tabX + tabW, y + 3, TAB_MARK);

        // Subtle recessed section wells above the inventory groove.
        if (this.tab == Tab.CRAFT) {
            drawInsetPanel(graphics, x + 8, y + 18, 128, 112);
            drawInsetPanel(graphics, x + 142, y + 18, 122, 112);
        } else if (this.tab == Tab.GEMS) {
            drawInsetPanel(graphics, x + 8, y + 18, this.imageWidth - 16, 112);
        } else {
            drawInsetPanel(graphics, x + 7, y + 17, 90, 114);
            drawInsetPanel(graphics, x + 101, y + 17, 166, 114);
        }

        // Separator above the player inventory.
        drawHorizontalGroove(graphics, x + 8, x + this.imageWidth - 8, y + INVENTORY_Y - 15);

        // Slot backgrounds for every active slot (result slots get a bigger frame, empty special slots get ghost icons).
        for (int index = 0; index < this.menu.slots.size(); index++) {
            Slot slot = this.menu.slots.get(index);
            if (!slot.isActive()) {
                continue;
            }
            if (index == PART_RESULT || index == TOOL_RESULT) {
                drawBigSlot(graphics, x + slot.x - 5, y + slot.y - 5);
            } else {
                drawSlot(graphics, x + slot.x - 1, y + slot.y - 1);
                if (!slot.hasItem()) {
                    drawGhostIcon(graphics, index, x + slot.x, y + slot.y);
                }
            }
        }

        if (this.tab == Tab.CRAFT) {
            this.drawCraftTab(graphics, x, y);
        } else if (this.tab == Tab.GEMS) {
            this.drawGemsTab(graphics, x, y);
        } else {
            this.drawRepairTab(graphics, x, y);
        }
    }

    private void drawCraftTab(GuiGraphicsExtractor graphics, int x, int y) {
        // Left: make parts (and armor).
        graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.make_parts"), x + GRID_X, y + 23, TEXT, false);
        drawArrow(graphics, x + 76, y + PART_RESULT_Y + 4);
        graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.make_parts_hint"), x + GRID_X, y + GRID_Y + 60, HINT, false);

        // Right: assemble / swap rod / plate armor.
        graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.assemble"), x + 150, y + 23, TEXT, false);
        graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.head"), x + HEAD_X + 20, y + HEAD_Y + 4, HINT, false);
        graphics.text(this.font, Component.translatable(
                this.menu.needsString() ? "gui.easytoolsexpanded.string" : "gui.easytoolsexpanded.rod"), x + ROD_X + 20, y + ROD_Y + 4, HINT, false);
        graphics.text(this.font, "+", x + HEAD_X + 5, y + 66, TEXT, false);
        drawArrow(graphics, x + 206, y + TOOL_RESULT_Y + 4);
    }

    private void drawGemsTab(GuiGraphicsExtractor graphics, int x, int y) {
        ItemStack tool = this.menu.getGemTool();
        int left = x + GEM_TOOL_X + 26;
        int right = x + this.imageWidth - 18;
        if (tool.isEmpty()) {
            graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.gems_hint"), left, y + GEM_TOOL_Y + 4, HINT, false);
        } else {
            // Level, experience and a progress bar.
            int level = Leveling.level(tool);
            int start = Leveling.xpAt(level);
            boolean max = level >= Leveling.MAX_LEVEL;
            int gained = Leveling.xp(tool) - start;
            int needed = max ? 1 : Leveling.xpAt(level + 1) - start;
            graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.level", level), left, y + GEM_TOOL_Y - 1, TEXT, false);
            Component progress = max ? Component.translatable("gui.easytoolsexpanded.level_max")
                    : Component.translatable("gui.easytoolsexpanded.xp", gained, needed);
            graphics.text(this.font, progress, right - this.font.width(progress), y + GEM_TOOL_Y - 1, TEXT, false);
            int barTop = y + GEM_TOOL_Y + 10;
            graphics.fill(left, barTop, right, barTop + 6, BAR_BACK);
            int filled = max ? right - left : (right - left) * gained / needed;
            graphics.fill(left, barTop + 1, left + filled, barTop + 5, XP_BAR);
            graphics.fill(left, barTop + 1, left + filled, barTop + 2, shade(XP_BAR, 1.25F));
        }

        // Locked slots are darkened and say which level opens them.
        int open = this.menu.openGemSlots();
        for (int i = 0; i < Leveling.MAX_SLOTS; i++) {
            int slotX = x + GEMS_X + i * GEM_SPACING;
            if (i >= open) {
                graphics.fill(slotX, y + GEMS_Y, slotX + 16, y + GEMS_Y + 16, LOCKED);
                Component label = Component.translatable("gui.easytoolsexpanded.unlock_level", Leveling.unlockLevel(i));
                graphics.text(this.font, label, slotX + 8 - this.font.width(label) / 2, y + GEMS_Y + 21, HINT, false);
            }
        }

        // What the slotted gems add up to, in two columns.
        int line = 0;
        for (GemType type : GemType.values()) {
            int tiers = Gems.tiers(tool, type);
            if (tiers > 0) {
                graphics.text(this.font, type.effect(tiers), x + 18 + (line % 2) * 122, y + 98 + (line / 2) * 12, GOOD, false);
                line++;
            }
        }
        if (line == 0 && !tool.isEmpty()) {
            graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.gems_empty"), x + 18, y + 98, HINT, false);
        }
    }

    private void drawRepairTab(GuiGraphicsExtractor graphics, int x, int y) {
        // Left: shred, then repair.
        graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.shred_title"), x + 11, y + 20, TEXT, false);
        graphics.text(this.font, Component.translatable("gui.easytoolsexpanded.repair_title"), x + 11, y + 62, TEXT, false);
        this.drawRepairCost(graphics, x + 11, y + 96);

        // Right: the bank, one bar per material (scrollable if a pack adds more than 11 materials).
        Component title = Component.translatable("gui.easytoolsexpanded.bank_title", this.menu.getCapacity());
        graphics.text(this.font, title, x + BANK_X, y + 20, TEXT, false);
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

    /** Vanilla-style rounded Minecraft container panel with crisp outer outline and 2px bevels. */
    private static void drawVanillaPanel(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        int outline = 0xFF000000;
        // Main fill
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, PANEL);
        // Outer black rounded outline
        graphics.fill(x + 2, y, x + w - 2, y + 1, outline);
        graphics.fill(x + 2, y + h - 1, x + w - 2, y + h, outline);
        graphics.fill(x, y + 2, x + 1, y + h - 2, outline);
        graphics.fill(x + w - 1, y + 2, x + w, y + h - 2, outline);
        graphics.fill(x + 1, y + 1, x + 2, y + 2, outline);
        graphics.fill(x + w - 2, y + 1, x + w - 1, y + 2, outline);
        graphics.fill(x + 1, y + h - 2, x + 2, y + h - 1, outline);
        graphics.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, outline);
        // Bright top-left bevel
        graphics.fill(x + 2, y + 1, x + w - 2, y + 3, LIGHT_EDGE);
        graphics.fill(x + 1, y + 2, x + 3, y + h - 2, LIGHT_EDGE);
        // Dark bottom-right bevel
        graphics.fill(x + 2, y + h - 3, x + w - 2, y + h - 1, DARK_EDGE);
        graphics.fill(x + w - 3, y + 2, x + w - 1, y + h - 2, DARK_EDGE);
        // Inner neutral corners
        graphics.fill(x + 2, y + h - 3, x + 3, y + h - 2, PANEL);
        graphics.fill(x + w - 3, y + 2, x + w - 2, y + 3, PANEL);
    }

    /** Subtle recessed panel well for grouping UI sections. */
    private static void drawInsetPanel(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, 0xFFBABABA);
        graphics.fill(x, y, x + w, y + 1, 0xFF8A8A8A);
        graphics.fill(x, y, x + 1, y + h, 0xFF8A8A8A);
        graphics.fill(x, y + h - 1, x + w, y + h, 0xFFE2E2E2);
        graphics.fill(x + w - 1, y, x + w, y + h, 0xFFE2E2E2);
    }

    /** Faint silhouette icons inside empty special slots so players immediately see what goes where. */
    private static void drawGhostIcon(GuiGraphicsExtractor graphics, int slotIndex, int x, int y) {
        int c = 0xFF6E6E6E;
        if (slotIndex == GEM_TOOL) {
            // Subtle sword
            for (int i = 0; i < 8; i++) {
                graphics.fill(x + 5 + i, y + 10 - i, x + 7 + i, y + 11 - i, c);
            }
            graphics.fill(x + 4, y + 8, x + 6, y + 9, c);
            graphics.fill(x + 6, y + 11, x + 8, y + 12, c);
            graphics.fill(x + 3, y + 11, x + 5, y + 13, c);
        } else if (slotIndex >= GEM_START && slotIndex < GEM_END) {
            // Subtle gem outline
            for (int i = 0; i < 4; i++) {
                graphics.fill(x + 7 - i, y + 4 + i, x + 8 - i, y + 5 + i, c);
                graphics.fill(x + 8 + i, y + 4 + i, x + 9 + i, y + 5 + i, c);
                graphics.fill(x + 7 - i, y + 11 - i, x + 8 - i, y + 12 - i, c);
                graphics.fill(x + 8 + i, y + 11 - i, x + 9 + i, y + 12 - i, c);
            }
        } else if (slotIndex == HEAD) {
            // Subtle pickaxe-head arc
            graphics.fill(x + 4, y + 3, x + 11, y + 5, c);
            graphics.fill(x + 10, y + 5, x + 12, y + 11, c);
            graphics.fill(x + 3, y + 5, x + 5, y + 6, c);
        } else if (slotIndex == ROD) {
            // Subtle diagonal rod
            for (int i = 0; i < 9; i++) {
                graphics.fill(x + 3 + i, y + 11 - i, x + 5 + i, y + 13 - i, c);
            }
        } else if (slotIndex == SHRED) {
            // Subtle ingot silhouette
            graphics.fill(x + 4, y + 6, x + 12, y + 10, c);
            graphics.fill(x + 5, y + 5, x + 11, y + 6, c);
            graphics.fill(x + 5, y + 10, x + 11, y + 11, c);
        } else if (slotIndex == REPAIR) {
            // Subtle mini-anvil silhouette
            graphics.fill(x + 3, y + 4, x + 13, y + 7, c);
            graphics.fill(x + 6, y + 7, x + 10, y + 10, c);
            graphics.fill(x + 4, y + 10, x + 12, y + 12, c);
        }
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

    /** A right-pointing vanilla-style arrow with subtle top highlight and bottom shadow, 13 x 9. */
    private static void drawArrow(GuiGraphicsExtractor graphics, int x, int y) {
        int hi = 0xFF9E9E9E;
        int sh = 0xFF6B6B6B;
        graphics.fill(x, y + 3, x + 9, y + 6, ARROW);
        graphics.fill(x, y + 3, x + 9, y + 4, hi);
        graphics.fill(x, y + 6, x + 9, y + 7, sh);
        for (int i = 0; i < 5; i++) {
            graphics.fill(x + 8 + i, y + i, x + 9 + i, y + 9 - i, ARROW);
            graphics.fill(x + 8 + i, y + 8 - i, x + 9 + i, y + 9 - i, sh);
        }
    }
}
