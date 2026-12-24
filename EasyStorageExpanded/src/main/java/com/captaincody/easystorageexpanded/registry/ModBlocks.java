package com.captaincody.easystorageexpanded.registry;

import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.captaincody.easystorageexpanded.block.TerminalBlock;
import com.captaincody.easystorageexpanded.block.TerminalBlockEntity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EasyStorageExpanded.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EasyStorageExpanded.MODID);

    /** The 2-block-wide terminal: a see-through screen, with the crystal holder at its side. It glows while a crystal is in. */
    public static final DeferredBlock<TerminalBlock> TERMINAL = BLOCKS.registerBlock("storage_terminal", TerminalBlock::new,
            p -> p.mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion()
                    .lightLevel(state -> state.getValue(TerminalBlock.CRYSTAL) > 0 ? 7 : 0));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TerminalBlockEntity>> TERMINAL_ENTITY =
            BLOCK_ENTITIES.register("storage_terminal", () -> new BlockEntityType<>(TerminalBlockEntity::new, TERMINAL.get()));

    private ModBlocks() {}
}
