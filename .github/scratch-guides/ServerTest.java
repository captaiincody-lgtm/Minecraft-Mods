package com.captaincody.easyenergyexpanded.selftest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
@EventBusSubscriber(modid = "easyenergyexpanded")
public class ServerTest {
    static int t;
    static void cmd(ServerPlayer p, String c) { p.level().getServer().getCommands().performPrefixedCommand(p.level().getServer().createCommandSourceStack(), c); }
    static void books(ServerPlayer p, String when) { var l = new java.util.ArrayList<String>(); for (var s : p.getInventory().getNonEquipmentItems()) if (!s.isEmpty()) l.add(s.getCount() + " " + BuiltInRegistries.ITEM.getKey(s.getItem())); com.mojang.logging.LogUtils.getLogger().info("SELFTEST {}: {}", when, l); }
    @SubscribeEvent static void tick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return; t++;
        if (t == 5) cmd(p, "time set 6000");
        if (t == 20) books(p, "before");
        if (t == 25) { cmd(p, "give @a easytoolsexpanded:workbench"); cmd(p, "give @a easystorageexpanded:storage_terminal"); cmd(p, "give @a easyenergyexpanded:star_reactor"); }
        if (t == 50) { books(p, "after the first of each block"); cmd(p, "give @a easystorageexpanded:storage_terminal"); cmd(p, "give @a easyenergyexpanded:star_reactor"); }
        if (t == 75) books(p, "after a second");
    }
}
