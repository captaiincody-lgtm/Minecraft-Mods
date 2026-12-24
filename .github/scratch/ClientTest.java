package com.captaincody.easystorageexpanded.selftest;
import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.captaincody.easystorageexpanded.client.TerminalScreen;
import com.captaincody.easystorageexpanded.net.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
@EventBusSubscriber(modid = "easystorageexpanded", value = Dist.CLIENT)
public class ClientTest {
    static int t;
    static void page(int n) { EasyStorageExpanded.LOGGER.info("SELFTEST PAGE {}", n); }
    static void open(Minecraft m, int x) { BlockPos b = new BlockPos(x, -60, -3); m.gameMode.useItemOn(m.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(b), Direction.SOUTH, b, false)); }
    static void tab(Minecraft m, int id) { var menu = (com.captaincody.easystorageexpanded.menu.TerminalMenu) m.player.containerMenu; menu.setStation(com.captaincody.easystorageexpanded.block.Station.values()[id]); m.gameMode.handleInventoryButtonClick(menu.containerId, id); }
    static void log(Minecraft m) { EasyStorageExpanded.LOGGER.info("SELFTEST screen {}", m.screen); }
    static void press(Minecraft m, String n) { for (var w : m.screen.children()) if (w instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals(n)) b.onPress(new net.minecraft.client.input.KeyEvent(257, 0, 0)); }
    @SubscribeEvent static void tick(ClientTickEvent.Post e) {
        Minecraft m = Minecraft.getInstance(); if (m.player == null) return; t++;
        if (t == 200) page(0);
        if (t == 240) open(m, 0);
        if (t == 270) { log(m); page(1); }
        if (t == 300) { press(m, "Name"); page(2); }
        if (t == 340) { click(m, 90, 40); }
        if (t == 350) page(3);
        if (t == 390) press(m, "Crystal Drive");
        if (t == 400) { click(m, 40, 51); name(m, "Everyday things"); click(m, 40, 73); }
        if (t == 420) name(m, "Ores and ingots");
        if (t == 440) { log(m); page(4); }
        if (t == 480) { m.screen.onClose(); press(m, "Filter"); }
        if (t == 485) { click(m, STORAGE_X + 90, 138 + 19 + 15); click(m, STORAGE_X + 90, 138 + 19 + 26); }
        if (t == 500) { log(m); page(5); }
        if (t == 540) { click(m, STORAGE_X + 20, 138 + 19 + 15); }
        if (t == 550) page(6);
        if (t == 590) m.screen.onClose();
        if (t == 600) open(m, -1);
        if (t == 620) { log(m); page(7); }
        if (t == 660) { m.screen.onClose(); m.player.setPos(-0.4, -60, -0.9); m.player.setXRot(48); m.player.setYRot(180); }
        if (t == 700) page(8);
        if (t == 740) EasyStorageExpanded.LOGGER.info("SELFTEST DONE");
    }
    static final int STORAGE_X = com.captaincody.easystorageexpanded.menu.TerminalMenu.STORAGE_X;
    static void click(Minecraft m, int x, int y) { m.screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent((m.screen.width - com.captaincody.easystorageexpanded.menu.TerminalMenu.WIDTH) / 2 + x, (m.screen.height - com.captaincody.easystorageexpanded.menu.TerminalMenu.HEIGHT) / 2 + y, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false); }
    static void name(Minecraft m, String n) { for (var w : m.screen.children()) if (w instanceof net.minecraft.client.gui.components.EditBox b) { m.screen.setFocused(b); b.setValue(n); } m.screen.keyPressed(new net.minecraft.client.input.KeyEvent(257, 0, 0)); }
}
