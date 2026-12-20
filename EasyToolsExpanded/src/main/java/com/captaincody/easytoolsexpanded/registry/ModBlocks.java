package com.captaincody.easytoolsexpanded.registry;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.block.WorkbenchBlock;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EasyToolsExpanded.MODID);

    /** The 2-block-wide Workbench: crafting (parts + assembly) and repairs in one block. */
    public static final DeferredBlock<WorkbenchBlock> WORKBENCH = BLOCKS.registerBlock("workbench", WorkbenchBlock::new,
            p -> p.mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD).noOcclusion());

    // Ores for the top tiers. Each needs the previous tier's tool (see the needs_*_tool block tags).
    public static final DeferredBlock<net.minecraft.world.level.block.Block> MITHRIL_ORE = BLOCKS.registerSimpleBlock("mithril_ore",
            p -> p.mapColor(MapColor.DEEPSLATE).strength(6.0F, 9.0F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE));
    public static final DeferredBlock<net.minecraft.world.level.block.Block> ADAMANT_ORE = BLOCKS.registerSimpleBlock("adamant_ore",
            p -> p.mapColor(MapColor.NETHER).strength(7.0F, 1200.0F).requiresCorrectToolForDrops().sound(SoundType.NETHER_ORE));
    public static final DeferredBlock<net.minecraft.world.level.block.Block> DRAGONSTEEL_ORE = BLOCKS.registerSimpleBlock("dragonsteel_ore",
            p -> p.mapColor(MapColor.SAND).strength(8.0F, 1200.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));

    private ModBlocks() {}
}
