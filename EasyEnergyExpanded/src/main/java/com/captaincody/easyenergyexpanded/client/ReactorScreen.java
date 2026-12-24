package com.captaincody.easyenergyexpanded.client;

import static com.captaincody.easyenergyexpanded.reactor.ReactorMenu.*;

import java.util.List;

import com.captaincody.easyenergyexpanded.crystal.Fe;
import com.captaincody.easyenergyexpanded.reactor.CasingShape;
import com.captaincody.easyenergyexpanded.reactor.ReactorMenu;
import com.captaincody.easyenergyexpanded.reactor.StarReactorBlockEntity;
import com.captaincody.easyenergyexpanded.reactor.StarReactorItem;
import com.captaincody.easyenergyexpanded.reactor.StarTier;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** One page: what the star makes, what it runs on, and what it needs to grow. */
public class ReactorScreen extends AbstractContainerScreen<ReactorMenu> {
    private static final int PANEL = 0xF0140E12;
    private static final int EDGE = 0xFFE0862A;
    private static final int WELL = 0xFF241A20;
    private static final int SLOT_EDGE = 0xFF6B4630;
    private static final int TEXT = 0xFFFFE3C0;
    private static final int HINT = 0xFFB9987C;
    private static final int GOLD = 0xFFFFB94A;
    private static final int GOOD = 0xFF8CE67A;
    private static final int BAD = 0xFFFF6E5A;
    private static final int POWER = 0xFFFF9A2E;
    private static final int WATER = 0xFF3F86F0;

    private static final int BAR_WIDTH = 126;
    private static final int NEXT_Y = 72;
    private static final int NEEDS_Y = 86;
    private static final int BUTTON_Y = 112;

    private Button grow;
    private Button outline;
    private Button packUp;
    /** Counted again twice a second, because the biggest casing has over a thousand blocks. */
    private int[] bring = new int[CasingShape.Part.values().length];
    private int inTheWay;
    private BlockPos firstInTheWay;

    public ReactorScreen(ReactorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("gui.easyenergyexpanded." + key, args);
    }

    private StarReactorBlockEntity reactor() {
        return this.minecraft.level != null && this.minecraft.level.getBlockEntity(this.menu.pos()) instanceof StarReactorBlockEntity found ? found : null;
    }

    @Override
    protected void init() {
        super.init();
        this.grow = this.addRenderableWidget(Button.builder(tr("grow"), b -> this.press(this.needsCasing() ? BUILD : GROW))
                .bounds(this.leftPos + 8, this.topPos + BUTTON_Y, 90, 18).build());
        this.outline = this.addRenderableWidget(Button.builder(tr("outline"), b -> this.press(OUTLINE))
                .bounds(this.leftPos + 102, this.topPos + BUTTON_Y, 58, 18).tooltip(Tooltip.create(tr("outline.tip"))).build());
        this.packUp = this.addRenderableWidget(Button.builder(tr("pack_up"), b -> this.press(PACK_UP))
                .bounds(this.leftPos + 164, this.topPos + BUTTON_Y, 58, 18).tooltip(Tooltip.create(tr("pack_up.tip"))).build());
        this.look();
    }

