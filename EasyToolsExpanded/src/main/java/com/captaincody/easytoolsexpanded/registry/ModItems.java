package com.captaincody.easytoolsexpanded.registry;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;

import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.ToolMaterial;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EasyToolsExpanded.MODID);

    public static final DeferredItem<BlockItem> WORKBENCH = ITEMS.registerSimpleBlockItem("workbench", ModBlocks.WORKBENCH);

    // Parts. Their material is stored on the stack (see ModDataComponents.MATERIAL).
    public static final DeferredItem<Item> PICKAXE_HEAD = ITEMS.registerItem("pickaxe_head", Item::new);
    public static final DeferredItem<Item> AXE_HEAD = ITEMS.registerItem("axe_head", Item::new);
    public static final DeferredItem<Item> SHOVEL_HEAD = ITEMS.registerItem("shovel_head", Item::new);
    public static final DeferredItem<Item> SWORD_BLADE = ITEMS.registerItem("sword_blade", Item::new);
    public static final DeferredItem<Item> ROD = ITEMS.registerItem("rod", Item::new);

    // Tools: one item per type. The wood values here are only defaults; the Workbench writes the
    // real stats onto each assembled stack. Axe and shovel keep their vanilla classes for stripping logs
    // and making paths.
    public static final DeferredItem<Item> PICKAXE = ITEMS.registerItem("pickaxe",
            p -> new Item(p.pickaxe(ToolMaterial.WOOD, 1.0F, -2.8F)));
    public static final DeferredItem<AxeItem> AXE = ITEMS.registerItem("axe",
            p -> new AxeItem(ToolMaterial.WOOD, 6.0F, -3.2F, p));
    public static final DeferredItem<ShovelItem> SHOVEL = ITEMS.registerItem("shovel",
            p -> new ShovelItem(ToolMaterial.WOOD, 1.5F, -3.0F, p));
    public static final DeferredItem<Item> SWORD = ITEMS.registerItem("sword",
            p -> new Item(p.sword(ToolMaterial.WOOD, 3.0F, -2.4F)));

    private ModItems() {}
}
