package com.captaincody.easyenergyexpanded;

import com.captaincody.easyenergyexpanded.crystal.CrystalHolderBlockEntity;
import com.captaincody.easyenergyexpanded.reactor.StarReactorBlockEntity;
import com.captaincody.easyenergyexpanded.registry.ModBlocks;
import com.captaincody.easyenergyexpanded.registry.ModDataComponents;
import com.captaincody.easyenergyexpanded.registry.ModItems;
import com.captaincody.easyenergyexpanded.registry.ModMenus;
import com.captaincody.easyenergyexpanded.test.EnergyGameTests;

import com.mojang.logging.LogUtils;

import org.slf4j.Logger;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Easy Energy Expanded: grow a star for power, and keep that power in giant crystals. */
@Mod(EasyEnergyExpanded.MODID)
public class EasyEnergyExpanded {
    public static final String MODID = "easyenergyexpanded";
    public static final Logger LOGGER = LogUtils.getLogger();

    public EasyEnergyExpanded(IEventBus modBus) {
        ModBlocks.BLOCKS.register(modBus);
        ModBlocks.BLOCK_ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        ModDataComponents.COMPONENTS.register(modBus);
        ModMenus.MENUS.register(modBus);
        modBus.addListener(EasyEnergyExpanded::registerCapabilities);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> StarReactorBlockEntity.forgetAll());
        EnergyGameTests.register(modBus);
    }

    /** Cables and pipes connect to the reactor block and to the ports of a finished casing, and cables to every crystal holder. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        Block[] reactor = {ModBlocks.STAR_REACTOR.get(), ModBlocks.STAR_PORT.get()};
        event.registerBlock(Capabilities.Energy.BLOCK, (level, pos, state, be, side) -> {
            StarReactorBlockEntity found = StarReactorBlockEntity.find(level, pos);
            return found == null ? null : found.energy();
        }, reactor);
        event.registerBlock(Capabilities.Fluid.BLOCK, (level, pos, state, be, side) -> {
            StarReactorBlockEntity found = StarReactorBlockEntity.find(level, pos);
            return found == null ? null : found.water();
        }, reactor);
        event.registerBlock(Capabilities.Item.BLOCK, (level, pos, state, be, side) -> {
            StarReactorBlockEntity found = StarReactorBlockEntity.find(level, pos);
            return found == null ? null : found.boosters();
        }, reactor);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlocks.CRYSTAL_HOLDER_ENTITY.get(), CrystalHolderBlockEntity::energy);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
