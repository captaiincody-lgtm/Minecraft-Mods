package com.captaincody.easystorageexpanded.client;

import java.util.ArrayList;
import java.util.List;

import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.captaincody.easystorageexpanded.block.ExtenderBlockEntity;
import com.captaincody.easystorageexpanded.registry.ModBlocks;
import com.captaincody.easystorageexpanded.registry.ModMenus;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Client-only setup. This class never loads on a dedicated server. */
@Mod(value = EasyStorageExpanded.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = EasyStorageExpanded.MODID, value = Dist.CLIENT)
public final class EasyStorageExpandedClient {
    public EasyStorageExpandedClient(ModContainer mod) {
        mod.registerConfig(ModConfig.Type.CLIENT, StorageList.CONFIG);
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.TERMINAL.get(), TerminalScreen::new);
        event.register(ModMenus.EXTENDER.get(), ExtenderScreen::new);
    }

    /** The crystals in an extender all share one grey model, so each socket is tinted by its crystal's tier. */
    @SubscribeEvent
    static void registerColours(RegisterColorHandlersEvent.BlockTintSources event) {
        List<BlockTintSource> sockets = new ArrayList<>();
        for (int i = 0; i < ExtenderBlockEntity.CRYSTALS; i++) {
            int socket = i;
            sockets.add(new BlockTintSource() {
                @Override
                public int color(BlockState state) {
                    return StoreType.colour(1);
                }

                @Override
                public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                    return StoreType.colour(level.getBlockEntity(pos) instanceof ExtenderBlockEntity extender ? extender.tier(socket) : 1);
                }
            });
        }
        event.register(sockets, ModBlocks.EXTENDER.get());
    }
}
