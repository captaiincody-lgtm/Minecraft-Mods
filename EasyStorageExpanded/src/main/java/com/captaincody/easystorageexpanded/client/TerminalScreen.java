package com.captaincody.easystorageexpanded.client;

import static com.captaincody.easystorageexpanded.menu.TerminalMenu.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.captaincody.easystorageexpanded.block.Station;
import com.captaincody.easystorageexpanded.block.TerminalBlockEntity;
import com.captaincody.easystorageexpanded.menu.TerminalMenu;
import com.captaincody.easystorageexpanded.net.ModNetwork;
import com.captaincody.easystorageexpanded.storage.GasSupport;
import com.captaincody.easystorageexpanded.storage.StoreItem;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;

/**
 * The terminal's screen: stored items and the player's inventory on the left; the chosen station, the crystal and the
 * upgrades on the right. It is see-through blue like the block's own screen, and drawn in code.
 */
public class TerminalScreen extends AbstractContainerScreen<TerminalMenu> {
    private static final int PANEL = 0xE00A1626;
    private static final int WELL = 0x90040A14;
    private static final int EDGE = 0xFF2F8FE0;
    private static final int EDGE_DIM = 0xFF1D4A78;
    private static final int SLOT_FILL = 0xFF10243C;
    private static final int SLOT_EDGE = 0xFF27527D;
    private static final int HOVER = 0x6060B8FF;
    private static final int TEXT = 0xFF8AD0FF;
    private static final int HINT = 0xFF5C93BF;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int FLAME = 0xFFFF9A3C;

    private static final int TANK_ROWS = 4;
    private static final int TANK_ROW_HEIGHT = 19;
    private static final int TABS_Y = 20;
    private static final int SIDE_RIGHT = WIDTH - 8;
    private static final int SCROLL_X = STORAGE_X + COLUMNS * 18 + 2;

    private record Stored(ItemResource item, ItemStack icon, String name, long amount) {}

    // Remembered between openings, until the game closes.
    private static boolean sortByAmount;
    private static Station lastStation;

    private EditBox search;
    private Button sortButton;
    private Button clearButton;
    private List<Stored> visible = List.of();
    private int builtVersion = -1;
    private int row;
    private int tankRow;
    private boolean draggingScroll;
    private boolean ownPress;

    public TerminalScreen(TerminalMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        this.inventoryLabelX = STORAGE_X;
        this.inventoryLabelY = INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        String typed = this.search == null ? "" : this.search.getValue();
        this.search = new EditBox(this.font, this.leftPos + STORAGE_X, this.topPos + 7, 126, 13, Component.translatable("gui.easystorageexpanded.search"));
        this.search.setHint(Component.translatable("gui.easystorageexpanded.search").withColor(HINT));
        this.search.setMaxLength(60);
        this.search.setTextColor(WHITE);
        this.search.setValue(typed);
        this.search.setResponder(text -> {
            this.row = 0;
            this.builtVersion = -1;
        });
        this.addRenderableWidget(this.search);
        this.sortButton = this.addRenderableWidget(Button.builder(this.sortLabel(), button -> {
            sortByAmount = !sortByAmount;
            this.builtVersion = -1;
            button.setMessage(this.sortLabel());
        }).pos(this.leftPos + STORAGE_X + 130, this.topPos + 6).size(42, 15)
                .tooltip(Tooltip.create(Component.translatable("gui.easystorageexpanded.sort"))).build());
        this.clearButton = this.addRenderableWidget(Button.builder(Component.literal("x"), button -> this.press(BUTTON_CLEAR_GRID))
                .pos(this.leftPos + SIDE_X + 84, this.topPos + STATION_Y + 58).size(12, 12)
                .tooltip(Tooltip.create(Component.translatable("gui.easystorageexpanded.clear_grid"))).build());
        this.clearButton.visible = false;
        if (lastStation != null) {
            this.choose(lastStation);
        }
    }

    private Component sortLabel() {
        return Component.translatable(sortByAmount ? "gui.easystorageexpanded.sort.amount" : "gui.easystorageexpanded.sort.name");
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
        this.clearButton.visible = this.menu.station() == Station.CRAFTING;
    }