    private void press(int button) {
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button);
    }

    /** Whether the star is big enough already and only its casing is missing. */
    private boolean needsCasing() {
        StarReactorBlockEntity reactor = this.reactor();
        return reactor != null && reactor.tier() > 1 && !reactor.isFormed();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (this.minecraft.level.getGameTime() % 10 == 0) {
            this.look();
        }
        this.updateButtons();
    }

    private void look() {
        StarReactorBlockEntity reactor = this.reactor();
        this.inTheWay = 0;
        if (reactor != null && reactor.nextShape() != null) {
            this.bring = reactor.blocksToBring();
            boolean moving = reactor.nextShape() != reactor.shape();
            List<BlockPos> obstacles = StarReactorBlockEntity.obstacles(this.minecraft.level, reactor.getBlockPos(), reactor.nextShape(),
                    moving ? reactor.shape() : null, moving);
            this.inTheWay = obstacles.size();
            this.firstInTheWay = obstacles.isEmpty() ? null : obstacles.getFirst();
        }
        this.updateButtons();
    }

    private void updateButtons() {
        StarReactorBlockEntity reactor = this.reactor();
        if (reactor == null || this.grow == null) {
            return;
        }
        boolean casing = reactor.nextShape() != null;
        boolean repair = this.needsCasing();
        StarTier.Cost cost = StarTier.next(reactor.heat(), reactor.tier());
        boolean free = this.minecraft.player.hasInfiniteMaterials();
        boolean ready = !reactor.isBuilding() && (repair || cost != null && (free || this.have(cost) >= cost.count()));
        if (casing && ready) {
            boolean all = true;
            boolean any = false;
            for (CasingShape.Part part : CasingShape.Part.values()) {
                int need = this.bring[part.ordinal()];
                all &= free || this.have(part) >= need;
                any |= need > 0 && (free || this.have(part) > 0);
            }
            // A repair uses whatever there is, but a star only grows into a whole casing.
            ready = repair ? any || all : all && this.inTheWay == 0;
        }
        this.grow.active = ready;
        this.grow.setMessage(tr(reactor.isBuilding() ? "building" : repair ? "build" : casing ? "grow" : cost != null ? "heat_up" : "done"));
        this.outline.active = casing && !reactor.isBuilding();
        this.outline.setMessage(tr(reactor.showsOutline() ? "outline.hide" : "outline"));
        this.packUp.active = reactor.tier() > 1 && !reactor.isBuilding();
    }

    private int have(StarTier.Cost cost) {
        return StarReactorBlockEntity.count(this.minecraft.player.getInventory(), cost);
    }

    private int have(CasingShape.Part part) {
        return StarReactorBlockEntity.count(this.minecraft.player.getInventory(), part);
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int x = this.leftPos;
        int y = this.topPos;
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, PANEL);
        graphics.outline(x, y, WIDTH, HEIGHT, EDGE);
        graphics.horizontalLine(x + 8, x + WIDTH - 9, y + NEXT_Y - 5, SLOT_EDGE);
        for (Slot slot : this.menu.slots) {
            graphics.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, slot.index == 0 ? EDGE : SLOT_EDGE);
            graphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, WELL);
        }
        StarReactorBlockEntity reactor = this.reactor();
        if (reactor == null) {
            return;
        }
        this.bar(graphics, x + 8, y + 36, (double) reactor.storedEnergy() / reactor.capacity(), POWER,
                tr("stored", Fe.amount(reactor.storedEnergy()), Fe.amount(reactor.capacity())));
        this.bar(graphics, x + 8, y + 51, (double) reactor.waterAmount() / StarTier.WATER_CAPACITY, WATER,
                tr("water", String.format("%.1f", reactor.waterAmount() / 1000.0), StarTier.WATER_CAPACITY / 1000));
        this.needs(graphics, reactor, x + 8, y + NEEDS_Y);
    }

    private void bar(GuiGraphicsExtractor graphics, int x, int y, double part, int color, Component text) {
        graphics.fill(x, y, x + BAR_WIDTH, y + 12, SLOT_EDGE);
        graphics.fill(x + 1, y + 1, x + BAR_WIDTH - 1, y + 11, WELL);
        graphics.fill(x + 1, y + 1, x + 1 + (int) Math.round(Math.clamp(part, 0, 1) * (BAR_WIDTH - 2)), y + 11, color);
        graphics.text(this.font, text, x + 4, y + 2, 0xFFFFFFFF, true);
    }

    /** The items the next step takes, with how many the player has. */
    private void needs(GuiGraphicsExtractor graphics, StarReactorBlockEntity reactor, int x, int y) {
        StarTier.Cost cost = StarTier.next(reactor.heat(), reactor.tier());
        if (cost != null && !this.needsCasing()) {
            x = this.need(graphics, new ItemStack(cost.example()), this.have(cost), cost.count(), x, y);
        }
        if (reactor.nextShape() != null) {
            for (CasingShape.Part part : CasingShape.Part.values()) {
                if (this.bring[part.ordinal()] > 0) {
                    x = this.need(graphics, new ItemStack(part.block()), this.have(part), this.bring[part.ordinal()], x, y);
                }
            }
        }
    }

    private int need(GuiGraphicsExtractor graphics, ItemStack stack, int have, int need, int x, int y) {
        boolean enough = have >= need || this.minecraft.player.hasInfiniteMaterials();
        graphics.fakeItem(stack, x, y);
        graphics.text(this.font, Component.literal(have + "/" + need), x + 18, y + 5, enough ? GOOD : BAD, false);
        return x + 24 + this.font.width(have + "/" + need);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        StarReactorBlockEntity reactor = this.reactor();
        if (reactor == null) {
            return;
        }
        graphics.text(this.font, StarReactorItem.star(reactor.heat(), reactor.tier()), 8, 8, GOLD, false);
        graphics.text(this.font, tr("power", Fe.amount(reactor.power())), 8, 21, TEXT, false);
        Component status = tr(this.status(reactor));
        boolean fine = reactor.isLit() && !this.needsCasing();
        graphics.text(this.font, status, WIDTH - 8 - this.font.width(status), 21, fine ? GOOD : BAD, false);
        Component booster = reactor.boostTicks() > 0
                ? tr("boosted", reactor.boostPercent() / 100.0, reactor.boostTicks() / 1200, String.format("%02d", reactor.boostTicks() / 20 % 60))
                : tr("booster");
        graphics.text(this.font, booster, BOOSTER_X - 6 - this.font.width(booster), BOOSTER_Y + 4, reactor.boostTicks() > 0 ? GOLD : HINT, false);
        graphics.text(this.font, this.nextLine(reactor), 8, NEXT_Y, TEXT, false);
        if (this.inTheWay > 0 && this.firstInTheWay != null) {
            graphics.text(this.font, tr("in_the_way", this.inTheWay, this.firstInTheWay.getX(), this.firstInTheWay.getY(), this.firstInTheWay.getZ()),
                    8, NEEDS_Y + 17, BAD, false);
        }
    }

    private String status(StarReactorBlockEntity reactor) {
        if (reactor.isBuilding()) {
            return "status.building";
        }
        if (reactor.waterAmount() <= 0) {
            return "status.no_water";
        }
        if (this.needsCasing()) {
            return "status.no_casing";
        }
        return reactor.storedEnergy() >= reactor.capacity() ? "status.full" : "status.burning";
    }

    private Component nextLine(StarReactorBlockEntity reactor) {
        if (this.needsCasing()) {
            return tr("next.casing", Fe.amount(StarTier.power(reactor.heat(), reactor.tier())));
        }
        if (StarTier.next(reactor.heat(), reactor.tier()) == null) {
            return tr("next.nothing");
        }
        boolean heating = reactor.nextShape() == null;
        int heat = heating ? reactor.heat() + 1 : reactor.heat();
        int tier = heating ? 1 : reactor.tier() + 1;
        return heating ? tr("next.heat", heat, Fe.amount(StarTier.power(heat, tier)))
                : tr("next.tier", Component.translatable("star.easyenergyexpanded." + tier), StarTier.size(tier), Fe.amount(StarTier.power(heat, tier)));
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        if (this.hoveredSlot != null && this.hoveredSlot.index == 0 && !this.hoveredSlot.hasItem() && this.menu.getCarried().isEmpty()) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(tr("booster.tip"), tr("booster.small"), tr("booster.medium"), tr("booster.large")),
                    mouseX, mouseY);
        }
    }
}
