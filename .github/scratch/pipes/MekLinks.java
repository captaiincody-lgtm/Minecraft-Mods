package com.captaincody.easystorageexpanded.test;
import java.util.*;
import mekanism.common.lib.transmitter.ConnectionType;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.transmitter.TileEntityTransmitter;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
public final class MekLinks {
    public static final Map<String, PipeTests.Link> LINKS = new LinkedHashMap<>();
    static {
        LINKS.put("mekanism_item", (t, p, f) -> mek(t, p, f, MekanismBlocks.BASIC_LOGISTICAL_TRANSPORTER.get()));
        LINKS.put("mekanism_fluid", (t, p, f) -> mek(t, p, f, MekanismBlocks.BASIC_MECHANICAL_PIPE.get()));
        LINKS.put("mekanism_gas", (t, p, f) -> mek(t, p, f, MekanismBlocks.BASIC_PRESSURIZED_TUBE.get()));
    }
    static void mek(GameTestHelper t, BlockPos p, Direction from, Block b) {
        t.setBlock(p, b); var tile = (TileEntityTransmitter) t.getLevel().getBlockEntity(t.absolutePos(p));
        t.runAfterDelay(5, () -> { var x = tile.getTransmitter(); x.setConnectionTypeRaw(from, ConnectionType.PULL); x.onModeChange(from); x.refreshConnections(); x.notifyTileChange(); });
    }
}
