package com.captaincody.easytoolsexpanded.client;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.registry.ModEntities;
import com.captaincody.easytoolsexpanded.registry.ModMenus;
import com.captaincody.easytoolsexpanded.tool.EteMaterial;

import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Client-only setup. This class never loads on a dedicated server. */
@Mod(value = EasyToolsExpanded.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = EasyToolsExpanded.MODID, value = Dist.CLIENT)
public class EasyToolsExpandedClient {
    public EasyToolsExpandedClient() {}

    /** The server sends its materials when you join; refresh the client's list from them. */
    @SubscribeEvent
    static void onJoin(ClientPlayerNetworkEvent.LoggingIn event) {
        EteMaterial.load(event.getPlayer().level().registryAccess());
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.PEBBLE.get(), context -> new ThrownItemRenderer<>(context, 0.6F, false));
    }

    @SubscribeEvent
    static void registerItemProperties(RegisterConditionalItemModelPropertyEvent event) {
        event.register(EasyToolsExpanded.id("has_ammo"), HasAmmo.MAP_CODEC);
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.WORKBENCH.get(), WorkbenchScreen::new);
    }
}
