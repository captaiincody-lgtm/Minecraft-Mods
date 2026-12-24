package com.captaincody.easyenergyexpanded.test;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.Consumer;
import com.captaincody.easyenergyexpanded.EasyEnergyExpanded;
import com.captaincody.easyenergyexpanded.crystal.*;
import com.captaincody.easyenergyexpanded.reactor.*;
import com.captaincody.easyenergyexpanded.registry.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.*;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
/** Real cables of other mods between a star, a casing port and crystals. */
public final class CableTests {
    static final BlockPos AT = new BlockPos(14, 2, 14);
    static final long T1 = EnergyCrystalItem.capacity(1);
    static final String[] CABLES = {"pipez:energy_pipe", "enderio:energy", "enderio:vibrant_energy", 
            "powah:energy_cable_starter", "powah:energy_cable_nitro", "energizedpower:copper_cable", "energizedpower:energized_crystal_matrix_cable",
            "mekanism:basic_universal_cable", "mekanism:ultimate_universal_cable"};
    static void add(DeferredRegister<Consumer<GameTestHelper>> tests) {
        for (String c : CABLES) { if (!ModList.get().isLoaded(c.split(":")[0])) continue; String n = "cable_" + c.replace(':', '_') + "_";
            tests.register(n + "star_to_crystal", () -> t -> line(t, c, false));
            tests.register(n + "cable_first", () -> t -> line(t, c, true));
            tests.register(n + "port", () -> t -> port(t, c));
            tests.register(n + "crystal_down", () -> t -> crystals(t, c, true));
            tests.register(n + "crystal_side", () -> t -> crystals(t, c, false));
            tests.register(n + "full", () -> t -> full(t, c));
            tests.register(n + "loop", () -> t -> loop(t, c)); }
    }
    static void load(GameTestHelper t) { for (int x = -4; x <= 32; x += 16) for (int z = -4; z <= 32; z += 16) { BlockPos a = t.absolutePos(new BlockPos(x, 2, z)); t.getLevel().setChunkForced(a.getX() >> 4, a.getZ() >> 4, true); } }
    static void log(String s, Object... a) { EasyEnergyExpanded.LOG.info("CABLES " + s, a); }
    /** Placed the way a player does it, so that it looks for its neighbours itself. */
    static void place(GameTestHelper t, String c, BlockPos p) {
        if (c.startsWith("enderio:")) { EioLink.place(t, p, c.substring(8)); return; }
        Block b = BuiltInRegistries.BLOCK.getValue(Identifier.parse(c));
        if (b == Blocks.AIR) { StringBuilder s = new StringBuilder(); BuiltInRegistries.BLOCK.keySet().stream().filter(i -> i.getNamespace().equals(c.split(":")[0]) && i.getPath().contains("cable")).forEach(i -> s.append(i).append(' ')); t.fail("no block " + c + ", there are " + s); }
        BlockPos at = t.absolutePos(p); var hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false); var stack = new ItemStack(b);
        var state = b.getStateForPlacement(new BlockPlaceContext(t.getLevel(), null, InteractionHand.MAIN_HAND, stack, hit));
        t.getLevel().setBlockAndUpdate(at, state); b.setPlacedBy(t.getLevel(), at, state, null, stack);
    }
    /** Sets the end that takes power out, for the mods where a player has to. */
    static void pull(GameTestHelper t, String c, BlockPos p, Direction from) {
        BlockPos at = t.absolutePos(p);
        if (c.startsWith("pipez")) PipezLink.pull(t, at, from);
        else if (c.startsWith("enderio")) EioLink.pull(t, p, c.substring(8), from);
        else if (c.startsWith("mekanism")) try {
            Object tile = t.getLevel().getBlockEntity(at); Object x = find(tile.getClass(), "getTransmitter").invoke(tile); Class<?> ct = Class.forName("mekanism.common.lib.transmitter.ConnectionType");
            find(x.getClass(), "setConnectionTypeRaw").invoke(x, from, ct.getField("PULL").get(null)); find(x.getClass(), "onModeChange").invoke(x, from); find(x.getClass(), "refreshConnections", 0).invoke(x); find(x.getClass(), "notifyTileChange").invoke(x);
        } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }
    static Method find(Class<?> c, String n, int... count) { for (Method m : c.getMethods()) if (m.getName().equals(n) && (count.length == 0 || m.getParameterCount() == count[0]) && !m.isBridge()) return m; throw new RuntimeException(n); }
    static StarReactorBlockEntity star(GameTestHelper t, BlockPos p) {
        t.setBlock(p, ModBlocks.STAR_REACTOR.get()); var r = t.getBlockEntity(p, StarReactorBlockEntity.class);
        set(r, 1);
        try (Transaction x = Transaction.openRoot()) { r.water().insert(FluidResource.of(Fluids.WATER), StarTier.WATER_CAPACITY, x); x.commit(); }
        return r;
    }
    static void set(StarReactorBlockEntity r, int tier) { ItemStack s = new ItemStack(ModItems.STAR_REACTOR.get()); s.set(ModDataComponents.STAR.get(), new ModDataComponents.Star(5, tier)); r.applyComponentsFromItemStack(s); }
    static CrystalHolderBlockEntity crystal(GameTestHelper t, BlockPos p, long charge) {
        t.setBlock(p, ModBlocks.CRYSTAL_HOLDER.get()); var h = t.getBlockEntity(p, CrystalHolderBlockEntity.class);
        t.assertTrue(h.install(EnergyCrystalItem.withCharge(new ItemStack(ModItems.CRYSTALS.get(0).get()), charge)), "crystal goes in"); return h;
    }
    static long held(GameTestHelper t, BlockPos p) { long m = 0; for (Direction d : Direction.values()) { var e = t.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.Energy.BLOCK, t.absolutePos(p), d); if (e != null) m = Math.max(m, e.getAmountAsLong()); } return m; }
    static void line(GameTestHelper t, String c, boolean late) {
        load(t); BlockPos end = AT.east(4); StarReactorBlockEntity[] r = new StarReactorBlockEntity[1]; CrystalHolderBlockEntity[] h = new CrystalHolderBlockEntity[1];
        Runnable ends = () -> { r[0] = star(t, AT); h[0] = crystal(t, end, 0); }; Runnable cable = () -> { for (int i = 1; i < 4; i++) place(t, c, AT.east(i)); };
        t.runAfterDelay(5, () -> { (late ? cable : ends).run(); });
        t.runAfterDelay(25, () -> (late ? ends : cable).run());
        t.runAfterDelay(35, () -> pull(t, c, AT.east(1), Direction.WEST));
        long[] n = new long[1]; t.runAfterDelay(60, () -> n[0] = h[0].charge());
        t.runAfterDelay(260, () -> { log("{} star_to_crystal{}: {} FE/t arrives of {} made, {} waits in the star", c, late ? " (cable first)" : "", (h[0].charge() - n[0]) / 200, r[0].power(), r[0].storedEnergy());
            t.assertTrue(h[0].charge() > n[0], "power arrives, got " + h[0].charge()); t.succeed(); });
    }
    static void port(GameTestHelper t, String c) {
        load(t); var r = star(t, AT); BlockPos off = new BlockPos(1, 0, 0); t.assertTrue(CasingShape.of(2).partAt(off) == CasingShape.Part.PORT, "port there");
        CrystalHolderBlockEntity h = crystal(t, AT.east(4), 0); for (int i = 2; i < 4; i++) place(t, c, AT.east(i));
        t.runAfterDelay(20, () -> { t.assertTrue(h.charge() == 0, "nothing yet"); set(r, 2); var p = t.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
            p.getInventory().add(new ItemStack(ModItems.STAR_CASING.get(), 16)); p.getInventory().add(new ItemStack(ModItems.STAR_GLASS.get(), 5)); p.getInventory().add(new ItemStack(ModItems.STAR_PORT.get(), 4)); t.assertTrue(r.build(p), "builds"); });
        t.runAfterDelay(170, () -> { t.assertTrue(r.isFormed(), "formed"); pull(t, c, AT.east(2), Direction.WEST); });
        long[] n = new long[1]; t.runAfterDelay(200, () -> n[0] = h.charge());
        t.runAfterDelay(260, () -> { long got = h.charge() - n[0]; log("{} port: {} FE/t arrives of {} made", c, got / 60, r.power()); t.assertTrue(got > 0 || h.charge() == T1, "power arrives through the port, got " + got);
            // Broken casing: the port has to stop giving, and give again after a repair.
            t.setBlock(AT.offset(-1, 0, 0), Blocks.AIR); });
        t.runAfterDelay(320, () -> { t.assertTrue(!r.isFormed(), "broken"); n[0] = h.charge(); });
        t.runAfterDelay(360, () -> { log("{} port broken: {} FE/t", c, (h.charge() - n[0]) / 40); t.assertTrue(h.charge() == n[0], "a broken casing gives nothing through its port, got " + (h.charge() - n[0])); h.takeOut(); h.install(new ItemStack(ModItems.CRYSTALS.get(0).get()));
            t.setBlock(AT.offset(-1, 0, 0), ModBlocks.STAR_CASING.get()); });
        t.runAfterDelay(480, () -> { t.assertTrue(r.isFormed(), "repaired"); log("{} port repaired: {} in the crystal", c, h.charge()); t.assertTrue(h.charge() > 0, "power again after the repair"); t.succeed(); });
    }
    static void crystals(GameTestHelper t, String c, boolean down) {
        load(t); long all = 3_000_000; BlockPos from = down ? AT.above() : AT.west(); CrystalHolderBlockEntity a = crystal(t, from, all), b = crystal(t, AT.east(2), 0);
        t.runAfterDelay(5, () -> { place(t, c, AT); place(t, c, AT.east()); }); t.runAfterDelay(20, () -> { if (!down) pull(t, c, AT, Direction.WEST); else if (c.startsWith("pipez")) pull(t, c, AT, Direction.UP); });
        long[] n = new long[1]; t.runAfterDelay(40, () -> n[0] = b.charge());
        t.runAfterDelay(140, () -> { long sum = a.charge() + b.charge(); log("{} crystal_{}: {} FE/t, {} left, {} arrived, {} in the cable", c, down ? "down" : "side", (b.charge() - n[0]) / 100, a.charge(), b.charge(), all - sum);
            t.assertTrue(sum <= all, "no power from nothing: " + sum); if (down || c.matches("(pipez|mekanism).*")) t.assertTrue(b.charge() > 0, "arrives"); });
        t.runAfterDelay(400, () -> { long sum = a.charge() + b.charge(); log("{} crystal_{} later: {} left, {} arrived, {} in the cable", c, down ? "down" : "side", a.charge(), b.charge(), all - sum); t.assertTrue(sum <= all, "no power from nothing: " + sum); t.succeed(); });
    }
    static void full(GameTestHelper t, String c) {
        load(t); var r = star(t, AT); var h = crystal(t, AT.east(3), T1 - 20_000); for (int i = 1; i < 3; i++) place(t, c, AT.east(i)); t.runAfterDelay(10, () -> pull(t, c, AT.east(), Direction.WEST));
        t.runAfterDelay(500, () -> { log("{} full: crystal {} of {}, star {} of {}", c, h.charge(), T1, r.storedEnergy(), r.capacity()); t.assertTrue(h.charge() == T1, "fills to the top, got " + h.charge()); long held = held(t, AT.east()); log("{} full: the cable holds {}", c, held); t.assertTrue(r.storedEnergy() + held > 2_000_000, "nothing is lost"); t.succeed(); });
    }
    static void loop(GameTestHelper t, String c) { // out at the bottom, round the corner and back into the side of the same bank
        load(t); long all = 2_000_000; var h = crystal(t, AT.above(), all); t.setBlock(AT.above().east(), ModBlocks.CRYSTAL_HOLDER.get());
        place(t, c, AT); place(t, c, AT.east()); place(t, c, AT.east(2)); place(t, c, AT.east(2).above()); long[] n = new long[1];
        for (int i = 20; i < 400; i += 7) t.runAfterDelay(i, () -> { n[0] = Math.max(n[0], h.bank().stored()); t.assertTrue(h.bank().stored() <= all, "no power from nothing: " + h.bank().stored()); });
        t.runAfterDelay(400, () -> { log("{} loop: {} of {}, at most {}", c, h.bank().stored(), all, n[0]); long held = held(t, AT); log("{} loop: the cable holds {}", c, held); t.assertTrue(h.bank().stored() + held >= all * 0.98, "isn't lost"); t.succeed(); });
    }
}
