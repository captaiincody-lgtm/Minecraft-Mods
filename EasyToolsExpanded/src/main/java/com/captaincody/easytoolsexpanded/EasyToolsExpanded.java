package com.captaincody.easytoolsexpanded;

import org.slf4j.Logger;

import com.captaincody.easytoolsexpanded.registry.ModAttachments;
import com.captaincody.easytoolsexpanded.registry.ModBlockEntities;
import com.captaincody.easytoolsexpanded.registry.ModBlocks;
import com.captaincody.easytoolsexpanded.registry.ModCreativeTabs;
import com.captaincody.easytoolsexpanded.registry.ModDataComponents;
import com.captaincody.easytoolsexpanded.registry.ModEntities;
import com.captaincody.easytoolsexpanded.registry.ModItems;
import com.captaincody.easytoolsexpanded.registry.ModMenus;
import com.mojang.logging.LogUtils;

import com.captaincody.easytoolsexpanded.tool.EteMaterial;
import com.captaincody.easytoolsexpanded.tool.MaterialData;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

/**
 * Easy Tools Expanded — main mod entry point.
 * Everything is registered through the classes in the {@code registry} package.
 */
@Mod(EasyToolsExpanded.MODID)
public class EasyToolsExpanded {
    public static final String MODID = "easytoolsexpanded";
    public static final Logger LOGGER = LogUtils.getLogger();

    public EasyToolsExpanded(IEventBus modEventBus, ModContainer modContainer) {
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModDataComponents.COMPONENTS.register(modEventBus);
        ModAttachments.ATTACHMENTS.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);

        // Materials are data: data/<namespace>/easytoolsexpanded/material/<name>.json, synced to players.
        modEventBus.addListener((DataPackRegistryEvent.NewRegistry event) ->
                event.dataPackRegistry(EteMaterial.REGISTRY_KEY, MaterialData.CODEC, MaterialData.CODEC));
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) ->
                EteMaterial.load(event.getServer().registryAccess()));
    }

    /** Shorthand for an identifier in this mod's namespace, e.g. {@code id("workbench")}. */
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
