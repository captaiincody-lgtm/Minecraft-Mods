package com.captaincody.easystorageexpanded.client.guide;

import java.util.List;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** Something drawn on a page of the guide. The layout stacks elements from top to bottom. */
interface GuideElement {
    int LINE_HEIGHT = 9;
    int INK = 0xFF3B2A1A;
    int FAINT = 0xFF8A7350;
    int RULE = 0xFFC2A97A;
    int SLOT_EDGE = 0xFF9C8762;
    int SLOT_FILL = 0xFFE0CFA6;

    int height();

    void draw(Canvas canvas, int x, int y);

    /** The chapter a click on this element opens, or -1. */
    default int link() {
        return -1;
    }

    /** What an element needs to draw itself. {@code cycle} counts up about once a second, for recipes with variants. */
    record Canvas(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY, int cycle) {
        boolean hovers(int x, int y, int width, int height) {
            return this.mouseX >= x && this.mouseX < x + width && this.mouseY >= y && this.mouseY < y + height;
        }

        /** An item with its normal tooltip. */
        void item(ItemStack stack, int x, int y) {
            if (stack.isEmpty()) {
                return;
            }
            this.graphics.fakeItem(stack, x, y);
            if (this.hovers(x, y, 16, 16)) {
                this.graphics.setTooltipForNextFrame(this.font, stack, this.mouseX, this.mouseY);
            }
        }

        void slot(ItemStack stack, int x, int y) {
            this.graphics.fill(x, y, x + 18, y + 18, SLOT_EDGE);
            this.graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_FILL);
            this.item(stack, x + 1, y + 1);
        }
    }

    /** Empty space; dropped at the top of a page. */
    record Gap(int height) implements GuideElement {
        @Override
        public void draw(Canvas canvas, int x, int y) {}
    }

    /** One line of already wrapped text. */
    record Line(FormattedCharSequence text, int indent) implements GuideElement {
        @Override
        public int height() {
            return LINE_HEIGHT;
        }

        @Override
        public void draw(Canvas canvas, int x, int y) {
            canvas.graphics().text(canvas.font(), this.text, x + this.indent, y, INK, false);
        }
    }

    /** The first line of a list entry. */
    record Bullet(FormattedCharSequence text, int indent) implements GuideElement {
        @Override
        public int height() {
            return LINE_HEIGHT;
        }

        @Override
        public void draw(Canvas canvas, int x, int y) {
            canvas.graphics().fill(x + 1, y + 3, x + 4, y + 6, FAINT);
            canvas.graphics().text(canvas.font(), this.text, x + this.indent, y, INK, false);
        }
    }

    /** A title with an optional icon and a rule under it. */
    record Heading(Component title, ItemStack icon) implements GuideElement {
        @Override
        public int height() {
            return this.icon.isEmpty() ? 14 : 21;
        }

        @Override
        public void draw(Canvas canvas, int x, int y) {
            int textX = this.icon.isEmpty() ? x : x + 20;
            canvas.item(this.icon, x, y);
            // Bold, unless that's too wide for the page.
            Component bold = this.title.copy().withStyle(style -> style.withBold(true));
            Component shown = textX + canvas.font().width(bold) <= x + GuideLayout.PAGE_WIDTH ? bold : this.title;
            canvas.graphics().text(canvas.font(), shown, textX, this.icon.isEmpty() ? y : y + 5, INK, false);
            int rule = y + this.height() - 4;
            canvas.graphics().fill(x, rule, x + GuideLayout.PAGE_WIDTH, rule + 1, RULE);
        }
    }

    /** An item with text beside it. */
    record ItemLine(ItemStack icon, List<FormattedCharSequence> text) implements GuideElement {
        @Override
        public int height() {
            return Math.max(18, this.text.size() * LINE_HEIGHT + 2);
        }

        @Override
        public void draw(Canvas canvas, int x, int y) {
            canvas.item(this.icon, x, y);
            int textY = this.text.size() == 1 ? y + 4 : y;
            for (FormattedCharSequence line : this.text) {
                canvas.graphics().text(canvas.font(), line, x + GuideLayout.ICON_INDENT, textY, INK, false);
                textY += LINE_HEIGHT;
            }
        }
    }

    /** One row of a table with equally wide columns. */
    record Row(List<Component> cells, boolean header) implements GuideElement {
        @Override
        public int height() {
            return this.header ? 13 : 11;
        }

        @Override
        public void draw(Canvas canvas, int x, int y) {
            int column = GuideLayout.PAGE_WIDTH / this.cells.size();
            for (int i = 0; i < this.cells.size(); i++) {
                canvas.graphics().text(canvas.font(), this.cells.get(i), x + i * column, y, this.header ? FAINT : INK, false);
            }
            if (this.header) {
                canvas.graphics().fill(x, y + 10, x + GuideLayout.PAGE_WIDTH, y + 11, RULE);
            }
        }
    }

    /** One way to fill a recipe: nine cells, the result, and short lines to show beside them. */
    record Variant(List<ItemStack> cells, ItemStack result, List<Component> notes) {}

    /** A 3x3 recipe, cycling through its variants. */
    record Recipe(List<Variant> variants) implements GuideElement {
        @Override
        public int height() {
            return 60;
        }

        @Override
        public void draw(Canvas canvas, int x, int y) {
            Variant variant = this.variants.get(canvas.cycle() % this.variants.size());
            for (int i = 0; i < 9; i++) {
                canvas.slot(variant.cells().get(i), x + (i % 3) * 18, y + (i / 3) * 18);
            }
            // Arrow and result: level with the middle row, or at the top when there are notes to fit under them.
            int resultY = variant.notes().isEmpty() ? y + 18 : y;
            GuiGraphicsExtractor graphics = canvas.graphics();
            graphics.fill(x + 58, resultY + 8, x + 66, resultY + 10, SLOT_EDGE);
            for (int i = 0; i < 4; i++) {
                graphics.fill(x + 66 + i, resultY + 5 + i, x + 67 + i, resultY + 13 - i, SLOT_EDGE);
            }
            canvas.slot(variant.result(), x + 74, resultY);
            int noteY = y + 20;
            for (Component note : variant.notes()) {
                graphics.text(canvas.font(), note, x + 59, noteY, noteY == y + 20 ? FAINT : INK, false);
                noteY += LINE_HEIGHT;
            }
        }
    }

    /** A line of the table of contents. */
    record Contents(int chapter, ItemStack icon, String title, int page, int height) implements GuideElement {
        @Override
        public int link() {
            return this.chapter;
        }

        @Override
        public void draw(Canvas canvas, int x, int y) {
            boolean hovered = canvas.hovers(x, y, GuideLayout.PAGE_WIDTH, this.height);
            if (hovered) {
                canvas.graphics().fill(x - 2, y, x + GuideLayout.PAGE_WIDTH + 2, y + this.height, 0x30000000 | GuideValues.HIGHLIGHT);
            }
            // No item tooltip here: the whole line is a link.
            canvas.graphics().fakeItem(this.icon, x, y + (this.height - 16) / 2);
            int textY = y + (this.height - 8) / 2;
            canvas.graphics().text(canvas.font(), this.title, x + GuideLayout.ICON_INDENT, textY, hovered ? 0xFF000000 | GuideValues.HIGHLIGHT : INK, false);
            String number = String.valueOf(this.page);
            canvas.graphics().text(canvas.font(), number, x + GuideLayout.PAGE_WIDTH - canvas.font().width(number), textY, FAINT, false);
        }
    }
}
