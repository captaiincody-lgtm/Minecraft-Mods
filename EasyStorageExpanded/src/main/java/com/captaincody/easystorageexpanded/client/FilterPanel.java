package com.captaincody.easystorageexpanded.client;

import static com.captaincody.easystorageexpanded.client.Ui.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.captaincody.easystorageexpanded.menu.DriveStats;
import com.captaincody.easystorageexpanded.menu.TerminalMenu;
import com.captaincody.easystorageexpanded.net.ModNetwork;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * The terminal's filters: what sort of items to show on the left, and which crystals on the right. It opens over the player's
 * inventory, so the list above stays in view while choosing.
 */
final class FilterPanel {
    static final int WIDTH = 172;
    static final int HEIGHT = 91;
    private static final int ROW = 11;
    private static final int ROWS = 6;
    private static final int FIRST = 19;
    private static final int CRYSTALS_X = 78;

    private final TerminalMenu menu;
    private final StorageList list;
    private int scroll;

    FilterPanel(TerminalMenu menu, StorageList list) {
        this.menu = menu;
        this.list = list;
    }

    /** Whether anything is hidden right now. */
    boolean isFiltering() {
        return this.list.show() != StorageList.Show.ALL || this.menu.isChoosing();
    }

    private List<DriveStats.Drive> crystals() {
        List<DriveStats.Drive> crystals = this.menu.drives().stream().filter(drive -> drive.kind() == StoreType.ITEM).toList();
        this.scroll = Math.clamp(this.scroll, 0, Math.max(0, crystals.size() + 1 - ROWS));
        return crystals;
    }

    /** The positions are from the panel's own corner. */
    private static int row(double y) {
        return y >= FIRST && y < FIRST + ROWS * ROW ? (int) (y - FIRST) / ROW : -1;
    }

    void click(double x, double y) {
        int row = row(y);
        if (row < 0) {
            return;
        }
        if (x < CRYSTALS_X - 4) {
            if (row < StorageList.Show.values().length) {
                this.list.setShow(StorageList.Show.values()[row]);
            }
            return;
        }
        List<DriveStats.Drive> crystals = this.crystals();
        int index = this.scroll + row - 1;
        if (index >= crystals.size()) {
            return;
        }
        Set<UUID> chosen = new HashSet<>();
        if (index >= 0) {
            // Crystals that were taken out don't count any more.
            crystals.stream().filter(this.menu::isChosen).forEach(drive -> chosen.add(drive.id()));
            UUID id = crystals.get(index).id();
            if (!chosen.remove(id)) {
                chosen.add(id);
            }
        }
        this.menu.setChosen(chosen);
        ClientPacketDistributor.sendToServer(new ModNetwork.Choose(this.menu.containerId, List.copyOf(chosen)));
    }

    void scroll(int step) {
        this.scroll -= step;
        this.crystals();
    }

    void draw(GuiGraphicsExtractor graphics, Font font, int x, int y, int mouseX, int mouseY) {
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, MENU);
        graphics.outline(x, y, WIDTH, HEIGHT, EDGE);
        graphics.fill(x + CRYSTALS_X - 5, y + 5, x + CRYSTALS_X - 4, y + HEIGHT - 5, EDGE_DIM);
        graphics.text(font, tr("filter.show"), x + 6, y + 6, HINT, false);
        graphics.text(font, tr("filter.crystals"), x + CRYSTALS_X, y + 6, HINT, false);
        boolean over = mouseX >= x && mouseX < x + WIDTH;
        int hovered = over ? row(mouseY - y) : -1;
        boolean left = mouseX < x + CRYSTALS_X - 4;

        for (StorageList.Show show : StorageList.Show.values()) {
            int rowY = y + FIRST + show.ordinal() * ROW;
            if (left && hovered == show.ordinal()) {
                graphics.fill(x + 3, rowY - 1, x + CRYSTALS_X - 6, rowY + ROW - 1, HOVER);
            }
            check(graphics, x + 6, rowY + 1, this.list.show() == show);
            fitted(graphics, font, tr(show.key()), x + 16, rowY + 1, CRYSTALS_X - 23, this.list.show() == show ? WHITE : TEXT);
        }

        List<DriveStats.Drive> crystals = this.crystals();
        boolean choosing = this.menu.isChoosing();
        for (int i = 0; i < ROWS && this.scroll + i <= crystals.size(); i++) {
            int index = this.scroll + i - 1;
            int rowY = y + FIRST + i * ROW;
            if (!left && hovered == i) {
                graphics.fill(x + CRYSTALS_X - 2, rowY - 1, x + WIDTH - 6, rowY + ROW - 1, HOVER);
            }
            boolean on = index < 0 ? !choosing : this.menu.isChosen(crystals.get(index));
            check(graphics, x + CRYSTALS_X, rowY + 1, on);
            fitted(graphics, font, index < 0 ? tr("drive.all") : label(crystals.get(index)), x + CRYSTALS_X + 10, rowY + 1,
                    WIDTH - CRYSTALS_X - 17, on ? WHITE : TEXT);
        }
        int hidden = crystals.size() + 1 - ROWS;
        if (hidden > 0) {
            int height = ROWS * ROW;
            int thumb = y + FIRST - 1 + (height - 10) * this.scroll / hidden;
            graphics.fill(x + WIDTH - 5, y + FIRST - 1, x + WIDTH - 2, y + FIRST - 1 + height, WELL);
            graphics.fill(x + WIDTH - 5, thumb, x + WIDTH - 2, thumb + 10, EDGE);
        }
    }

    private static void check(GuiGraphicsExtractor graphics, int x, int y, boolean on) {
        graphics.fill(x, y, x + 7, y + 7, WELL);
        graphics.outline(x, y, 7, 7, on ? EDGE : SLOT_EDGE);
        if (on) {
            graphics.fill(x + 2, y + 2, x + 5, y + 5, WHITE);
        }
    }
}
