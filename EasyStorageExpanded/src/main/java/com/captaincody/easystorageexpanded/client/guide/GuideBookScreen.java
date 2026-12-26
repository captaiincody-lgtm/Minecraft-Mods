package com.captaincody.easystorageexpanded.client.guide;

import java.util.List;

import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.captaincody.easystorageexpanded.registry.ModItems;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

/**
 * The open guide book: two pages side by side. Turn pages with the arrows in the corners, the mouse wheel or the arrow
 * keys; the Contents button goes back to the list of chapters.
 */
public class GuideBookScreen extends Screen {
    private static final Identifier TEXTURE = EasyStorageExpanded.id("textures/gui/guide_book.png");
    private static final int TEXTURE_WIDTH = 512;
    private static final int TEXTURE_HEIGHT = 256;
    private static final int BOOK_WIDTH = 312;
    private static final int BOOK_HEIGHT = 206;
    private static final int LEFT_PAGE_X = 17;
    private static final int RIGHT_PAGE_X = 165;
    private static final int PAGE_Y = 15;
    private static final int PAGE_NUMBER_Y = 186;
    private static final int ARROW_WIDTH = 18;
    private static final int ARROW_HEIGHT = 10;
    private static final int ARROW_V = 210;
    private static final int KEY_RIGHT = 262;
    private static final int KEY_LEFT = 263;
    private static final int KEY_PAGE_UP = 266;
    private static final int KEY_PAGE_DOWN = 267;
    private static final int TICKS_PER_VARIANT = 25;

    /** Reopening the book returns to the pages it was closed on. */
    private static int spread = 0;

    private GuideLayout.Book book;
    private int ticks;
    private int left;
    private int top;

    private GuideBookScreen() {
        super(Component.translatable(ModItems.GUIDE_BOOK.get().getDescriptionId()));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new GuideBookScreen());
    }

    @Override
    protected void init() {
        this.left = (this.width - BOOK_WIDTH) / 2;
        this.top = Math.max(2, (this.height - BOOK_HEIGHT - 24) / 2);
        if (this.book == null) {
            this.book = GuideLayout.build(this.minecraft);
        }
        spread = Math.min(spread, this.lastSpread());
        int buttonY = this.top + BOOK_HEIGHT + 3;
        this.addRenderableWidget(Button.builder(GuideValues.tr("contents"), b -> this.turnTo(0))
                .pos(this.width / 2 - 102, buttonY).size(100, 20).build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
                .pos(this.width / 2 + 2, buttonY).size(100, 20).build());
    }

    private int lastSpread() {
        return (this.book.pages().size() - 1) / 2;
    }

    private boolean turnTo(int newSpread) {
        if (newSpread < 0 || newSpread > this.lastSpread() || newSpread == spread) {
            return false;
        }
        spread = newSpread;
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        return true;
    }

    @Override
    public void tick() {
        this.ticks++;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        this.blit(graphics, this.left, this.top, 0, 0, BOOK_WIDTH, BOOK_HEIGHT);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        GuideElement.Canvas canvas = new GuideElement.Canvas(graphics, this.font, mouseX, mouseY, this.ticks / TICKS_PER_VARIANT);
        for (int side = 0; side < 2; side++) {
            int page = spread * 2 + side;
            if (page >= this.book.pages().size()) {
                break;
            }
            int x = this.pageX(side);
            int y = this.top + PAGE_Y;
            for (GuideElement element : this.book.pages().get(page)) {
                element.draw(canvas, x, y);
                y += element.height();
            }
            String number = String.valueOf(page + 1);
            graphics.text(this.font, number, x + (GuideLayout.PAGE_WIDTH - this.font.width(number)) / 2, this.top + PAGE_NUMBER_Y,
                    GuideElement.FAINT, false);
        }
        if (spread > 0) {
            this.blit(graphics, this.backX(), this.arrowY(), this.overBack(mouseX, mouseY) ? 40 : 0, ARROW_V, ARROW_WIDTH, ARROW_HEIGHT);
        }
        if (spread < this.lastSpread()) {
            this.blit(graphics, this.nextX(), this.arrowY(), this.overNext(mouseX, mouseY) ? 60 : 20, ARROW_V, ARROW_WIDTH, ARROW_HEIGHT);
        }
    }

    private void blit(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, u, v, width, height, TEXTURE_WIDTH, TEXTURE_HEIGHT);
    }

    private int pageX(int side) {
        return this.left + (side == 0 ? LEFT_PAGE_X : RIGHT_PAGE_X);
    }

    private int backX() {
        return this.pageX(0);
    }

    private int nextX() {
        return this.pageX(1) + GuideLayout.PAGE_WIDTH - ARROW_WIDTH;
    }

    private int arrowY() {
        return this.top + PAGE_NUMBER_Y - 1;
    }

    private boolean overBack(double mouseX, double mouseY) {
        return spread > 0 && this.overArrow(this.backX(), mouseX, mouseY);
    }

    private boolean overNext(double mouseX, double mouseY) {
        return spread < this.lastSpread() && this.overArrow(this.nextX(), mouseX, mouseY);
    }

    private boolean overArrow(int x, double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + ARROW_WIDTH && mouseY >= this.arrowY() && mouseY < this.arrowY() + ARROW_HEIGHT;
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            if (this.overBack(event.x(), event.y())) {
                return this.turnTo(spread - 1);
            }
            if (this.overNext(event.x(), event.y())) {
                return this.turnTo(spread + 1);
            }
            int chapter = this.linkAt(event.x(), event.y());
            if (chapter >= 0) {
                return this.turnTo(this.book.chapterPages().get(chapter) / 2);
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** The chapter linked under the mouse, or -1. */
    private int linkAt(double mouseX, double mouseY) {
        List<List<GuideElement>> pages = this.book.pages();
        for (int side = 0; side < 2 && spread * 2 + side < pages.size(); side++) {
            int x = this.pageX(side);
            int y = this.top + PAGE_Y;
            for (GuideElement element : pages.get(spread * 2 + side)) {
                if (element.link() >= 0 && mouseX >= x && mouseX < x + GuideLayout.PAGE_WIDTH && mouseY >= y && mouseY < y + element.height()) {
                    return element.link();
                }
                y += element.height();
            }
        }
        return -1;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return scrollY != 0 && this.turnTo(spread + (scrollY > 0 ? -1 : 1));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == KEY_RIGHT || event.key() == KEY_PAGE_DOWN) {
            return this.turnTo(spread + 1);
        }
        if (event.key() == KEY_LEFT || event.key() == KEY_PAGE_UP) {
            return this.turnTo(spread - 1);
        }
        return super.keyPressed(event);
    }
}
