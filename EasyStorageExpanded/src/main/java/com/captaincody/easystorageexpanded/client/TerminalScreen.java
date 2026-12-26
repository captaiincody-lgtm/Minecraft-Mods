package com.captaincody.easystorageexpanded.client;

import static com.captaincody.easystorageexpanded.client.Ui.*;
import static com.captaincody.easystorageexpanded.menu.TerminalMenu.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.captaincody.easystorageexpanded.block.Station;
import com.captaincody.easystorageexpanded.block.TerminalBlockEntity;
import com.captaincody.easystorageexpanded.menu.DriveStats;
import com.captaincody.easystorageexpanded.menu.TerminalMenu;
import com.captaincody.easystorageexpanded.net.ModNetwork;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;

/**
 * The terminal's screen: stored items and the player's inventory on the left; the chosen station, the crystal and the
 * upgrades on the right. It is see-through blue like the block's own screen, and drawn in code.
 */
public class TerminalScreen extends AbstractContainerScreen<TerminalMenu> {
    private static final int TANK_ROWS = 4;
    private static final int TANK_ROW_HEIGHT = 19;
    private static final int TABS_Y = 20;
    private static final int SIDE_RIGHT = WIDTH - 8;
    private static final int SCROLL_X = STORAGE_X + COLUMNS * 18 + 2;

    private static final int SORT_X = STORAGE_X + 74;
    private static final int SORT_WIDTH = 54;
    private static final int SORT_ROW = 12;
    private static final int FILTER_X = STORAGE_X - 1;
    private static final int FILTER_Y = HEIGHT - FilterPanel.HEIGHT - 3;

    private enum Open { NONE, SORT, FILTER }

    // Remembered between openings, until the game closes.
    private static Station lastStation;

    private final StorageList list;
    private final FilterPanel filters;
    private Open open = Open.NONE;

    private EditBox search;
    private Button sortButton;
    private Button filterButton;
    private Button clearButton;
    private int ticks;
    private int row;
    private int tankRow;
    private boolean draggingScroll;
    private boolean ownPress;

    public TerminalScreen(TerminalMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        this.inventoryLabelX = STORAGE_X;
        this.inventoryLabelY = INVENTORY_Y - 11;
        this.list = new StorageList(menu);
        this.filters = new FilterPanel(menu, this.list);
    }

    @Override
    protected void init() {
        super.init();
        String typed = this.search == null ? "" : this.search.getValue();
        this.search = new EditBox(this.font, this.leftPos + STORAGE_X, this.topPos + 7, 71, 13, tr("search"));
        this.search.setHint(tr("search").copy().withColor(HINT));
        this.search.setMaxLength(60);
        this.search.setTextColor(WHITE);
        this.search.setValue(typed);
        this.search.setTooltip(Tooltip.create(tr("search.hint")));
        this.search.setResponder(text -> {
            this.row = 0;
            this.list.search(text);
        });
        this.addRenderableWidget(this.search);
        this.sortButton = this.addRenderableWidget(Button.builder(sortLabel(), button -> this.toggle(Open.SORT))
                .pos(this.leftPos + SORT_X, this.topPos + 6).size(SORT_WIDTH, 15).tooltip(Tooltip.create(tr("sort"))).build());
        this.filterButton = this.addRenderableWidget(Button.builder(tr("filter"), button -> this.toggle(Open.FILTER))
                .pos(this.leftPos + SORT_X + SORT_WIDTH + 2, this.topPos + 6).size(42, 15).tooltip(Tooltip.create(tr("filter.hint"))).build());
        this.clearButton = this.addRenderableWidget(Button.builder(Component.literal("x"), button -> this.press(BUTTON_CLEAR_GRID))
                .pos(this.leftPos + SIDE_X + 84, this.topPos + STATION_Y + 58).size(12, 12)
                .tooltip(Tooltip.create(tr("clear_grid"))).build());
        this.clearButton.visible = false;
        this.addRenderableWidget(Button.builder(tr("drive"), button -> this.minecraft.setScreen(new CrystalDriveScreen(this)))
                .pos(this.leftPos + SIDE_X, this.topPos + 5).size(SIDE_RIGHT - SIDE_X, 13)
                .tooltip(Tooltip.create(tr("drive.open"))).build());
        if (lastStation != null) {
            this.choose(lastStation);
        }
    }

