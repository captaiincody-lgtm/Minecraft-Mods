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
        if (t == 310) tab(m, com.captaincody.easystorageexpanded.block.Station.GAS.ordinal());
        if (t == 330) page(2);
        if (t == 370) press(m, "Crystal Drive");
        if (t == 390) { log(m); page(3); }
        if (t == 430) EasyStorageExpanded.LOGGER.info("SELFTEST DONE");
    }
}
