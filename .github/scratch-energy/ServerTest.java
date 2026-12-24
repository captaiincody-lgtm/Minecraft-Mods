package com.captaincody.easyenergyexpanded.selftest;
import com.captaincody.easyenergyexpanded.crystal.*;
import com.captaincody.easyenergyexpanded.reactor.*;
import com.captaincody.easyenergyexpanded.registry.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
@EventBusSubscriber(modid = "easyenergyexpanded")
public class ServerTest {
    static int t; static int page;
    static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    static final int[] X = {0, 6, 14, 24, 38, 60, 95};
    static void cmd(ServerPlayer p, String c) { p.level().getServer().getCommands().performPrefixedCommand(p.level().getServer().createCommandSourceStack(), c); }
    static StarReactorBlockEntity at(ServerLevel l, int x, int z) { return (StarReactorBlockEntity) l.getBlockEntity(new BlockPos(x, -60, z)); }
    static void reactor(ServerPlayer p, int x, int z, int tier, int heat) {
        ServerLevel l = p.level(); BlockPos b = new BlockPos(x, -60, z);
        l.setBlock(b, ModBlocks.STAR_REACTOR.get().defaultBlockState(), 3);
        l.setBlock(b.below().north(), Blocks.WATER.defaultBlockState(), 3);
        ItemStack s = new ItemStack(ModItems.STAR_REACTOR.get()); s.set(ModDataComponents.STAR.get(), new ModDataComponents.Star(heat, tier));
        at(l, x, z).applyComponentsFromItemStack(s);
        try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) { at(l, x, z).water().insert(net.neoforged.neoforge.transfer.fluid.FluidResource.of(net.minecraft.world.level.material.Fluids.WATER), 16000, tx); tx.commit(); }
    }
    static void crystal(ServerLevel l, int x, int z, int tier, double fill) {
        for (int a = 0; a < tier; a++) for (int b = 0; b < tier; b++) l.setBlock(new BlockPos(x + a, -60, z + b), ModBlocks.CRYSTAL_HOLDER.get().defaultBlockState(), 3);
        ItemStack s = new ItemStack(ModItems.CRYSTALS.get(tier - 1).get()); EnergyCrystalItem.withCharge(s, (long) (EnergyCrystalItem.capacity(tier) * fill));
        LOG.info("SELFTEST install {} {}", tier, ((CrystalHolderBlockEntity) l.getBlockEntity(new BlockPos(x, -60, z))).install(s));
    }
    static void look(ServerPlayer p, double x, double y, double z, double fx, double fy, double fz) { cmd(p, "tp @a " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz); }
    static void shot(int at, ServerPlayer p, Runnable set) { if (t == at) set.run(); if (t == at + 70) LOG.info("SELFTEST PAGE {}", page++); }
    @SubscribeEvent static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return; t++; ServerLevel l = p.level();
        if (t % 100 == 0) LOG.info("SELFTEST tick {} avg {} ms", t, l.getServer().getAverageTickTimeNanos() / 1e6);
        if (t == 5) { cmd(p, "gamemode creative @a"); cmd(p, "time set 14500"); p.getAbilities().flying = true; p.onUpdateAbilities(); look(p, 50, -40, 40, 50, -50, 0); }
        if (t == 60) for (int i = 0; i < 7; i++) reactor(p, X[i], 0, i + 1, 5);
        if (t == 70) for (int i = 1; i < 7; i++) if (i != 5) LOG.info("SELFTEST build {} {}", i + 1, at(l, X[i], 0).build(p));
        if (t == 80) { int x = 0; for (int i = 1; i <= 7; i++) { crystal(l, x, 50, i, i == 2 ? 0.0 : i == 3 ? 0.5 : 1); x += i + 2; } }
        if (t == 260) for (int i = 0; i < 7; i++) { var r = at(l, X[i], 0); LOG.info("SELFTEST tier {} formed {} lit {} power {} stored {}", r.tier(), r.isFormed(), r.isLit(), r.power(), r.storedEnergy()); }
        shot(280, p, () -> look(p, 8, -57.5, 8.5, 8, -58.5, 0));
        shot(400, p, () -> look(p, 31, -55, 15, 31, -56, 0));
        shot(520, p, () -> { LOG.info("SELFTEST build 6 {}", at(l, X[5], 0).build(p)); look(p, 60, -54, 24, 60, -53, 0); });
        if (t == 560) LOG.info("SELFTEST PAGE {}", page++);
        if (t == 640) at(l, X[5], 0).checkSoon();
        shot(680, p, () -> look(p, 60, -54, 24, 60, -53, 0));
        shot(800, p, () -> look(p, 95, -55, 30, 95, -49, 0));
        shot(920, p, () -> look(p, 95 + 14, -56, 17, 95, -50, 0));
        shot(1040, p, () -> look(p, 24, -52, 74, 22, -57, 50));
        shot(1160, p, () -> look(p, 1.5, -58, 55, 5, -59, 50));
        shot(1280, p, () -> { l.setBlock(new BlockPos(17, -58, 20), Blocks.STONE.defaultBlockState(), 3); reactor(p, 17, 20, 3, 5); at(l, 17, 20).build(p); look(p, 17, -56, 34, 17, -57, 20); });
        if (t == 1300) l.setBlock(new BlockPos(20, -58, 20), Blocks.STONE.defaultBlockState(), 3);
        if (t == 1400) at(l, 17, 20).toggleOutline();
        shot(1420, p, () -> look(p, 17, -54, 36, 17, -57, 20));
        shot(1540, p, () -> { cmd(p, "gamemode survival @a"); cmd(p, "give @a easyenergyexpanded:star_casing 90"); cmd(p, "give @a easyenergyexpanded:star_glass 20"); cmd(p, "give @a netherite_ingot 4"); cmd(p, "tp @a 17 -59 24"); at(l, 17, 20).open(p); });
        shot(1660, p, () -> { p.closeContainer(); cmd(p, "tp @a 0 -59 3"); reactor(p, 0, 0, 1, 2); at(l, 0, 0).boosterSlot().setItem(0, new ItemStack(Items.GLOWSTONE_DUST, 3)); cmd(p, "give @a gold_ingot 9"); at(l, 0, 0).open(p); });
        shot(1780, p, () -> { p.closeContainer(); cmd(p, "gamemode creative @a"); cmd(p, "time set 4000"); p.getAbilities().flying = true; p.onUpdateAbilities(); look(p, 52, -44, 62, 55, -52, 0); });
        if (t == 1880) LOG.info("SELFTEST DONE");
    }
}
