package com.captaincody.easystorageexpanded.client;

import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.captaincody.easystorageexpanded.registry.ModMenus;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Client-only setup. This class never loads on a dedicated server. */
@EventBusSubscriber(modid = EasyStorageExpanded.MODID, value = Dist.CLIENT)
public final class EasyStorageExpandedClient {
    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.TERMINAL.get(), TerminalScreen::new);
        event.register(ModMenus.EXTENDER.get(), ExtenderScreen::new);
    }

    private EasyStorageExpandedClient() {}
}
