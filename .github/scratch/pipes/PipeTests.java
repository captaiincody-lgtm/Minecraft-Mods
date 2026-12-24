package com.captaincody.easystorageexpanded.test;
import java.util.*;
import java.util.function.*;
import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.captaincody.easystorageexpanded.block.*;
import com.captaincody.easystorageexpanded.registry.*;
import com.captaincody.easystorageexpanded.storage.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;
/** Pipe sits on top of a target; a chest or a second terminal's holder sits on top of the pipe. */
public final class PipeTests {
    public interface Link { void place(GameTestHelper test, BlockPos pipe, Direction from); }
    static final BlockPos SCREEN = new BlockPos(2, 2, 2);
    static final Map<String, BlockPos> TARGETS = Map.of("holder", SCREEN.west(), "screen", SCREEN, "extender", SCREEN.east());
    @SuppressWarnings("unchecked")
    static void add(DeferredRegister<Consumer<GameTestHelper>> tests) {
        for (String c : new String[]{"PackLinks", "MekLinks"}) {
            Map<String, Link> links;
            try { links = (Map<String, Link>) Class.forName("com.captaincody.easystorageexpanded.test." + c).getField("LINKS").get(null); }
            catch (ClassNotFoundException e) { continue; } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
            links.forEach((name, link) -> {
                String kind = name.substring(name.indexOf('_') + 1);
                TARGETS.forEach((where, at) -> {
                    for (boolean in : new boolean[]{true, false}) tests.register("pipe_" + name + "_" + where + (in ? "_in" : "_out"), () -> t -> run(t, link, kind, at, in));
                });
                if (kind.equals("item")) { tests.register("pipe_" + name + "_full", () -> t -> full(t, link)); tests.register("pipe_" + name + "_swap", () -> t -> swap(t, link)); }
            });
        }
    }
    static TerminalBlockEntity terminal(GameTestHelper t, BlockPos screen) {
        BlockState s = ModBlocks.TERMINAL.get().defaultBlockState();
        for (BlockPos f : new BlockPos[]{screen, screen.west(), screen.east()}) { BlockPos a = t.absolutePos(f); t.getLevel().setChunkForced(a.getX() >> 4, a.getZ() >> 4, true); }
        t.setBlock(screen, s); t.setBlock(screen.west(), s.setValue(TerminalBlock.PART, TerminalPart.HOLDER));
        TerminalBlockEntity be = t.getBlockEntity(screen, TerminalBlockEntity.class);
        be.install(new ItemStack(ModItems.CRYSTALS.get(0).get())); be.install(new ItemStack(ModItems.FLUID_TANKS.get(0).get()));
        if (GasSupport.isLoaded()) be.install(new ItemStack(ModItems.GAS_TANKS.get(0).get()));
        return be;
    }
    static Resource hydrogen() { return GasSupport.type().codec().parse(net.minecraft.nbt.NbtOps.INSTANCE, net.minecraft.nbt.StringTag.valueOf("mekanism:hydrogen")).getOrThrow(); }
    static void put(TerminalBlockEntity b, String k, long n) { switch (k) { case "item" -> b.items().insertNow(ItemResource.of(Items.COBBLESTONE), (int) n); case "fluid" -> b.fluids().insertNow(FluidResource.of(Fluids.WATER), (int) n); default -> b.gases().insertNow(hydrogen(), (int) n); } }
    static long amount(TerminalBlockEntity b, String k) { return switch (k) { case "item" -> b.items() == null ? 0 : b.items().amountOf(ItemResource.of(Items.COBBLESTONE)); case "fluid" -> b.fluids().amountOf(FluidResource.of(Fluids.WATER)); default -> b.gases().amountOf(hydrogen()); }; }
    static Container chest(GameTestHelper t, BlockPos at) { return (Container) t.getLevel().getBlockEntity(t.absolutePos(at)); }
    static void eq(GameTestHelper t, long a, long b, String what) { t.assertTrue(a == b, what + ": expected " + b + " but got " + a); }
    static void run(GameTestHelper t, Link link, String kind, BlockPos at, boolean in) {
        TerminalBlockEntity main = terminal(t, SCREEN); t.setBlock(SCREEN.east(), ModBlocks.EXTENDER.get());
        BlockPos pipe = at.above(), end = pipe.above(); long n = kind.equals("item") ? 40 : 5000;
        TerminalBlockEntity other; Container box;
        if (kind.equals("item")) { t.setBlock(end, Blocks.CHEST); box = chest(t, end); other = null; if (in) box.setItem(0, new ItemStack(Items.COBBLESTONE, (int) n)); }
        else { box = null; other = terminal(t, end.east()); if (in) put(other, kind, n); }
        if (!in) put(main, kind, n);
        LongSupplier far = () -> box != null ? box.countItem(Items.COBBLESTONE) : amount(other, kind);
        t.runAfterDelay(5, () -> { link.place(t, pipe, in ? Direction.UP : Direction.DOWN);
            t.succeedWhen(() -> { eq(t, amount(main, kind), in ? n : 0, link(t, pipe) + " in terminal"); eq(t, far.getAsLong(), in ? 0 : n, "at the other end"); }); });
    }
    static String link(GameTestHelper t, BlockPos p) { BlockPos a = t.absolutePos(p); String s = a.toShortString() + " chunk " + (a.getX() & 15) + "/" + (a.getZ() & 15) + " ";
        for (int dx = -1; dx < 2; dx++) for (int dz = -1; dz < 2; dz++) s += t.getLevel().hasChunk((a.getX() >> 4) + dx, (a.getZ() >> 4) + dz) ? "L" : "-"; s += t.getLevel().shouldTickBlocksAt(a) ? " ticks" : " NOTICK"; s += t.getLevel().isPositionEntityTicking(a) ? " ENTITYTICKS" : " NOENTITYTICKS";
        if (t.getLevel().getBlockEntity(a) instanceof net.minecraft.world.level.block.entity.BlockEntity be && be.getClass().getName().contains("moderndynamics")) try { for (Object h : (Object[]) be.getClass().getMethod("getHosts").invoke(be)) s += " conn " + h.getClass().getField("inventoryConnections").get(h) + "/" + h.getClass().getField("pipeConnections").get(h); } catch (ReflectiveOperationException e) { s += e; }
        return s; }
    static void full(GameTestHelper t, Link link) {
        TerminalBlockEntity main = terminal(t, SCREEN); put(main, "item", 250); t.setBlock(SCREEN.above(2), Blocks.CHEST);
        Container box = chest(t, SCREEN.above(2)); box.setItem(0, new ItemStack(Items.COBBLESTONE, 10)); box.setItem(1, new ItemStack(Items.DIRT, 5));
        link.place(t, SCREEN.above(), Direction.UP);
        t.runAfterDelay(600, () -> { EasyStorageExpanded.LOGGER.info("PIPES full: terminal {} chest {} dirt {}", amount(main, "item"), box.countItem(Items.COBBLESTONE), main.items().amountOf(ItemResource.of(Items.DIRT)));
            eq(t, amount(main, "item"), 256, "terminal is full"); eq(t, box.countItem(Items.COBBLESTONE), 4, "left in the chest"); eq(t, main.items().amountOf(ItemResource.of(Items.DIRT)), 5, "dirt still goes in"); t.succeed(); });
    }
    static void swap(GameTestHelper t, Link link) {
        TerminalBlockEntity main = terminal(t, SCREEN); t.setBlock(SCREEN.above(2), Blocks.CHEST); Container box = chest(t, SCREEN.above(2));
        for (int i = 0; i < 2; i++) box.setItem(i, new ItemStack(Items.COBBLESTONE, 60));
        link.place(t, SCREEN.above(), Direction.UP); ItemStack[] out = new ItemStack[1]; long[] n = new long[2];
        t.runAfterDelay(60, () -> { n[0] = amount(main, "item"); out[0] = main.parts().removeItem(TerminalBlockEntity.CRYSTAL_SLOT, 1); });
        t.runAfterDelay(200, () -> { EasyStorageExpanded.LOGGER.info("PIPES swap: stored {} chest {} while the crystal is out", n[0], box.countItem(Items.COBBLESTONE)); n[1] = box.countItem(Items.COBBLESTONE); main.install(out[0]); eq(t, amount(main, "item"), n[0], "crystal kept its items"); });
        t.runAfterDelay(210, () -> t.succeedWhen(() -> { eq(t, amount(main, "item"), 120, "everything arrives"); eq(t, box.countItem(Items.COBBLESTONE), 0, "chest empty"); }));
    }
}