    private static Component sortLabel() {
        Component name = tr(StorageList.sort().key());
        return StorageList.isTurned() ? name.copy().append(" \u2191") : name;
    }

    private void toggle(Open which) {
        this.open = this.open == which ? Open.NONE : which;
    }

    private void press(int button) {
        if (this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button);
        }
    }

    private void choose(Station station) {
        lastStation = station;
        this.tankRow = 0;
        this.menu.setStation(station);
        this.press(station.ordinal());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        this.ticks++;
        this.clearButton.visible = this.menu.station() == Station.CRAFTING;
    }

    // ---------------------------------------------------------------- the list of stored items

    private static List<StorageList.Sort> sorts() {
        return Arrays.stream(StorageList.Sort.values()).filter(StorageList.Sort::isAvailable).toList();
    }

    private boolean overSorts(double mouseX, double mouseY) {
        return this.open == Open.SORT && this.inside(SORT_X, 21, SORT_WIDTH + 14, sorts().size() * SORT_ROW + 4, mouseX, mouseY);
    }

    private boolean overFilters(double mouseX, double mouseY) {
        return this.open == Open.FILTER && this.inside(FILTER_X, FILTER_Y, FilterPanel.WIDTH, FilterPanel.HEIGHT, mouseX, mouseY);
    }

    private boolean inside(int x, int y, int width, int height, double mouseX, double mouseY) {
        double left = mouseX - this.leftPos - x;
        double top = mouseY - this.topPos - y;
        return left >= 0 && left < width && top >= 0 && top < height;
    }

    private int maxRow() {
        return Math.max(0, (this.list.visible().size() + COLUMNS - 1) / COLUMNS - ROWS);
    }

    private boolean overStorage(double mouseX, double mouseY) {
        return this.isHovering(STORAGE_X - 1, STORAGE_Y - 1, COLUMNS * 18, ROWS * 18, mouseX, mouseY);
    }

    /** The stored item under the mouse, or null. */
    public ItemResource storedAt(double mouseX, double mouseY) {
        StorageList.Stored stored = this.storedUnder(mouseX, mouseY);
        return stored == null ? null : stored.item();
    }

    private StorageList.Stored storedUnder(double mouseX, double mouseY) {
        if (!this.overStorage(mouseX, mouseY) || this.overSorts(mouseX, mouseY)) {
            return null;
        }
        int column = (int) (mouseX - this.leftPos - STORAGE_X + 1) / 18;
        int line = (int) (mouseY - this.topPos - STORAGE_Y + 1) / 18;
        int index = (this.row + line) * COLUMNS + Math.min(column, COLUMNS - 1);
        return index >= 0 && index < this.list.visible().size() ? this.list.visible().get(index) : null;
    }

    // ---------------------------------------------------------------- tanks

    private int tankKind() {
        Station station = this.menu.station();
        return station == Station.FLUID ? StoreType.FLUID : station == Station.GAS ? StoreType.GAS : -1;
    }

    private List<Map.Entry<Resource, Long>> tank(int kind) {
        List<Map.Entry<Resource, Long>> list = new ArrayList<>(this.menu.shown(kind).entrySet());
        list.sort(Comparator.comparing(entry -> name(entry.getKey()).getString()));
        this.tankRow = Math.clamp(this.tankRow, 0, Math.max(0, list.size() - TANK_ROWS));
        return list;
    }

    private boolean overTank(double mouseX, double mouseY) {
        return this.tankKind() >= 0 && this.isHovering(SIDE_X, STATION_Y + 12, SIDE_RIGHT - SIDE_X, TANK_ROWS * TANK_ROW_HEIGHT, mouseX, mouseY);
    }

    private Map.Entry<Resource, Long> tankUnder(double mouseX, double mouseY) {
        if (!this.overTank(mouseX, mouseY)) {
            return null;
        }
        List<Map.Entry<Resource, Long>> list = this.tank(this.tankKind());
        int index = this.tankRow + (int) (mouseY - this.topPos - STATION_Y - 12) / TANK_ROW_HEIGHT;
        return index >= 0 && index < list.size() ? list.get(index) : null;
    }

    // ---------------------------------------------------------------- input

    private Station tabUnder(double mouseX, double mouseY) {
        int x = SIDE_X;
        for (Station station : Station.values()) {
            if (this.menu.isInstalled(station)) {
                if (this.isHovering(x, TABS_Y, 17, 17, mouseX, mouseY)) {
                    return station;
                }
                x += 18;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        this.ownPress = false;
        if (!this.search.isMouseOver(event.x(), event.y())) {
            this.search.setFocused(false);
            this.setFocused(null);
        }
        boolean left = event.button() == 0;
        if (this.overSorts(event.x(), event.y())) {
            int line = Math.max(0, (int) (event.y() - this.topPos - 23) / SORT_ROW);
            if (line < sorts().size()) {
                this.list.setSort(sorts().get(line));
                this.sortButton.setMessage(sortLabel());
                this.row = 0;
            }
            this.open = Open.NONE;
            return this.own();
        }
        if (this.overFilters(event.x(), event.y())) {
            this.filters.click(event.x() - this.leftPos - FILTER_X, event.y() - this.topPos - FILTER_Y);
            this.row = 0;
            return this.own();
        }
        if (this.open == Open.SORT && !this.sortButton.isMouseOver(event.x(), event.y())) {
            this.open = Open.NONE;
        }
        if (left || event.button() == 1) {
            if (left && this.maxRow() > 0 && this.isHovering(SCROLL_X, STORAGE_Y - 1, 6, ROWS * 18, event.x(), event.y())) {
                this.draggingScroll = true;
                this.scrollTo(event.y());
                return this.own();
            }
            Station tab = this.tabUnder(event.x(), event.y());
            if (tab != null) {
                this.choose(tab);
                return this.own();
            }
            if (this.overStorage(event.x(), event.y())) {
                StorageList.Stored stored = this.storedUnder(event.x(), event.y());
                ModNetwork.Action action;
                if (!this.menu.getCarried().isEmpty()) {
                    action = left ? ModNetwork.Action.PUT_ALL : ModNetwork.Action.PUT_ONE;
                } else if (stored == null) {
                    return this.own();
                } else {
                    action = event.hasShiftDown() ? ModNetwork.Action.QUICK_MOVE : left ? ModNetwork.Action.TAKE_STACK : ModNetwork.Action.TAKE_HALF;
                }
                this.send(StoreType.ITEM, action, stored == null ? ItemResource.EMPTY : stored.item());
                return this.own();
            }
            if (this.overTank(event.x(), event.y())) {
                Map.Entry<Resource, Long> entry = this.tankUnder(event.x(), event.y());
                if (!this.menu.getCarried().isEmpty()) {
                    this.send(this.tankKind(), ModNetwork.Action.PUT_ALL,
                            entry == null ? StoreType.byKind(this.tankKind()).empty() : entry.getKey());
                }
                return this.own();
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private boolean own() {
        this.ownPress = true;
        return true;
    }

    private void send(int kind, ModNetwork.Action action, Resource resource) {
        ClientPacketDistributor.sendToServer(new ModNetwork.Click(this.menu.containerId, kind, action, resource));
    }

    private void scrollTo(double mouseY) {
        double part = (mouseY - this.topPos - STORAGE_Y - 6) / (ROWS * 18 - 14);
        this.row = Math.clamp(Math.round(part * this.maxRow()), 0, this.maxRow());
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.draggingScroll) {
            this.scrollTo(event.y());
        }
        return this.ownPress || super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.draggingScroll = false;
        if (this.ownPress) {
            this.ownPress = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.overFilters(mouseX, mouseY)) {
            this.filters.scroll((int) Math.signum(scrollY));
            return true;
        }
        if (this.overTank(mouseX, mouseY)) {
            this.tankRow -= (int) Math.signum(scrollY);
            this.tank(this.tankKind());
            return true;
        }
        if (this.isHovering(0, STORAGE_Y, SIDE_X - 4, ROWS * 18, mouseX, mouseY)) {
            this.row = Math.clamp(this.row - (int) Math.signum(scrollY), 0, this.maxRow());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        // While typing, keys such as E go to the search box instead of closing the screen.
        if (this.search.canConsumeInput() && !event.isEscape()) {
            this.search.keyPressed(event);
            return true;
        }
        if (event.isEscape() && this.open != Open.NONE) {
            this.open = Open.NONE;
            return true;
        }
        return super.keyPressed(event);
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        this.list.update(this.ticks);
        this.row = Math.clamp(this.row, 0, this.maxRow());
        int x = this.leftPos;
        int y = this.topPos;
        panel(graphics, x, y, WIDTH, HEIGHT);
        graphics.fill(x + SIDE_X - 5, y + 6, x + SIDE_X - 4, y + HEIGHT - 6, EDGE_DIM);
        graphics.fill(x + SIDE_X, y + PARTS_Y - 16, x + SIDE_RIGHT, y + PARTS_Y - 15, EDGE_DIM);

        this.drawStored(graphics, mouseX, mouseY);
        for (Slot slot : this.menu.slots) {
            if (slot.isActive()) {
                slot(graphics, x + slot.x - 1, y + slot.y - 1, slot.index == 0 ? EDGE : SLOT_EDGE);
            }
        }
        this.drawTabs(graphics, mouseX, mouseY);
        this.drawStation(graphics, mouseX, mouseY);

        graphics.text(this.font, tr("crystal"), x + SIDE_X, y + PARTS_Y - 11, TEXT, false);
        Component upgrades = tr("upgrades");
        graphics.text(this.font, upgrades, x + SIDE_RIGHT - this.font.width(upgrades), y + PARTS_Y - 11, TEXT, false);
        this.drawCapacity(graphics);
    }

    private void drawStored(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x = this.leftPos + STORAGE_X;
        int y = this.topPos + STORAGE_Y;
        StorageList.Stored hovered = this.storedUnder(mouseX, mouseY);
        for (int i = 0; i < ROWS * COLUMNS; i++) {
            int slotX = x + i % COLUMNS * 18;
            int slotY = y + i / COLUMNS * 18;
            slot(graphics, slotX - 1, slotY - 1, SLOT_EDGE);
            int index = this.row * COLUMNS + i;
            if (index < this.list.visible().size()) {
                StorageList.Stored stored = this.list.visible().get(index);
                graphics.item(stored.icon(), slotX, slotY);
                graphics.itemDecorations(this.font, stored.icon(), slotX, slotY, "");
                drawAmount(graphics, shortNumber(this.list.amount(stored)), slotX + 16, slotY + 16);
                if (stored == hovered) {
                    graphics.fill(slotX, slotY, slotX + 16, slotY + 16, HOVER);
                }
            }
        }
        // Scroll bar.
        int barX = this.leftPos + SCROLL_X;
        int height = ROWS * 18;
        graphics.fill(barX, y - 1, barX + 5, y - 1 + height, WELL);
        if (this.maxRow() > 0) {
            int thumb = y - 1 + (height - 14) * this.row / this.maxRow();
            graphics.fill(barX, thumb, barX + 5, thumb + 14, EDGE);
        }
        if (this.menu.crystalSum().maxTypes() == 0) {
            graphics.fill(x - 1, y + 43, x + COLUMNS * 18 - 1, y + 62, PANEL);
            graphics.centeredText(this.font, tr("no_crystal"), x + COLUMNS * 9, y + 48, TEXT);
        } else if (this.list.visible().isEmpty() && this.filters.isFiltering()) {
            graphics.fill(x - 1, y + 43, x + COLUMNS * 18 - 1, y + 62, PANEL);
            graphics.centeredText(this.font, tr("filter.nothing"), x + COLUMNS * 9, y + 48, TEXT);
        }
    }

    /** Small numbers in the corner of the item, so large amounts fit. */
    private void drawAmount(GuiGraphicsExtractor graphics, String amount, int right, int bottom) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(right, bottom);
        graphics.pose().scale(0.6F, 0.6F);
        graphics.text(this.font, amount, -this.font.width(amount) + 1, -8, WHITE, true);
        graphics.pose().popMatrix();
    }

    private void drawTabs(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x = this.leftPos + SIDE_X;
        int y = this.topPos + TABS_Y;
        for (Station station : Station.values()) {
            if (!this.menu.isInstalled(station)) {
                continue;
            }
            boolean chosen = station == this.menu.station();
            graphics.fill(x, y, x + 17, y + 17, chosen ? EDGE_DIM : WELL);
            if (chosen) {
                graphics.fill(x, y + 16, x + 17, y + 17, EDGE);
            }
            for (int i = TerminalBlockEntity.UPGRADE_START; i < TerminalBlockEntity.PARTS; i++) {
                ItemStack part = this.menu.parts().getItem(i);
                if (Station.of(part) == station) {
                    graphics.fakeItem(part, x, y);
                    break;
                }
            }
            x += 18;
        }
    }

    private void drawStation(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x = this.leftPos + SIDE_X;
        int y = this.topPos + STATION_Y;
        Station station = this.menu.station();
        if (station == null) {
            graphics.textWithWordWrap(this.font, tr("no_upgrades"), x, y + 2, SIDE_RIGHT - SIDE_X, HINT, false);
            return;
        }
        graphics.text(this.font, station.title(), x, y + 2, TEXT, false);
        if (station == Station.CRAFTING) {
            drawArrow(graphics, x + 62, y + 36, 14, 100);
        } else if (station.cooks()) {
            drawArrow(graphics, x + 40, y + 36, 24, this.menu.cookProgress(station));
            int flame = this.menu.cookFlame(station);
            graphics.fill(x + 17, y + 34, x + 27, y + 46, WELL);
            if (flame > 0) {
                int height = Math.max(1, 12 * flame / 100);
                graphics.fill(x + 17, y + 46 - height, x + 27, y + 46, FLAME);
            }
            graphics.text(this.font, tr("fuel"), x + 34, y + 54, HINT, false);
            int speed = TerminalBlockEntity.count(this.menu.parts(), station);
            graphics.textWithWordWrap(this.font, tr("cook_hint", speed), x, y + 72, SIDE_RIGHT - SIDE_X, HINT, false);
        } else {
            this.drawTank(graphics, x, y + 12, this.tankKind(), mouseX, mouseY);
        }
    }

    private void drawTank(GuiGraphicsExtractor graphics, int x, int y, int kind, int mouseX, int mouseY) {
        List<Map.Entry<Resource, Long>> list = this.tank(kind);
        int width = SIDE_RIGHT - SIDE_X;
        graphics.fill(x, y, x + width, y + TANK_ROWS * TANK_ROW_HEIGHT, WELL);
        if (list.isEmpty()) {
            graphics.textWithWordWrap(this.font, tr("tank_empty"), x + 4, y + 5, width - 8, HINT, false);
        }
        Map.Entry<Resource, Long> hovered = this.tankUnder(mouseX, mouseY);
        for (int i = 0; i < TANK_ROWS && this.tankRow + i < list.size(); i++) {
            Map.Entry<Resource, Long> entry = list.get(this.tankRow + i);
            int rowY = y + i * TANK_ROW_HEIGHT;
            if (hovered != null && hovered.getKey().equals(entry.getKey())) {
                graphics.fill(x, rowY, x + width, rowY + TANK_ROW_HEIGHT - 1, HOVER);
            }
            icon(graphics, entry.getKey(), x + 1, rowY + 1);
            graphics.text(this.font, this.font.plainSubstrByWidth(name(entry.getKey()).getString(), width - 22), x + 20, rowY + 1, WHITE, false);
            graphics.text(this.font, buckets(entry.getValue()), x + 20, rowY + 10, TEXT, false);
        }
    }

    /** Types in use, how much fits in a slot, and how full it all is, for the crystals that show. */
    private void drawCapacity(GuiGraphicsExtractor graphics) {
        DriveStats.Sum sum = DriveStats.Sum.of(this.menu.visibleCrystals());
        if (sum.maxTypes() == 0) {
            return;
        }
        int x = this.leftPos + SIDE_X;
        int y = this.topPos + PARTS_Y + 39;
        int width = SIDE_RIGHT - SIDE_X;
        fitted(graphics, this.font, tr("types", exact(sum.types()), exact(sum.maxTypes())), x, y, width, TEXT);
        bar(graphics, x, y + 9, width, 3, (double) sum.types() / sum.maxTypes());
        fitted(graphics, this.font, tr("each", stacks(sum.unitsPerType())), x, y + 15, width, TEXT);
        Component full = tr("full", percent(sum.fullness()));
        fitted(graphics, this.font, full, x, y + 25, width, TEXT);
        bar(graphics, x, y + 34, width, 3, sum.fullness());
    }

    /** Exact up to a million, shortened above. */
    static String stacks(long stacks) {
        return stacks < 1_000_000 ? exact(stacks) : shortNumber(stacks);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, TEXT, false);
    }

    /** The menus go on top of everything else. */
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (this.filters.isFiltering()) {
            graphics.outline(this.filterButton.getX(), this.filterButton.getY(), this.filterButton.getWidth(), this.filterButton.getHeight(), FLAME);
        }
        if (this.open == Open.SORT) {
            graphics.nextStratum();
            this.drawSorts(graphics, mouseX, mouseY);
        } else if (this.open == Open.FILTER) {
            graphics.nextStratum();
            this.filters.draw(graphics, this.font, this.leftPos + FILTER_X, this.topPos + FILTER_Y, mouseX, mouseY);
        }
    }

    private void drawSorts(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x = this.leftPos + SORT_X;
        int y = this.topPos + 21;
        int width = SORT_WIDTH + 14;
        List<StorageList.Sort> sorts = sorts();
        graphics.fill(x, y, x + width, y + sorts.size() * SORT_ROW + 4, MENU);
        graphics.outline(x, y, width, sorts.size() * SORT_ROW + 4, EDGE);
        for (int i = 0; i < sorts.size(); i++) {
            int rowY = y + 2 + i * SORT_ROW;
            if (this.inside(SORT_X, 23 + i * SORT_ROW, width, SORT_ROW, mouseX, mouseY)) {
                graphics.fill(x + 2, rowY, x + width - 2, rowY + SORT_ROW, HOVER);
            }
            boolean chosen = sorts.get(i) == StorageList.sort();
            graphics.text(this.font, chosen ? sortLabel() : tr(sorts.get(i).key()), x + 5, rowY + 2, chosen ? WHITE : TEXT, false);
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (this.overSorts(mouseX, mouseY) || this.overFilters(mouseX, mouseY)) {
            return;
        }
        super.extractTooltip(graphics, mouseX, mouseY);
        if (!this.menu.getCarried().isEmpty()) {
            return;
        }
        StorageList.Stored stored = this.storedUnder(mouseX, mouseY);
        Station tab = this.tabUnder(mouseX, mouseY);
        Map.Entry<Resource, Long> tank = this.tankUnder(mouseX, mouseY);
        if (stored != null) {
            List<Component> lines = new ArrayList<>(this.getTooltipFromContainerItem(stored.icon()));
            lines.add(tr("stored", exact(this.list.amount(stored)), exact(this.list.capacity(stored))).copy().withColor(TEXT));
            if (stored.emc() > 0) {
                lines.add(tr("emc", exact(stored.emc())).copy().withColor(TEXT));
            }
            graphics.setTooltipForNextFrame(this.font, lines, stored.icon().getTooltipImage(), stored.icon(), mouseX, mouseY);
        } else if (tab != null) {
            graphics.setTooltipForNextFrame(this.font, tab.title(), mouseX, mouseY);
        } else if (tank != null) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(name(tank.getKey()),
                    Component.literal(exact(tank.getValue()) + " mB").withColor(TEXT),
                    tr("tank_hint").copy().withColor(HINT)), mouseX, mouseY);
        }
    }

    // ---------------------------------------------------------------- helpers

    /** An arrow whose shaft fills up from the left. */
    private static void drawArrow(GuiGraphicsExtractor graphics, int x, int y, int length, int percent) {
        graphics.fill(x, y + 3, x + length - 4, y + 5, EDGE_DIM);
        graphics.fill(x, y + 3, x + (length - 4) * percent / 100, y + 5, EDGE);
        for (int i = 0; i < 4; i++) {
            graphics.fill(x + length - 4 + i, y + i, x + length - 3 + i, y + 8 - i, percent >= 100 ? EDGE : EDGE_DIM);
        }
    }
}
