package com.captaincody.easystorageexpanded.client;

import static com.captaincody.easystorageexpanded.client.Ui.*;

import java.util.ArrayList;
import java.util.List;

import com.captaincody.easystorageexpanded.menu.DriveStats;
import com.captaincody.easystorageexpanded.menu.TerminalMenu;
import com.captaincody.easystorageexpanded.net.ModNetwork;
import com.captaincody.easystorageexpanded.registry.ModItems;
import com.captaincody.easystorageexpanded.storage.StoreItem;
import com.captaincody.easystorageexpanded.storage.StoreType;
import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.transfer.resource.Resource;

/**
 * Detailed statistics. Every crystal and tank is listed on the left; the right side shows the numbers of the chosen one, or
 * of all crystals together. The terminal stays open behind it, so everything here is live.
 */
public class CrystalDriveScreen extends Screen {
    private static final int WIDTH = TerminalMenu.WIDTH;
    private static final int HEIGHT = TerminalMenu.HEIGHT;
    private static final int LIST_X = 8;
    private static final int LIST_Y = 24;
    private static final int LIST_WIDTH = 110;
    private static final int ROW = 22;
    private static final int ROWS = 9;
    private static final int INFO_X = 128;
    private static final int INFO_WIDTH = WIDTH - INFO_X - 8;
    private static final int TABS_Y = 111;
    private static final int LINES_Y = 127;
    private static final int LINE = 19;
    private static final int LINES = 5;

    private enum Tab { MOST, FULLEST, MODS }

    private static Tab tab = Tab.MOST;

    private final TerminalScreen terminal;
    private final TerminalMenu menu;
    private final List<Button> tabButtons = new ArrayList<>();
    private int chosen = DriveStats.ALL;
    /** Names the chosen crystal or tank. */
    private EditBox name;
    private DriveStats.Drive named;
    private int scroll;
    private int lineScroll;
    private int left;
    private int top;

