package com.captaincody.easytoolsexpanded.client;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.registry.ModMenus;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Client-only setup. This class never loads on a dedicated server. */
@Mod(value = EasyToolsExpanded.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = EasyToolsExpanded.MODID, value = Dist.CLIENT)
public class EasyToolsExpandedClient {
    public EasyToolsExpandedClient() {}

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.WORKBENCH.get(), WorkbenchScreen::new);
    }
}
