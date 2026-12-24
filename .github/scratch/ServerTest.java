package com.captaincody.easystorageexpanded.selftest;
import com.captaincody.easystorageexpanded.block.*;
import com.captaincody.easystorageexpanded.registry.*;
import com.captaincody.easystorageexpanded.storage.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
@EventBusSubscriber(modid = "easystorageexpanded")
public class ServerTest {
    static int t;
    static TerminalBlockEntity put(ServerLevel l, int x, int z, int tier) {
        BlockPos at = new BlockPos(x, -60, z);
        var s = ModBlocks.TERMINAL.get().defaultBlockState().setValue(TerminalBlock.FACING, Direction.SOUTH);
        l.setBlock(at, s, 3); l.setBlock(at.relative(TerminalBlock.directionToOtherHalf(s)), s.setValue(TerminalBlock.PART, TerminalPart.HOLDER), 3);
        var be = (TerminalBlockEntity) l.getBlockEntity(at);
        if (tier > 0) be.install(new ItemStack(ModItems.CRYSTALS.get(tier - 1).get()));
        return be;
    }
    static void report(net.minecraft.server.MinecraftServer s, String when) {
        var be = (TerminalBlockEntity) s.overworld().getBlockEntity(new BlockPos(0, -60, -3)); long[] n = new long[4]; StringBuilder ench = new StringBuilder();
        be.items().forEach((r, a) -> { n[0]++; n[1] += a; if (r.toStack().isEnchanted()) ench.append(r.toStack().getEnchantments()); }); be.fluids().forEach((r, a) -> { n[2]++; n[3] += a; });
        com.captaincody.easystorageexpanded.EasyStorageExpanded.LOGGER.info("SELFTEST {}: {} kinds, {} items, {} fluids, {} mB, enchants {}", when, n[0], n[1], n[2], n[3], ench);
    }
    @SubscribeEvent static void started(net.neoforged.neoforge.event.server.ServerStartedEvent e) {
        if (e.getServer().overworld().getBlockEntity(new BlockPos(0, -60, -3)) instanceof TerminalBlockEntity) { report(e.getServer(), "AFTER RESTART"); e.getServer().halt(false); }
    }
    @SubscribeEvent static void serverTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) {
        if (t > 20 && new java.io.File("stopme").exists() && e.getServer().isRunning()) { report(e.getServer(), "BEFORE STOP"); e.getServer().halt(false); }
    }
    @SubscribeEvent static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return; t++;
        if (t > 600 && t < 700) { var st = ((TerminalBlockEntity) p.level().getBlockEntity(new BlockPos(3, -60, -3))).crystals().getLast().store(); st.insertNow(ItemResource.of(Items.DIRT), 1); }
        if (t % 100 == 0) com.captaincody.easystorageexpanded.EasyStorageExpanded.LOGGER.info("SELFTEST tick {} avg {} ms", t, p.level().getServer().getAverageTickTimeNanos() / 1e6);
        ServerLevel l = p.level();
        if (t == 20) {
            for (int x = -5; x < 7; x++) for (int y = 0; y < 3; y++) l.setBlock(new BlockPos(x, -60 + y, -5), (x + y) % 2 == 0 ? Blocks.OAK_PLANKS.defaultBlockState() : Blocks.BIRCH_PLANKS.defaultBlockState(), 3);
            var be = put(l, 0, -3, 2);
            put(l, -3, -3, 0); put(l, 3, -3, 11);
            var es = ModBlocks.EXTENDER.get().defaultBlockState().setValue(ExtenderBlock.FACING, Direction.SOUTH);
            l.setBlock(new BlockPos(-1, -60, -3), es, 3); l.setBlock(new BlockPos(0, -60, -4), es, 3);
            var ex = (ExtenderBlockEntity) l.getBlockEntity(new BlockPos(-1, -60, -3)); for (int k = 0; k < 7; k++) ex.install(new ItemStack(ModItems.CRYSTALS.get(k + 2).get()));
            ((ExtenderBlockEntity) l.getBlockEntity(new BlockPos(0, -60, -4))).install(new ItemStack(ModItems.CRYSTALS.get(10).get()));
            be.install(new ItemStack(Items.CRAFTING_TABLE)); be.install(new ItemStack(Items.FURNACE)); be.install(new ItemStack(Items.FURNACE));
            be.install(new ItemStack(Items.BLAST_FURNACE)); be.install(new ItemStack(Items.SMOKER)); be.install(new ItemStack(ModItems.FLUID_TANKS.get(1).get()));
            be.items().insertNow(ItemResource.of(Items.IRON_INGOT), 1500); be.items().insertNow(ItemResource.of(Items.STICK), 120);
            ItemStack sword = new ItemStack(Items.IRON_SWORD); sword.enchant(l.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS), 3); be.items().insertNow(ItemResource.of(sword), 1);
            int i = 0; for (Item it : BuiltInRegistries.ITEM) { if (i++ % 13 == 0 && it != Items.AIR) be.items().insertNow(ItemResource.of(it), 1 + (i * 37) % 2047); }
            be.fluids().insertNow(FluidResource.of(Fluids.WATER), 64500); be.fluids().insertNow(FluidResource.of(Fluids.LAVA), 200000);
            if (GasSupport.isLoaded()) { be.install(new ItemStack(ModItems.GAS_TANKS.get(0).get()));
                for (String g : new String[]{"hydrogen","oxygen","chlorine"}) be.gases().insertNow(GasSupport.type().codec().parse(net.minecraft.nbt.NbtOps.INSTANCE, net.minecraft.nbt.StringTag.valueOf("mekanism:" + g)).getOrThrow(), 12000); }
            { var big = (TerminalBlockEntity) l.getBlockEntity(new BlockPos(3, -60, -3)); long a = System.nanoTime(); var st = big.crystals().getLast().store();
              for (int k = 0; k < 60000; k++) st.insertNow(ItemResource.of(Items.PAPER).with(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Paper " + k)), 1 + k % 64);
              st.insertNow(ItemResource.of(Items.STONE), 2_000_000_000);
              long b = System.nanoTime(); st.fullness(); long d = System.nanoTime(); com.captaincody.easystorageexpanded.EasyStorageExpanded.LOGGER.info("SELFTEST BIG {} kinds, insert {} ms, fullness {} us", st.types(), (b - a) / 1000000, (d - b) / 1000); }
            var c = be.cooking(Station.FURNACE).items(); c.setItem(0, new ItemStack(Items.RAW_GOLD, 64)); c.setItem(1, new ItemStack(Items.COAL, 20));
            p.getInventory().setItem(9, ModItems.CRYSTALS.get(2).get().getDefaultInstance()); p.getInventory().setItem(0, new ItemStack(ModItems.TERMINAL.get(), 3));
            for (int k = 0; k < 8; k++) { p.getInventory().setItem(10 + k, new ItemStack(ModItems.CRYSTALS.get(k).get())); p.getInventory().setItem(19 + k, new ItemStack(ModItems.FLUID_TANKS.get(k).get())); }
            p.getInventory().setItem(1, new ItemStack(ModItems.EXTENDER.get(), 2)); p.getInventory().setItem(2, new ItemStack(Items.IRON_BLOCK, 9)); p.getInventory().setItem(30, new ItemStack(Items.WATER_BUCKET));
            p.teleportTo(l, 0.0, -60, 0.2, java.util.Set.of(), 180, 22, true);
        }
    }
}
