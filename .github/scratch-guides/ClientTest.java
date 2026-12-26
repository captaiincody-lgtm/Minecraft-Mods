package com.captaincody.easyenergyexpanded.selftest;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
@EventBusSubscriber(modid = "easyenergyexpanded", value = Dist.CLIENT)
public class ClientTest {
    static int t, book = -1, page, wait; static boolean asked, done;
    static final String[] MODS = {"easystorageexpanded", "easyenergyexpanded", "easytoolsexpanded"};
    static void log(String s) { com.mojang.logging.LogUtils.getLogger().info("SELFTEST {}", s); }
    @SubscribeEvent static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) {
        Minecraft m = Minecraft.getInstance(); if (m.player == null || done || ++t < 160) return;
        if (book >= 0 && wait++ < 6) return;
        if (book >= 0 && !asked) { asked = true; log("PAGE " + page); return; }
        if (book >= 0 && !new File("ack" + page).exists()) return;
        if (book >= 0) { page++; asked = false; wait = 0; if (m.screen != null && m.screen.mouseScrolled(0, 0, 0, -1)) return; m.setScreen(null); }
        if (++book == MODS.length) { done = true; log("FINISHED"); return; }
        for (var s : m.player.getInventory().getNonEquipmentItems()) if (BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(MODS[book] + ":guide_book")) { s.use(m.level, m.player, InteractionHand.MAIN_HAND); break; }
        log("BOOK " + MODS[book] + " from page " + page + ": " + (m.screen == null ? "DID NOT OPEN" : m.screen.getClass().getName())); wait = 0;
    }
}
