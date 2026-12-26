package com.captaincody.easyenergyexpanded.registry;

import com.captaincody.easyenergyexpanded.EasyEnergyExpanded;
import com.captaincody.easyenergyexpanded.crystal.CrystalHolderBlock;
import com.captaincody.easyenergyexpanded.crystal.CrystalHolderBlockEntity;
import com.captaincody.easyenergyexpanded.reactor.CasingBlock;
import com.captaincody.easyenergyexpanded.reactor.StarReactorBlock;
import com.captaincody.easyenergyexpanded.reactor.StarReactorBlockEntity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EasyEnergyExpanded.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EasyEnergyExpanded.MODID);

    /** The generator. It works on its own, and is the base that every casing rises from. */
    public static final DeferredBlock<StarReactorBlock> STAR_REACTOR = BLOCKS.registerBlock("star_reactor", StarReactorBlock::new,
            p -> p.mapColor(MapColor.METAL).strength(3.0F, 12.0F).sound(SoundType.METAL).noOcclusion()
                    .lightLevel(state -> state.getValue(StarReactorBlock.LIT) ? 14 : 3));

    public static final DeferredBlock<CasingBlock> STAR_CASING = BLOCKS.registerBlock("star_casing", CasingBlock::new,
            p -> p.mapColor(MapColor.METAL).strength(3.0F, 12.0F).sound(SoundType.METAL));

    public static final DeferredBlock<CasingBlock> STAR_PORT = BLOCKS.registerBlock("star_port", CasingBlock::new,
            p -> p.mapColor(MapColor.METAL).strength(3.0F, 12.0F).sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(CasingBlock.FORMED) ? 7 : 0));

    /** Clear glass that lights up the area once the casing is finished. */
    public static final DeferredBlock<CasingBlock.Glass> STAR_GLASS = BLOCKS.registerBlock("star_glass", CasingBlock.Glass::new,
            p -> p.strength(1.0F, 12.0F).sound(SoundType.GLASS).noOcclusion()
                    .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false)
                    .lightLevel(state -> state.getValue(CasingBlock.FORMED) ? 12 : 0));

    /** A half block with a socket for an energy crystal. */
    public static final DeferredBlock<CrystalHolderBlock> CRYSTAL_HOLDER = BLOCKS.registerBlock("crystal_holder", CrystalHolderBlock::new,
            p -> p.mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion()
                    .lightLevel(state -> state.getValue(CrystalHolderBlock.FILLED) ? 9 : 0));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StarReactorBlockEntity>> STAR_REACTOR_ENTITY =
            BLOCK_ENTITIES.register("star_reactor", () -> new BlockEntityType<>(StarReactorBlockEntity::new, STAR_REACTOR.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrystalHolderBlockEntity>> CRYSTAL_HOLDER_ENTITY =
            BLOCK_ENTITIES.register("crystal_holder", () -> new BlockEntityType<>(CrystalHolderBlockEntity::new, CRYSTAL_HOLDER.get()));

    private ModBlocks() {}
}
