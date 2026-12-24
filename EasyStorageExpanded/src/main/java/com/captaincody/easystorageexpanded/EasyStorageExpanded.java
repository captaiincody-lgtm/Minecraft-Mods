package com.captaincody.easystorageexpanded;

import org.slf4j.Logger;

import com.captaincody.easystorageexpanded.block.ExtenderBlock;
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

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Easy Storage Expanded: one terminal, all of your storage in one place. */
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

    /** Pipes, conduits and hoppers can use either half of the terminal and any extender touching it, from any side. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        Block[] blocks = {ModBlocks.TERMINAL.get(), ModBlocks.EXTENDER.get()};
        event.registerBlock(Capabilities.Item.BLOCK, (level, pos, state, be, side) -> {
            TerminalBlockEntity terminal = terminal(level, pos, state);
            return terminal == null ? null : terminal.items();
        }, blocks);
        event.registerBlock(Capabilities.Fluid.BLOCK, (level, pos, state, be, side) -> {
            TerminalBlockEntity terminal = terminal(level, pos, state);
            return terminal == null ? null : terminal.fluids();
        }, blocks);
        if (GasSupport.isLoaded()) {
            event.registerBlock(GasSupport.BLOCK, (level, pos, state, be, side) -> {
                TerminalBlockEntity terminal = terminal(level, pos, state);
                return terminal == null ? null : terminal.gases();
            }, blocks);
        }
    }

    private static TerminalBlockEntity terminal(Level level, BlockPos pos, BlockState state) {
        return state.is(ModBlocks.EXTENDER.get()) ? ExtenderBlock.terminal(level, pos) : TerminalBlock.find(level, pos, state);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
