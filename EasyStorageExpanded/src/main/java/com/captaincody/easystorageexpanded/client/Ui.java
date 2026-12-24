package com.captaincody.easystorageexpanded.client;

import java.util.Locale;

import com.captaincody.easystorageexpanded.block.ExtenderBlockEntity;
import com.captaincody.easystorageexpanded.menu.DriveStats;
import com.captaincody.easystorageexpanded.storage.GasSupport;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;

/** Colours and small drawing helpers that the mod's screens share. */
final class Ui {
    static final int PANEL = 0xE00A1626;
    /** For what opens on top of the panel, so nothing shines through. */
    static final int MENU = 0xFF0A1626;
    static final int WELL = 0x90040A14;
    static final int EDGE = 0xFF2F8FE0;
    static final int EDGE_DIM = 0xFF1D4A78;
    static final int SLOT_FILL = 0xFF10243C;
    static final int SLOT_EDGE = 0xFF27527D;
    static final int HOVER = 0x6060B8FF;
    static final int TEXT = 0xFF8AD0FF;
    static final int HINT = 0xFF5C93BF;
    static final int WHITE = 0xFFFFFFFF;
    static final int FLAME = 0xFFFF9A3C;

    static Component tr(String key, Object... args) {
        return Component.translatable("gui.easystorageexpanded." + key, args);
    }

    static void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, PANEL);
        graphics.outline(x, y, width, height, EDGE);
    }

    static void slot(GuiGraphicsExtractor graphics, int x, int y, int edge) {
        graphics.fill(x, y, x + 18, y + 18, edge);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_FILL);
    }

    /** A bar that is never empty while there is something, and turns orange when full. */
    static void bar(GuiGraphicsExtractor graphics, int x, int y, int width, int height, double part) {
        graphics.fill(x, y, x + width, y + height, WELL);
        if (part > 0) {
            graphics.fill(x, y, x + (int) Math.clamp(Math.round(part * width), 1, width), y + height, part >= 1 ? FLAME : EDGE);
        }
    }

    /** Text shrunk to fit a width, down to half its size. */
    static void fitted(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int width, int color) {
        float scale = Math.clamp((float) width / Math.max(1, font.width(text)), 0.5F, 1.0F);
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y + (1 - scale) * 4);
        graphics.pose().scale(scale, scale);
        graphics.text(font, text, 0, 0, color, false);
        graphics.pose().popMatrix();
    }

    static void icon(GuiGraphicsExtractor graphics, Resource resource, int x, int y) {
        if (resource instanceof ItemResource item) {
            graphics.fakeItem(item.toStack(), x, y);
        } else if (resource instanceof FluidResource fluid) {
            graphics.fakeItem(new ItemStack(fluid.getFluid().getBucket()), x, y);
        } else {
            graphics.fill(x + 2, y + 2, x + 14, y + 14, GasSupport.color(resource));
            graphics.outline(x + 1, y + 1, 14, 14, SLOT_EDGE);
        }
    }

    /** Where a crystal or tank sits. */
    static Component place(DriveStats.Drive drive) {
        if (drive.kind() != StoreType.ITEM) {
            return tr(drive.kind() == StoreType.FLUID ? "station.fluid" : "station.gas");
        }
        int inExtenders = drive.place() - 1;
        return inExtenders < 0 ? tr("drive.terminal")
                : tr("drive.extender", inExtenders / ExtenderBlockEntity.CRYSTALS + 1, inExtenders % ExtenderBlockEntity.CRYSTALS + 1);
    }

    /** The name a player gave a crystal or tank, or else where it sits. */
    static Component label(DriveStats.Drive drive) {
        return drive.name().isEmpty() ? place(drive) : Component.literal(drive.name());
    }

    static Component name(Resource resource) {
        return resource instanceof ItemResource item ? item.toStack().getHoverName()
                : resource instanceof FluidResource fluid ? fluid.getHoverName() : GasSupport.name(resource);
    }

    static String exact(long number) {
        return String.format("%,d", number);
    }

    /** Items as they are, fluids and gases in buckets. */
    static String amount(int kind, long amount) {
        return kind == StoreType.ITEM ? shortNumber(amount) : buckets(amount);
    }

    static String percent(double part) {
        double percent = part * 100;
        if (percent <= 0) {
            return "0%";
        }
        if (percent < 0.1) {
            return "<0.1%";
        }
        // Round down, so it only says 100% when it is full.
        return percent < 10 ? String.format(Locale.ROOT, "%.1f%%", Math.floor(percent * 10) / 10) : (int) Math.floor(percent + 1e-6) + "%";
    }

    static String shortNumber(long amount) {
        if (amount < 1000) {
            return Long.toString(amount);
        }
        String[] units = {"K", "M", "B", "T", "Q"};
        double value = amount;
        int unit = -1;
        while (value >= 1000 && unit < units.length - 1) {
            value /= 1000;
            unit++;
        }
        // Round down, so 9,999 never looks like more than there is.
        return value < 10 ? String.format(Locale.ROOT, "%.1f%s", Math.floor(value * 10) / 10, units[unit]) : (long) value + units[unit];
    }

    static String buckets(long millibuckets) {
        return millibuckets < 1000 ? millibuckets + " mB" : shortNumber(millibuckets / 1000) + " B";
    }

    private Ui() {}
}
