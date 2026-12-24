package com.captaincody.easyenergyexpanded.selftest;
import com.captaincody.easyenergyexpanded.crystal.*;
import com.captaincody.easyenergyexpanded.reactor.*;
import com.captaincody.easyenergyexpanded.registry.*;
import com.captaincody.easystorageexpanded.block.*;
import com.captaincody.easytoolsexpanded.tool.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.transfer.item.ItemResource;
@EventBusSubscriber(modid = "easyenergyexpanded")
public class ServerTest {
    static int t, page, s; static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    static final BlockPos TERM = new BlockPos(0, -60, 0), BENCH = new BlockPos(5, -60, 0), STAR = new BlockPos(14, -60, -4), BIG = new BlockPos(19, -60, -4), SMALL = new BlockPos(9, -60, 4), SC = new BlockPos(13, -60, 4);
    static void cmd(ServerPlayer p, String c) { p.level().getServer().getCommands().performPrefixedCommand(p.level().getServer().createCommandSourceStack(), c); }
    static void place(ServerLevel l, String id, BlockPos at) {
        Block b = BuiltInRegistries.BLOCK.getValue(Identifier.parse(id)); var stack = new ItemStack(b);
        var st = b.getStateForPlacement(new BlockPlaceContext(l, null, InteractionHand.MAIN_HAND, stack, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false))); l.setBlockAndUpdate(at, st); b.setPlacedBy(l, at, st, null, stack);
    }
    static StarReactorBlockEntity star(ServerLevel l, BlockPos b, int tier) {
        l.setBlock(b.below(), Blocks.WATER.defaultBlockState(), 3); l.setBlock(b, ModBlocks.STAR_REACTOR.get().defaultBlockState(), 3);
        ItemStack i = new ItemStack(ModItems.STAR_REACTOR.get()); i.set(ModDataComponents.STAR.get(), new ModDataComponents.Star(5, tier)); var r = (StarReactorBlockEntity) l.getBlockEntity(b); r.applyComponentsFromItemStack(i); return r;
    }
    static void crystal(ServerLevel l, BlockPos c, int size) { for (int x = 0; x < size; x++) for (int z = 0; z < size; z++) l.setBlock(c.offset(x, 0, z), ModBlocks.CRYSTAL_HOLDER.get().defaultBlockState(), 3); ((CrystalHolderBlockEntity) l.getBlockEntity(c)).install(new ItemStack(ModItems.CRYSTALS.get(size - 1).get())); }
    static void report(MinecraftServer m, String when) { ServerLevel l = m.overworld(); for (BlockPos b : new BlockPos[]{TERM, STAR, BIG, SMALL, SC}) l.getChunk(b);
        if (!(l.getBlockEntity(TERM) instanceof TerminalBlockEntity te)) { LOG.info("SELFTEST {}: NOTHING THERE", when); return; }
        long[] n = new long[3]; te.items().forEach((r, a) -> { n[0]++; n[1] += a; n[2] += (long) ItemStack.CODEC.encodeStart(l.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), r.toStack()).getOrThrow().toString().hashCode() * a; });
        LOG.info("SELFTEST {}: terminal {} types {} items data {}, crystals {} and {} FE, casing formed {}", when, n[0], n[1], n[2], ((CrystalHolderBlockEntity) l.getBlockEntity(BIG)).charge(), ((CrystalHolderBlockEntity) l.getBlockEntity(SC)).charge(), ((StarReactorBlockEntity) l.getBlockEntity(STAR)).isFormed()); }
    @SubscribeEvent static void server(net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) {
        MinecraftServer m = e.getServer(); s++;
        if (new java.io.File("again").exists()) { if (s == 1) for (int x = -1; x < 3; x++) for (int z = -2; z < 2; z++) m.overworld().setChunkForced(x, z, true); if (s == 1) report(m, "AFTER RESTART"); if (s == 200) { report(m, "10 SECONDS LATER"); m.halt(false); } }
        else if (s % 20 == 0 && new java.io.File("stopme").exists() && m.isRunning()) { report(m, "BEFORE STOP"); m.halt(false); }
    }
    static void look(ServerPlayer p, double x, double y, double z, double fx, double fy, double fz) { cmd(p, "tp @a " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz); }
    static void shot(int at, Runnable set) { if (t == at) set.run(); if (t == at + 70) LOG.info("SELFTEST PAGE {}", page++); }
    @SubscribeEvent static void tick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return; t++; ServerLevel l = p.level();
        if (t % 200 == 0) LOG.info("SELFTEST tick {} avg {} ms", t, l.getServer().getAverageTickTimeNanos() / 1e6);
        if (t == 5) { cmd(p, "time set 6000"); p.getAbilities().flying = true; p.onUpdateAbilities(); }
        if (t == 40) {
            var st = com.captaincody.easystorageexpanded.registry.ModBlocks.TERMINAL.get().defaultBlockState().setValue(TerminalBlock.FACING, Direction.SOUTH);
            l.setBlock(TERM, st, 3); l.setBlock(TERM.relative(TerminalBlock.directionToOtherHalf(st)), st.setValue(TerminalBlock.PART, TerminalPart.HOLDER), 3); var te = (TerminalBlockEntity) l.getBlockEntity(TERM);
            te.install(new ItemStack(com.captaincody.easystorageexpanded.registry.ModItems.CRYSTALS.get(3).get())); te.install(new ItemStack(Items.CRAFTING_TABLE));
            for (EteMaterial m : EteMaterial.all()) for (ToolType k : ToolType.values()) { ItemStack i = ToolBuilder.buildTool(k, m, m, l.registryAccess()); if (!i.isEmpty()) te.items().insertNow(ItemResource.of(i), 1); }
            for (int i = 0; i < 7; i++) te.items().insertNow(ItemResource.of(EnergyCrystalItem.charged(new ItemStack(ModItems.CRYSTALS.get(i).get()))), 1); te.items().insertNow(ItemResource.of(ModItems.STAR_CASING.get()), 500); te.items().insertNow(ItemResource.of(Items.IRON_INGOT), 900);
            place(l, "easytoolsexpanded:workbench", BENCH); l.setBlock(BENCH, l.getBlockState(BENCH).setValue(com.captaincody.easytoolsexpanded.block.WorkbenchBlock.FACING, Direction.NORTH), 3);
            crystal(l, BIG, 2); star(l, STAR, 2); star(l, SMALL, 1); crystal(l, SC, 1); for (int x = 16; x < 19; x++) place(l, "powah:energy_cable_nitro", new BlockPos(x, -60, -4)); for (int x = 10; x < 13; x++) place(l, "energizedpower:copper_cable", new BlockPos(x, -60, 4));
            p.setItemInHand(InteractionHand.MAIN_HAND, ToolBuilder.buildTool(ToolType.PICKAXE, EteMaterial.byId("diamond").get(), EteMaterial.byId("diamond").get(), l.registryAccess()));
        }
        if (t == 50) { LOG.info("SELFTEST builds {}", ((StarReactorBlockEntity) l.getBlockEntity(STAR)).build(p)); }
        if (t == 250) LOG.info("SELFTEST star formed {}, big crystal {} FE, small crystal {} FE", ((StarReactorBlockEntity) l.getBlockEntity(STAR)).isFormed(), ((CrystalHolderBlockEntity) l.getBlockEntity(BIG)).charge(), ((CrystalHolderBlockEntity) l.getBlockEntity(SC)).charge());
        shot(260, () -> look(p, 9, -54, 12, 10, -59, -2));
        shot(360, () -> look(p, 17, -57, 2.5, 17, -59, -4));
        shot(460, () -> { look(p, 0.5, -60, 2.8, 0.5, -59.5, 0); });
        if (t == 480) use(p, TERM);
        shot(560, () -> { p.closeContainer(); look(p, 5, -60, 2.8, 5, -59.5, 0); }); if (t == 580) use(p, BENCH);
        shot(660, () -> { p.closeContainer(); look(p, 9.5, -60, 7, 9.5, -59.5, 4); }); if (t == 680) use(p, SMALL);
        shot(760, () -> { p.closeContainer(); look(p, 11.5, -58, 8, 11.5, -60, 4); });
        shot(860, () -> look(p, 2.5, -58.5, 5, 2.5, -60, 0));
        if (t == 960) { cmd(p, "save-all flush"); LOG.info("SELFTEST SAVED"); }
    }
    static void use(ServerPlayer p, BlockPos b) { p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY); LOG.info("SELFTEST use {}: {}", p.level().getBlockState(b).getBlock(), p.level().getBlockState(b).useWithoutItem(p.level(), p, new BlockHitResult(Vec3.atCenterOf(b), Direction.SOUTH, b, false))); }
}
