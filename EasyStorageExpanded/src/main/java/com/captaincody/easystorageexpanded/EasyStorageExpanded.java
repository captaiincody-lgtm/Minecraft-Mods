package com.captaincody.easystorageexpanded;

import org.slf4j.Logger;

import com.captaincody.easystorageexpanded.block.TerminalBlock;
import com.captaincody.easystorageexpanded.block.TerminalBlockEntity;
import com.captaincody.easystorageexpanded.net.ModNetwork;
import com.captaincody.easystorageexpanded.registry.ModBlocks;
import com.captaincody.easystorageexpanded.registry.ModDataComponents;
import com.captaincody.easystorageexpanded.registry.ModItems;
import com.captaincody.easystorageexpanded.registry.ModMenus;
import com.captaincody.easystorageexpanded.storage.GasSupport;
import com.captaincody.easystorageexpanded.test.StorageGameTests;
import com.mojang.logging.LogUtils;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Easy Storage Expanded: one terminal, one crystal, all of your storage in one place. */
@Mod(EasyStorageExpanded.MODID)
public class EasyStorageExpanded {
    public static final String MODID = "easystorageexpanded";
    public static final Logger LOGGER = LogUtils.getLogger();

    public EasyStorageExpanded(IEventBus modBus) {
        ModBlocks.BLOCKS.register(modBus);
        ModBlocks.BLOCK_ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        ModDataComponents.COMPONENTS.register(modBus);
        ModMenus.MENUS.register(modBus);
        modBus.addListener(ModNetwork::register);
        modBus.addListener(EasyStorageExpanded::registerCapabilities);
        StorageGameTests.register(modBus);
    }

    /** Pipes, conduits and hoppers can use either half of the terminal, from any side. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.Item.BLOCK, (level, pos, state, be, side) -> {
            TerminalBlockEntity terminal = TerminalBlock.find(level, pos, state);
            return terminal == null ? null : terminal.items();
        }, ModBlocks.TERMINAL.get());
        event.registerBlock(Capabilities.Fluid.BLOCK, (level, pos, state, be, side) -> {
            TerminalBlockEntity terminal = TerminalBlock.find(level, pos, state);
            return terminal == null ? null : terminal.fluids();
        }, ModBlocks.TERMINAL.get());
        if (GasSupport.isLoaded()) {
            event.registerBlock(GasSupport.BLOCK, (level, pos, state, be, side) -> {
                TerminalBlockEntity terminal = TerminalBlock.find(level, pos, state);
                return terminal == null ? null : terminal.gases();
            }, ModBlocks.TERMINAL.get());
        }
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
