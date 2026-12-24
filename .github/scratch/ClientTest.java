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
        if (t == 310) { press(m, "Crystal Drive"); }
        if (t == 330) { log(m); page(2); }
        if (t == 370) { press(m, "By mod"); }
        if (t == 380) page(3);
        if (t == 420) { m.screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent((m.screen.width - 302) / 2 + 40, (m.screen.height - 228) / 2 + 24 + 22 + 5, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false); press(m, "Fullest"); }
        if (t == 440) page(4);
        if (t == 480) { m.screen.onClose(); log(m); }
        if (t == 490) m.screen.onClose();
        if (t == 500) open(m, -1);
        if (t == 520) { log(m); m.gameMode.handleContainerInput(m.player.containerMenu.containerId, 18 + 27 + 2, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, m.player); }
        if (t == 540) page(5);
        if (t == 580) m.screen.onClose();
        if (t == 590) page(6);
        if (t == 620) open(m, 3);
        if (t == 660) page(7);
        if (t > 630 && t < 720 && t % 20 == 0) EasyStorageExpanded.LOGGER.info("SELFTEST fps {}", m.getFps());
        if (t == 700) press(m, "Crystal Drive");
        if (t == 720) page(8);
        if (t == 760) EasyStorageExpanded.LOGGER.info("SELFTEST DONE");
    }
}