    CrystalDriveScreen(TerminalScreen terminal) {
        super(tr("drive"));
        this.terminal = terminal;
        this.menu = terminal.getMenu();
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> this.onClose())
                .pos(this.left + WIDTH - 58, this.top + 5).size(50, 14).build());
        int width = INFO_WIDTH / Tab.values().length;
        this.tabButtons.clear();
        for (Tab each : Tab.values()) {
            this.tabButtons.add(this.addRenderableWidget(Button.builder(tr("drive.tab." + each.name().toLowerCase(java.util.Locale.ROOT)), button -> {
                tab = each;
                this.lineScroll = 0;
                this.showTab();
            }).pos(this.left + INFO_X + each.ordinal() * width, this.top + TABS_Y).size(width - 1, 13).build()));
        }
        this.showTab();
        this.name = this.addRenderableWidget(new EditBox(this.font, this.left + INFO_X, this.top + LIST_Y - 3, INFO_WIDTH, 13, tr("drive.name")));
        this.name.setMaxLength(StoreItem.MAX_NAME);
        this.name.setTooltip(Tooltip.create(tr("drive.rename")));
        this.named = null;
        this.showName();
        this.inspect(this.chosen);
    }

    /** The tab that is showing can't be pressed again. */
    private void showTab() {
        for (Tab each : Tab.values()) {
            this.tabButtons.get(each.ordinal()).active = each != tab;
        }
    }

    private DriveStats.Drive drive() {
        List<DriveStats.Drive> drives = this.menu.drives();
        return this.chosen >= 0 && this.chosen < drives.size() ? drives.get(this.chosen) : null;
    }

    /** Puts the name of the chosen crystal in the box, unless the player is typing in it. */
    private void showName() {
        DriveStats.Drive drive = this.drive();
        this.name.visible = drive != null;
        boolean same = drive != null && this.named != null && drive.id().equals(this.named.id());
        if (same && this.name.isFocused()) {
            return;
        }
        if (drive != null && !(same && drive.name().equals(this.named.name()))) {
            this.name.setValue(drive.name());
            this.name.setHint(stack(drive).getHoverName().copy().withColor(HINT));
        }
        this.named = drive;
    }

    /** Sends the new name, if there is one. */
    private void saveName() {
        if (this.named != null && !this.name.getValue().strip().equals(this.named.name())) {
            ClientPacketDistributor.sendToServer(new ModNetwork.Rename(this.menu.containerId, this.named.id(), this.name.getValue()));
        }
        this.name.setFocused(false);
        this.setFocused(null);
    }

    private void inspect(int drive) {
        this.chosen = drive;
        ClientPacketDistributor.sendToServer(new ModNetwork.Inspect(this.menu.containerId, drive));
    }

    @Override
    public void onClose() {
        this.saveName();
        this.inspect(DriveStats.NONE);
        this.minecraft.setScreen(this.terminal);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** The inventory key goes back too, as on the terminal itself. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.name.canConsumeInput() && !event.isEscape()) {
            if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER) {
                this.saveName();
            } else {
                this.name.keyPressed(event);
            }
            return true;
        }
        if (this.minecraft.options.keyInventory.matches(event)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void tick() {
        super.tick();
        // The crystal being looked at was taken out.
        if (this.chosen >= this.menu.drives().size()) {
            this.inspect(DriveStats.ALL);
        }
        this.showName();
    }

    // ---------------------------------------------------------------- input

    private int maxScroll() {
        return Math.max(0, this.menu.drives().size() + 1 - ROWS);
    }

    private int maxLineScroll() {
        ModNetwork.Detail detail = this.detail();
        int lines = detail == null ? 0 : tab == Tab.MODS ? detail.mods().size() : detail.most().size();
        return Math.max(0, lines - LINES);
    }

    private boolean over(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= this.left + x && mouseX < this.left + x + width && mouseY >= this.top + y && mouseY < this.top + y + height;
    }

    /** The list row under the mouse as a drive number, or {@link DriveStats#NONE}. The first row is all crystals. */
    private int rowUnder(double mouseX, double mouseY) {
        if (!this.over(mouseX, mouseY, LIST_X, LIST_Y, LIST_WIDTH, ROWS * ROW)) {
            return DriveStats.NONE;
        }
        int drive = this.scroll + (int) (mouseY - this.top - LIST_Y) / ROW - 1;
        return drive < this.menu.drives().size() ? drive : DriveStats.NONE;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.name.isFocused() && !this.name.isMouseOver(event.x(), event.y())) {
            this.saveName();
        }
        int row = this.rowUnder(event.x(), event.y());
        if (event.button() == 0 && row != DriveStats.NONE) {
            this.lineScroll = 0;
            this.inspect(row);
            this.showName();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int step = (int) Math.signum(scrollY);
        if (mouseX < this.left + INFO_X - 4) {
            this.scroll = Math.clamp(this.scroll - step, 0, this.maxScroll());
        } else {
            this.lineScroll = Math.clamp(this.lineScroll - step, 0, this.maxLineScroll());
        }
        return true;
    }

    // ---------------------------------------------------------------- drawing

    /** The lists for the chosen drive, or null while waiting for them. */
    private ModNetwork.Detail detail() {
        ModNetwork.Detail detail = this.menu.detail();
        return detail != null && detail.drive() == this.chosen ? detail : null;
    }

    private static ItemStack stack(DriveStats.Drive drive) {
        return new ItemStack((switch (drive.kind()) {
            case StoreType.ITEM -> ModItems.CRYSTALS;
            case StoreType.FLUID -> ModItems.FLUID_TANKS;
            default -> ModItems.GAS_TANKS;
        }).get(drive.tier() - 1).get());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        panel(graphics, this.left, this.top, WIDTH, HEIGHT);
        graphics.fill(this.left + INFO_X - 5, this.top + LIST_Y, this.left + INFO_X - 4, this.top + HEIGHT - 8, EDGE_DIM);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.text(this.font, this.title, this.left + LIST_X, this.top + 8, TEXT, false);
        this.scroll = Math.clamp(this.scroll, 0, this.maxScroll());
        this.lineScroll = Math.clamp(this.lineScroll, 0, this.maxLineScroll());
        this.drawList(graphics, mouseX, mouseY);
        this.drawNumbers(graphics);
        this.drawLines(graphics, mouseX, mouseY);
    }

    private void drawList(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        List<DriveStats.Drive> drives = this.menu.drives();
        int hovered = this.rowUnder(mouseX, mouseY);
        int x = this.left + LIST_X;
        for (int i = 0; i < ROWS && this.scroll + i <= drives.size(); i++) {
            int number = this.scroll + i - 1;
            int y = this.top + LIST_Y + i * ROW;
            graphics.fill(x, y, x + LIST_WIDTH, y + ROW - 1, number == this.chosen ? EDGE_DIM : WELL);
            if (number == hovered) {
                graphics.outline(x, y, LIST_WIDTH, ROW - 1, EDGE);
                if (number >= 0) {
                    DriveStats.Drive under = drives.get(number);
                    graphics.setComponentTooltipForNextFrame(this.font, List.of(label(under), stack(under).getHoverName().copy().withColor(TEXT),
                            place(under).copy().withColor(HINT)), mouseX, mouseY);
                }
            }
            int types;
            int maxTypes;
            Component name;
            if (number == DriveStats.ALL) {
                DriveStats.Sum sum = this.menu.crystalSum();
                types = sum.types();
                maxTypes = sum.maxTypes();
                name = tr("drive.all");
                graphics.fakeItem(new ItemStack(ModItems.TERMINAL.get()), x + 2, y + 2);
            } else {
                DriveStats.Drive drive = drives.get(number);
                types = drive.types();
                maxTypes = drive.maxTypes();
                name = label(drive);
                graphics.fakeItem(stack(drive), x + 2, y + 2);
            }
            fitted(graphics, this.font, name, x + 21, y + 4, LIST_WIDTH - 24, WHITE);
            bar(graphics, x + 21, y + 15, LIST_WIDTH - 24, 3, maxTypes == 0 ? 0 : (double) types / maxTypes);
        }
    }

    private void drawNumbers(GuiGraphicsExtractor graphics) {
        List<DriveStats.Drive> drives = this.menu.drives();
        DriveStats.Drive drive = this.drive();
        DriveStats.Sum sum = drive == null ? this.menu.crystalSum() : DriveStats.Sum.of(List.of(drive));
        int kind = drive == null ? StoreType.ITEM : drive.kind();
        int x = this.left + INFO_X;
        int y = this.top + LIST_Y;
        if (drive == null) {
            fitted(graphics, this.font, tr("drive.crystals", drives.stream().filter(each -> each.kind() == StoreType.ITEM).count()), x, y, INFO_WIDTH, WHITE);
        }

        this.number(graphics, y + 12, "drive.types", tr("drive.of", exact(sum.types()), exact(sum.maxTypes())));
        bar(graphics, x, y + 21, INFO_WIDTH, 3, sum.maxTypes() == 0 ? 0 : (double) sum.types() / sum.maxTypes());
        this.number(graphics, y + 27, "drive.free", Component.literal(exact(Math.max(0, sum.maxTypes() - sum.types()))));
        this.number(graphics, y + 37, kind == StoreType.ITEM ? "drive.items" : "drive.buckets",
                Component.literal(exact(kind == StoreType.ITEM ? sum.total() : sum.total() / 1000)));
        this.number(graphics, y + 47, kind == StoreType.ITEM ? "drive.each" : "drive.each_buckets", Component.literal(exact(sum.unitsPerType())));
        this.number(graphics, y + 57, "drive.full", Component.literal(percent(sum.fullness())));
        bar(graphics, x, y + 66, INFO_WIDTH, 3, sum.fullness());
        if (drive != null) {
            StoreType.Upgrade next = StoreType.nextUpgrade(drive.tier());
            this.number(graphics, y + 73, "drive.next", next == null ? tr("drive.top")
                    : Component.literal(next.count() + "x ").append(new ItemStack(next.example()).getHoverName()));
        }
    }

    /** A label on the left with its value on the right. */
    private void number(GuiGraphicsExtractor graphics, int y, String label, Component value) {
        int x = this.left + INFO_X;
        Component name = tr(label);
        int room = INFO_WIDTH - this.font.width(name) - 6;
        graphics.text(this.font, name, x, y, HINT, false);
        fitted(graphics, this.font, value, x + INFO_WIDTH - Math.min(room, this.font.width(value)), y, room, TEXT);
    }

    private void drawLines(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x = this.left + INFO_X;
        int y = this.top + LINES_Y;
        graphics.fill(x + tab.ordinal() * (INFO_WIDTH / Tab.values().length), y - 3, x + (tab.ordinal() + 1) * (INFO_WIDTH / Tab.values().length) - 1, y - 2, EDGE);
        graphics.fill(x, y, x + INFO_WIDTH, y + LINES * LINE, WELL);
        ModNetwork.Detail detail = this.detail();
        if (detail == null) {
            return;
        }
        if (tab == Tab.MODS ? detail.mods().isEmpty() : detail.most().isEmpty()) {
            graphics.text(this.font, tr(detail.most().isEmpty() ? "drive.empty" : "drive.no_mods"), x + 4, y + 5, HINT, false);
            return;
        }
        for (int i = 0; i < LINES && this.lineScroll + i < (tab == Tab.MODS ? detail.mods() : detail.most()).size(); i++) {
            int lineY = y + i * LINE;
            if (tab == Tab.MODS) {
                DriveStats.ModLine line = detail.mods().get(this.lineScroll + i);
                Component name = Component.literal(ModList.get().getModContainerById(line.mod())
                        .map(mod -> mod.getModInfo().getDisplayName()).orElse(line.mod()));
                fitted(graphics, this.font, name, x + 4, lineY + 1, INFO_WIDTH - 8, WHITE);
                fitted(graphics, this.font, tr("drive.mod_line", exact(line.types()), exact(line.total())), x + 4, lineY + 10, INFO_WIDTH - 8, TEXT);
            } else {
                this.drawResource(graphics, detail, (tab == Tab.MOST ? detail.most() : detail.fullest()).get(this.lineScroll + i), x, lineY, mouseX, mouseY);
            }
        }
        if (this.maxLineScroll() > 0) {
            int height = LINES * LINE;
            int thumb = y + (height - 12) * this.lineScroll / this.maxLineScroll();
            graphics.fill(x + INFO_WIDTH - 2, thumb, x + INFO_WIDTH, thumb + 12, EDGE);
        }
    }

    private void drawResource(GuiGraphicsExtractor graphics, ModNetwork.Detail detail, ModNetwork.Line line, int x, int y, int mouseX, int mouseY) {
        long capacity = this.capacity(detail.kind(), line.resource());
        double part = (double) line.amount() / Math.max(1, capacity);
        icon(graphics, line.resource(), x + 1, y + 1);
        Component amount = Component.literal(amount(detail.kind(), line.amount()) + "  " + percent(part));
        int amountWidth = this.font.width(amount);
        fitted(graphics, this.font, name(line.resource()), x + 20, y + 3, INFO_WIDTH - 28 - amountWidth, WHITE);
        graphics.text(this.font, amount, x + INFO_WIDTH - 4 - amountWidth, y + 3, TEXT, false);
        bar(graphics, x + 20, y + 14, INFO_WIDTH - 24, 2, part);
        if (mouseX >= x && mouseX < x + INFO_WIDTH && mouseY >= y && mouseY < y + LINE) {
            String unit = detail.kind() == StoreType.ITEM ? "" : " mB";
            List<Component> lines = new ArrayList<>();
            lines.add(name(line.resource()));
            lines.add(tr("stored", exact(line.amount()) + unit, exact(capacity) + unit).copy().withColor(TEXT));
            graphics.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
        }
    }

    private long capacity(int kind, Resource resource) {
        long capacity = 0;
        List<DriveStats.Drive> drives = this.menu.drives();
        for (int i = 0; i < drives.size(); i++) {
            if (i == this.chosen || this.chosen == DriveStats.ALL && drives.get(i).kind() == StoreType.ITEM) {
                capacity += StoreType.byKind(kind).capacity(resource, drives.get(i).tier());
            }
        }
        return capacity;
    }
}
