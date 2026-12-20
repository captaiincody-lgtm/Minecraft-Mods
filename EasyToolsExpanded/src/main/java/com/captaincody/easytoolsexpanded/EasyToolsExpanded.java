package com.captaincody.easytoolsexpanded;

import org.slf4j.Logger;

import com.captaincody.easytoolsexpanded.registry.ModBlockEntities;
import com.captaincody.easytoolsexpanded.registry.ModBlocks;
import com.captaincody.easytoolsexpanded.registry.ModCreativeTabs;
import com.captaincody.easytoolsexpanded.registry.ModDataComponents;
import com.captaincody.easytoolsexpanded.registry.ModItems;
import com.captaincody.easytoolsexpanded.registry.ModMenus;
import com.mojang.logging.LogUtils;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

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
        ModDataComponents.COMPONENTS.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);
    }

    /** Shorthand for an identifier in this mod's namespace, e.g. {@code id("workbench")}. */
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