    // ---------------------------------------------------------------- the list of stored items

    private void rebuild() {
        if (this.builtVersion == this.menu.shownVersion()) {
            return;
        }
        this.builtVersion = this.menu.shownVersion();
        String query = this.search.getValue().trim().toLowerCase(Locale.ROOT);
        List<Stored> list = new ArrayList<>();
        for (Map.Entry<Resource, Long> entry : this.menu.shown(StoreType.ITEM).entrySet()) {
            if (entry.getKey() instanceof ItemResource item) {
                ItemStack icon = item.toStack();
                String name = icon.getHoverName().getString();
                String mod = BuiltInRegistries.ITEM.getKey(item.getItem()).getNamespace();
                boolean matches = query.startsWith("@") ? mod.contains(query.substring(1)) : name.toLowerCase(Locale.ROOT).contains(query);
                if (matches) {
                    list.add(new Stored(item, icon, name, entry.getValue()));
                }
            }
        }
        Comparator<Stored> byName = Comparator.comparing(Stored::name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(stored -> stored.item().hashCode());
        list.sort(sortByAmount ? Comparator.comparingLong(Stored::amount).reversed().thenComparing(byName) : byName);
        this.visible = list;
        this.row = Math.clamp(this.row, 0, this.maxRow());
    }

    private int maxRow() {
        return Math.max(0, (this.visible.size() + COLUMNS - 1) / COLUMNS - ROWS);
    }

    private boolean overStorage(double mouseX, double mouseY) {
        return this.isHovering(STORAGE_X - 1, STORAGE_Y - 1, COLUMNS * 18, ROWS * 18, mouseX, mouseY);
    }

    /** The stored item under the mouse, or null. */
    public ItemResource storedAt(double mouseX, double mouseY) {
        Stored stored = this.storedUnder(mouseX, mouseY);
        return stored == null ? null : stored.item();
    }

    private Stored storedUnder(double mouseX, double mouseY) {
        if (!this.overStorage(mouseX, mouseY)) {
            return null;
        }
        int column = (int) (mouseX - this.leftPos - STORAGE_X + 1) / 18;
        int line = (int) (mouseY - this.topPos - STORAGE_Y + 1) / 18;
        int index = (this.row + line) * COLUMNS + Math.min(column, COLUMNS - 1);
        return index >= 0 && index < this.visible.size() ? this.visible.get(index) : null;
    }

    // ---------------------------------------------------------------- tanks

    private int tankKind() {
        Station station = this.menu.station();
        return station == Station.FLUID ? StoreType.FLUID : station == Station.GAS ? StoreType.GAS : -1;
    }

    private List<Map.Entry<Resource, Long>> tank(int kind) {
        List<Map.Entry<Resource, Long>> list = new ArrayList<>(this.menu.shown(kind).entrySet());
        list.sort(Comparator.comparing(entry -> tankName(entry.getKey()).getString()));
        this.tankRow = Math.clamp(this.tankRow, 0, Math.max(0, list.size() - TANK_ROWS));
        return list;
    }

    private static Component tankName(Resource resource) {
        return resource instanceof FluidResource fluid ? fluid.getHoverName() : GasSupport.name(resource);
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
                Stored stored = this.storedUnder(event.x(), event.y());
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
        return super.keyPressed(event);
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        this.rebuild();
        int x = this.leftPos;
        int y = this.topPos;
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, PANEL);
        graphics.outline(x, y, WIDTH, HEIGHT, EDGE);
        graphics.fill(x + SIDE_X - 5, y + 6, x + SIDE_X - 4, y + HEIGHT - 6, EDGE_DIM);
        graphics.fill(x + SIDE_X, y + PARTS_Y - 16, x + SIDE_RIGHT, y + PARTS_Y - 15, EDGE_DIM);

        this.drawStored(graphics, mouseX, mouseY);
        for (Slot slot : this.menu.slots) {
            if (slot.isActive()) {
                drawSlot(graphics, x + slot.x - 1, y + slot.y - 1, slot.index == 0 ? EDGE : SLOT_EDGE);
            }
        }
        this.drawTabs(graphics, mouseX, mouseY);
        this.drawStation(graphics, mouseX, mouseY);

        graphics.text(this.font, Component.translatable("gui.easystorageexpanded.crystal"), x + SIDE_X, y + PARTS_Y - 11, TEXT, false);
        Component upgrades = Component.translatable("gui.easystorageexpanded.upgrades");
        graphics.text(this.font, upgrades, x + SIDE_RIGHT - this.font.width(upgrades), y + PARTS_Y - 11, TEXT, false);
        this.drawCapacity(graphics);
    }

