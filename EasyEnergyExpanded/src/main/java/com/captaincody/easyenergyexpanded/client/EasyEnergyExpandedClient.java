package com.captaincody.easyenergyexpanded.client;

import com.captaincody.easyenergyexpanded.EasyEnergyExpanded;
import com.captaincody.easyenergyexpanded.registry.ModBlocks;
import com.captaincody.easyenergyexpanded.registry.ModMenus;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Client-only setup. This class never loads on a dedicated server. */
@EventBusSubscriber(modid = EasyEnergyExpanded.MODID, value = Dist.CLIENT)
public final class EasyEnergyExpandedClient {
    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.REACTOR.get(), ReactorScreen::new);
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlocks.STAR_REACTOR_ENTITY.get(), context -> new StarRenderer());
        event.registerBlockEntityRenderer(ModBlocks.CRYSTAL_HOLDER_ENTITY.get(), context -> new CrystalRenderer());
    }

    private EasyEnergyExpandedClient() {}
}
