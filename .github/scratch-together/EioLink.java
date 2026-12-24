package com.captaincody.easyenergyexpanded.test;
import com.enderio.enderio.api.EnderIORegistries;
import com.enderio.enderio.api.conduits.Conduit;
import com.enderio.enderio.api.io.RedstoneControl;
import com.enderio.enderio.content.conduits.bundle.ConduitBundleBlockEntity;
import com.enderio.enderio.content.conduits.type.energy.EnergyConduitConnectionConfig;
import com.enderio.enderio.init.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
final class EioLink {
    static Holder<Conduit<?, ?>> of(GameTestHelper t, String n) { return t.getLevel().registryAccess().lookupOrThrow(EnderIORegistries.Keys.CONDUIT).getOrThrow(n.equals("energy") ? EIOConduits.ENERGY : EIOConduits.VIBRANT_ENERGY); }
    static void place(GameTestHelper t, BlockPos p, String n) { t.setBlock(p, EIOBlocks.CONDUIT_BUNDLE.get()); t.getBlockEntity(p, ConduitBundleBlockEntity.class).addConduit(of(t, n), null, null); }
    static void pull(GameTestHelper t, BlockPos p, String n, Direction from) { var be = t.getBlockEntity(p, ConduitBundleBlockEntity.class); var c = of(t, n); t.assertTrue(be.getConnectionStatus(c, from).isConnected(), "conduit connects " + from);
        be.setConnectionConfig(c, from, EnergyConduitConnectionConfig.DEFAULT.withIsInsert(false).withIsExtract(true).withExtractRedstoneControl(RedstoneControl.ALWAYS_ACTIVE)); }
}
