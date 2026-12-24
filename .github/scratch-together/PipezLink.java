package com.captaincody.easyenergyexpanded.test;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
final class PipezLink {
    static void pull(GameTestHelper t, BlockPos at, Direction from) { var b = de.maxhenkel.pipez.blocks.ModBlocks.ENERGY_PIPE.get(); t.assertTrue(b.isConnected(t.getLevel(), at, from), "pipe connects " + from); b.setExtracting(t.getLevel(), at, from, true); }
}
