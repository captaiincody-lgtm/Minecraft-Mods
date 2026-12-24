package com.captaincody.easyenergyexpanded.selftest;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
@EventBusSubscriber(modid = "easyenergyexpanded", value = Dist.CLIENT)
public class ClientTest {
    static int t; static Object last;
    @SubscribeEvent static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) {
        Minecraft m = Minecraft.getInstance(); if (m.player == null) return; t++; if (m.screen != last) { last = m.screen; com.mojang.logging.LogUtils.getLogger().info("SELFTEST screen {}", last == null ? "none" : last.getClass().getSimpleName()); }
        if (t % 200 == 0) com.mojang.logging.LogUtils.getLogger().info("SELFTEST client fps {}", m.getFps());
    }
}
