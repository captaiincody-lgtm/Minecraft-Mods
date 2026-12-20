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
            p -> p.mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD));

    private ModBlocks() {}
}