    private void drawStored(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x = this.leftPos + STORAGE_X;
        int y = this.topPos + STORAGE_Y;
        Stored hovered = this.storedUnder(mouseX, mouseY);
        for (int i = 0; i < ROWS * COLUMNS; i++) {
            int slotX = x + i % COLUMNS * 18;
            int slotY = y + i / COLUMNS * 18;
            drawSlot(graphics, slotX - 1, slotY - 1, SLOT_EDGE);
            int index = this.row * COLUMNS + i;
            if (index < this.visible.size()) {
                Stored stored = this.visible.get(index);
                graphics.item(stored.icon(), slotX, slotY);
                graphics.itemDecorations(this.font, stored.icon(), slotX, slotY, "");
                drawAmount(graphics, shortNumber(stored.amount()), slotX + 16, slotY + 16);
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
        if (this.menu.parts().getItem(TerminalBlockEntity.CRYSTAL_SLOT).isEmpty()) {
            graphics.fill(x - 1, y + 43, x + COLUMNS * 18 - 1, y + 62, PANEL);
            graphics.centeredText(this.font, Component.translatable("gui.easystorageexpanded.no_crystal"), x + COLUMNS * 9, y + 48, TEXT);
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
        graphics.text(this.font, this.title, this.leftPos + SIDE_X, this.topPos + 8, TEXT, false);
    }

    private void drawStation(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x = this.leftPos + SIDE_X;
        int y = this.topPos + STATION_Y;
        Station station = this.menu.station();
        if (station == null) {
            graphics.textWithWordWrap(this.font, Component.translatable("gui.easystorageexpanded.no_upgrades"), x, y + 2, SIDE_RIGHT - SIDE_X, HINT, false);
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
            graphics.text(this.font, Component.translatable("gui.easystorageexpanded.fuel"), x + 34, y + 54, HINT, false);
            int speed = TerminalBlockEntity.count(this.menu.parts(), station);
            graphics.textWithWordWrap(this.font, Component.translatable("gui.easystorageexpanded.cook_hint", speed), x, y + 72, SIDE_RIGHT - SIDE_X, HINT, false);
        } else {
            this.drawTank(graphics, x, y + 12, this.tankKind(), mouseX, mouseY);
        }
    }

    private void drawTank(GuiGraphicsExtractor graphics, int x, int y, int kind, int mouseX, int mouseY) {
        List<Map.Entry<Resource, Long>> list = this.tank(kind);
        int width = SIDE_RIGHT - SIDE_X;
        graphics.fill(x, y, x + width, y + TANK_ROWS * TANK_ROW_HEIGHT, WELL);
        if (list.isEmpty()) {
            graphics.textWithWordWrap(this.font, Component.translatable("gui.easystorageexpanded.tank_empty"), x + 4, y + 5, width - 8, HINT, false);
        }
        Map.Entry<Resource, Long> hovered = this.tankUnder(mouseX, mouseY);
        for (int i = 0; i < TANK_ROWS && this.tankRow + i < list.size(); i++) {
            Map.Entry<Resource, Long> entry = list.get(this.tankRow + i);
            int rowY = y + i * TANK_ROW_HEIGHT;
            if (hovered != null && hovered.getKey().equals(entry.getKey())) {
                graphics.fill(x, rowY, x + width, rowY + TANK_ROW_HEIGHT - 1, HOVER);
            }
            if (entry.getKey() instanceof FluidResource fluid) {
                graphics.fakeItem(new ItemStack(fluid.getFluid().getBucket()), x + 1, rowY + 1);
            } else {
                graphics.fill(x + 3, rowY + 3, x + 15, rowY + 15, GasSupport.color(entry.getKey()));
                graphics.outline(x + 2, rowY + 2, 14, 14, SLOT_EDGE);
            }
            graphics.text(this.font, this.font.plainSubstrByWidth(tankName(entry.getKey()).getString(), width - 22), x + 20, rowY + 1, WHITE, false);
            graphics.text(this.font, buckets(entry.getValue()), x + 20, rowY + 10, TEXT, false);
        }
    }

    /** How many of the crystal's item types are in use, as a bar with numbers. */
    private void drawCapacity(GuiGraphicsExtractor graphics) {
        if (!(this.menu.parts().getItem(TerminalBlockEntity.CRYSTAL_SLOT).getItem() instanceof StoreItem crystal)) {
            return;
        }
        int used = this.menu.shown(StoreType.ITEM).size();
        int max = StoreType.maxTypes(StoreType.ITEM, crystal.tier());
        int x = this.leftPos + SIDE_X;
        int y = this.topPos + PARTS_Y + 42;
        int width = SIDE_RIGHT - SIDE_X;
        graphics.text(this.font, Component.translatable("gui.easystorageexpanded.types", used, max), x, y, TEXT, false);
        graphics.fill(x, y + 11, x + width, y + 15, WELL);
        graphics.fill(x, y + 11, x + Math.min(width, (used * width + max - 1) / max), y + 15, used >= max ? FLAME : EDGE);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, TEXT, false);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        if (!this.menu.getCarried().isEmpty()) {
            return;
        }
        Stored stored = this.storedUnder(mouseX, mouseY);
        Station tab = this.tabUnder(mouseX, mouseY);
        Map.Entry<Resource, Long> tank = this.tankUnder(mouseX, mouseY);
        if (stored != null) {
            List<Component> lines = new ArrayList<>(this.getTooltipFromContainerItem(stored.icon()));
            lines.add(Component.translatable("gui.easystorageexpanded.stored", String.format("%,d", stored.amount())).withColor(TEXT));
            graphics.setTooltipForNextFrame(this.font, lines, stored.icon().getTooltipImage(), stored.icon(), mouseX, mouseY);
        } else if (tab != null) {
            graphics.setTooltipForNextFrame(this.font, tab.title(), mouseX, mouseY);
        } else if (tank != null) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(tankName(tank.getKey()),
                    Component.literal(String.format("%,d mB", tank.getValue())).withColor(TEXT),
                    Component.translatable("gui.easystorageexpanded.tank_hint").withColor(HINT)), mouseX, mouseY);
        }
    }

