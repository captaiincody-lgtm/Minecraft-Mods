package com.captaincody.easytoolsexpanded.registry;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;

import net.minecraft.world.item.BlockItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EasyToolsExpanded.MODID);

    public static final DeferredItem<BlockItem> WORKBENCH = ITEMS.registerSimpleBlockItem("workbench", ModBlocks.WORKBENCH);

    private ModItems() {}
}
