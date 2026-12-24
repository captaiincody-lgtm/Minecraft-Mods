package com.captaincody.easystorageexpanded.test;
import java.util.*;
import com.enderio.enderio.api.EnderIORegistries;
import com.enderio.enderio.api.conduits.Conduit;
import com.enderio.enderio.api.io.RedstoneControl;
import com.enderio.enderio.content.conduits.bundle.ConduitBundleBlockEntity;
import com.enderio.enderio.content.conduits.type.fluid.FluidConduitConnectionConfig;
import com.enderio.enderio.content.conduits.type.item.ItemConduitConnectionConfig;
import com.enderio.enderio.init.*;
import dev.technici4n.moderndynamics.init.*;
import dev.technici4n.moderndynamics.pipe.PipeBlockEntity;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
public final class PackLinks {
    public static final Map<String, PipeTests.Link> LINKS = new LinkedHashMap<>();
    static {
        LINKS.put("pipez_item", (t, p, f) -> pipez(t, p, f, de.maxhenkel.pipez.blocks.ModBlocks.ITEM_PIPE.get()));
        LINKS.put("pipez_fluid", (t, p, f) -> pipez(t, p, f, de.maxhenkel.pipez.blocks.ModBlocks.FLUID_PIPE.get()));
        LINKS.put("enderio_item", (t, p, f) -> eio(t, p, f, true));
        LINKS.put("enderio_fluid", (t, p, f) -> eio(t, p, f, false));
        LINKS.put("moderndynamics_item", (t, p, f) -> md(t, p, f, MdBlocks.ITEM_PIPE.get()));
        LINKS.put("moderndynamics_fluid", (t, p, f) -> md(t, p, f, MdBlocks.FLUID_PIPE.get()));
    }
    static void hand(GameTestHelper t, BlockPos p, Block b) { // the way a player places it, so it looks for its neighbours itself
        var player = t.makeMockServerPlayerInLevel(); BlockPos at = t.absolutePos(p); player.setPos(at.getX() + 3, at.getY(), at.getZ() + 3);
        var stack = new net.minecraft.world.item.ItemStack(b); player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at), Direction.UP, at, false);
        stack.useOn(new net.minecraft.world.item.context.UseOnContext(t.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, stack, hit)); player.discard();
        t.assertBlockPresent(b, p);
    }
    static void pipez(GameTestHelper t, BlockPos p, Direction from, de.maxhenkel.pipez.blocks.PipeBlock b) {
        hand(t, p, b); for (Direction d : new Direction[]{Direction.UP, Direction.DOWN}) t.assertTrue(b.isConnected(t.getLevel(), t.absolutePos(p), d), "pipe connects " + d);
        b.setExtracting(t.getLevel(), t.absolutePos(p), from, true);
    }
    static void eio(GameTestHelper t, BlockPos p, Direction from, boolean item) {
        t.setBlock(p, EIOBlocks.CONDUIT_BUNDLE.get()); var be = t.getBlockEntity(p, ConduitBundleBlockEntity.class);
        Holder<Conduit<?, ?>> c = t.getLevel().registryAccess().lookupOrThrow(EnderIORegistries.Keys.CONDUIT).getOrThrow(item ? EIOConduits.ITEM : EIOConduits.FLUID);
        be.addConduit(c, null, null);
        for (Direction d : new Direction[]{Direction.UP, Direction.DOWN}) { t.assertTrue(be.getConnectionStatus(c, d).isConnected(), "conduit connects " + d); boolean x = d == from;
            be.setConnectionConfig(c, d, item ? ItemConduitConnectionConfig.DEFAULT.withIsInsert(!x).withIsExtract(x).withExtractRedstoneControl(RedstoneControl.ALWAYS_ACTIVE)
                    : FluidConduitConnectionConfig.DEFAULT.withIsInsert(!x).withIsExtract(x).withExtractRedstoneControl(RedstoneControl.ALWAYS_ACTIVE)); }
    }
    static void md(GameTestHelper t, BlockPos p, Direction from, Block b) {
        t.setBlock(p, b); var pipe = t.getBlockEntity(p, PipeBlockEntity.class); var a = MdItems.EXTRACTOR.get();
        for (var host : pipe.getHosts()) if (host.acceptsAttachment(a, a.getDefaultInstance())) { host.setAttachment(from, a); t.getLevel().updateNeighborsAt(pipe.getBlockPos(), pipe.getBlockState().getBlock()); pipe.refreshHosts(); pipe.scheduleHostUpdates(); pipe.setChanged(); pipe.sync(); return; }
        t.fail("no attachment");
    }
}