    // ---------------------------------------------------------------- helpers

    private static void drawSlot(GuiGraphicsExtractor graphics, int x, int y, int edge) {
        graphics.fill(x, y, x + 18, y + 18, edge);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_FILL);
    }

    /** An arrow whose shaft fills up from the left. */
    private static void drawArrow(GuiGraphicsExtractor graphics, int x, int y, int length, int percent) {
        graphics.fill(x, y + 3, x + length - 4, y + 5, EDGE_DIM);
        graphics.fill(x, y + 3, x + (length - 4) * percent / 100, y + 5, EDGE);
        for (int i = 0; i < 4; i++) {
            graphics.fill(x + length - 4 + i, y + i, x + length - 3 + i, y + 8 - i, percent >= 100 ? EDGE : EDGE_DIM);
        }
    }

    static String shortNumber(long amount) {
        if (amount < 1000) {
            return Long.toString(amount);
        }
        String[] units = {"K", "M", "B", "T"};
        double value = amount;
        int unit = -1;
        while (value >= 1000 && unit < units.length - 1) {
            value /= 1000;
            unit++;
        }
        // Round down, so 9,999 never looks like more than there is.
        return value < 10 ? String.format(Locale.ROOT, "%.1f%s", Math.floor(value * 10) / 10, units[unit]) : (long) value + units[unit];
    }

    private static String buckets(long millibuckets) {
        return millibuckets < 1000 ? millibuckets + " mB" : shortNumber(millibuckets / 1000) + " B";
    }
}
