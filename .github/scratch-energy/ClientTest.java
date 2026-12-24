package com.captaincody.easyenergyexpanded.selftest;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
@EventBusSubscriber(modid = "easyenergyexpanded", value = Dist.CLIENT)
public class ClientTest {
    static int t;
    @SubscribeEvent static void tick(ClientTickEvent.Post e) {
        Minecraft m = Minecraft.getInstance(); if (m.player == null) return; t++;
        m.options.hideGui = true;
        if (t % 100 == 0) com.mojang.logging.LogUtils.getLogger().info("SELFTEST client {} fps {}", t, m.getFps());
    }
}
