package com.captaincody.easytoolsexpanded.registry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.item.EteArmorItem;
import com.captaincody.easytoolsexpanded.item.EteAxeItem;
import com.captaincody.easytoolsexpanded.item.EteBowItem;
import com.captaincody.easytoolsexpanded.item.EteCombiItem;
import com.captaincody.easytoolsexpanded.item.EteDrillItem;
import com.captaincody.easytoolsexpanded.item.EteHoeItem;
import com.captaincody.easytoolsexpanded.item.EteMeleeItem;
import com.captaincody.easytoolsexpanded.item.EteShovelItem;
import com.captaincody.easytoolsexpanded.item.EteSlingshotItem;
import com.captaincody.easytoolsexpanded.item.EteToolItem;
import com.captaincody.easytoolsexpanded.item.GemItem;
import com.captaincody.easytoolsexpanded.item.GuideBookItem;
import com.captaincody.easytoolsexpanded.tool.Gem;
import com.captaincody.easytoolsexpanded.tool.GemType;

import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EasyToolsExpanded.MODID);

    public static final DeferredItem<BlockItem> WORKBENCH = ITEMS.registerSimpleBlockItem("workbench", ModBlocks.WORKBENCH);
    public static final DeferredItem<GuideBookItem> GUIDE_BOOK = ITEMS.registerItem("guide_book", p -> new GuideBookItem(p.stacksTo(1)));

    // Parts. Their material is stored on the stack (see ModDataComponents.MATERIAL).
    public static final DeferredItem<Item> PICKAXE_HEAD = ITEMS.registerItem("pickaxe_head", Item::new);
    public static final DeferredItem<Item> AXE_HEAD = ITEMS.registerItem("axe_head", Item::new);
    public static final DeferredItem<Item> SHOVEL_HEAD = ITEMS.registerItem("shovel_head", Item::new);
    public static final DeferredItem<Item> SWORD_BLADE = ITEMS.registerItem("sword_blade", Item::new);
    public static final DeferredItem<Item> HOE_HEAD = ITEMS.registerItem("hoe_head", Item::new);
    public static final DeferredItem<Item> DRILL_HEAD = ITEMS.registerItem("drill_head", Item::new);
    public static final DeferredItem<Item> COMBI_HEAD = ITEMS.registerItem("combi_head", Item::new);
    public static final DeferredItem<Item> LONGSWORD_BLADE = ITEMS.registerItem("longsword_blade", Item::new);
    public static final DeferredItem<Item> RAPIER_BLADE = ITEMS.registerItem("rapier_blade", Item::new);
    public static final DeferredItem<Item> DAGGER_BLADE = ITEMS.registerItem("dagger_blade", Item::new);
    public static final DeferredItem<Item> CLAYMORE_BLADE = ITEMS.registerItem("claymore_blade", Item::new);
    public static final DeferredItem<Item> POLEARM_HEAD = ITEMS.registerItem("polearm_head", Item::new);
    public static final DeferredItem<Item> BOW_HANDLE = ITEMS.registerItem("bow_handle", Item::new);
    public static final DeferredItem<Item> SLINGSHOT_FRAME = ITEMS.registerItem("slingshot_frame", Item::new);
    public static final DeferredItem<Item> ROD = ITEMS.registerItem("rod", Item::new);
    public static final DeferredItem<Item> PLATE = ITEMS.registerItem("plate", Item::new);

    // Ammo. Its material is stored on the stack too.
    public static final DeferredItem<Item> PEBBLE = ITEMS.registerItem("pebble", Item::new);
    public static final DeferredItem<ArrowItem> ARROW = ITEMS.registerItem("arrow", ArrowItem::new);

    // Tools: one item per type. The wood values here are only defaults; the Workbench writes the
    // real stats onto each assembled stack. Axe and shovel keep their vanilla classes for stripping logs
    // and making paths.
    public static final DeferredItem<EteToolItem> PICKAXE = ITEMS.registerItem("pickaxe",
            p -> new EteToolItem(p.pickaxe(ToolMaterial.WOOD, 1.0F, -2.8F)));
    public static final DeferredItem<EteAxeItem> AXE = ITEMS.registerItem("axe",
            p -> new EteAxeItem(ToolMaterial.WOOD, 6.0F, -3.2F, p));
    public static final DeferredItem<EteShovelItem> SHOVEL = ITEMS.registerItem("shovel",
            p -> new EteShovelItem(ToolMaterial.WOOD, 1.5F, -3.0F, p));
    public static final DeferredItem<EteToolItem> SWORD = ITEMS.registerItem("sword",
            p -> new EteToolItem(p.sword(ToolMaterial.WOOD, 3.0F, -2.4F)));
    public static final DeferredItem<EteHoeItem> HOE = ITEMS.registerItem("hoe",
            p -> new EteHoeItem(ToolMaterial.WOOD, 0.0F, -3.0F, p));
    public static final DeferredItem<EteDrillItem> DRILL = ITEMS.registerItem("drill",
            p -> new EteDrillItem(p.pickaxe(ToolMaterial.WOOD, 2.0F, -3.1F)));
    public static final DeferredItem<EteCombiItem> COMBI = ITEMS.registerItem("combi",
            p -> new EteCombiItem(p.pickaxe(ToolMaterial.WOOD, 3.0F, -2.8F)));

    // Weapons. The last number is how many ticks the swing is drawn for.
    public static final DeferredItem<EteToolItem> LONGSWORD = ITEMS.registerItem("longsword",
            p -> new EteMeleeItem(p.sword(ToolMaterial.WOOD, 2.7F, -2.9F), SwingAnimationType.WHACK, 6));
    public static final DeferredItem<EteToolItem> RAPIER = ITEMS.registerItem("rapier",
            p -> new EteMeleeItem(p.sword(ToolMaterial.WOOD, 2.0F, -2.1F), SwingAnimationType.STAB, 6));
    public static final DeferredItem<EteToolItem> DAGGER = ITEMS.registerItem("dagger",
            p -> new EteMeleeItem(p.sword(ToolMaterial.WOOD, 0.8F, -0.8F), SwingAnimationType.STAB, 4));
    public static final DeferredItem<EteToolItem> CLAYMORE = ITEMS.registerItem("claymore",
            p -> new EteMeleeItem(EteMeleeItem.blocking(p.sword(ToolMaterial.WOOD, 6.5F, -3.1F)), SwingAnimationType.WHACK, 12));
    public static final DeferredItem<EteToolItem> POLEARM = ITEMS.registerItem("polearm",
            p -> new EteMeleeItem(p.sword(ToolMaterial.WOOD, 4.0F, -2.9F), SwingAnimationType.STAB, 9));
    public static final DeferredItem<EteBowItem> BOW = ITEMS.registerItem("bow",
            p -> new EteBowItem(p.durability(384).enchantable(1)));
    public static final DeferredItem<EteSlingshotItem> SLINGSHOT = ITEMS.registerItem("slingshot",
            p -> new EteSlingshotItem(p.durability(384).enchantable(1)));

    // Gems, tiers I to III or V of each kind: speed_gem_1, speed_gem_2, ...
    private static final Map<Gem, DeferredItem<GemItem>> GEMS = registerGems();

    // Armor: one item per slot; material, stats and look are written onto each stack when crafted.
    public static final DeferredItem<EteArmorItem> HELMET = ITEMS.registerItem("helmet",
            p -> new EteArmorItem(p.humanoidArmor(ArmorMaterials.IRON, ArmorType.HELMET)));
    public static final DeferredItem<EteArmorItem> CHESTPLATE = ITEMS.registerItem("chestplate",
            p -> new EteArmorItem(p.humanoidArmor(ArmorMaterials.IRON, ArmorType.CHESTPLATE)));
    public static final DeferredItem<EteArmorItem> LEGGINGS = ITEMS.registerItem("leggings",
            p -> new EteArmorItem(p.humanoidArmor(ArmorMaterials.IRON, ArmorType.LEGGINGS)));
    public static final DeferredItem<EteArmorItem> BOOTS = ITEMS.registerItem("boots",
            p -> new EteArmorItem(p.humanoidArmor(ArmorMaterials.IRON, ArmorType.BOOTS)));

    // Materials. Steel comes from a blast furnace (iron ingot -> steel ingot); any mod's c:ingots/steel also works.
    public static final DeferredItem<Item> STEEL_INGOT = ITEMS.registerItem("steel_ingot", Item::new);
    public static final DeferredItem<Item> RAW_MITHRIL = ITEMS.registerItem("raw_mithril", Item::new);
    public static final DeferredItem<Item> MITHRIL_INGOT = ITEMS.registerItem("mithril_ingot", Item::new);
    public static final DeferredItem<Item> RAW_ADAMANT = ITEMS.registerItem("raw_adamant", p -> new Item(p.fireResistant()));
    public static final DeferredItem<Item> ADAMANT_INGOT = ITEMS.registerItem("adamant_ingot", p -> new Item(p.fireResistant()));
    public static final DeferredItem<Item> RAW_DRAGONSTEEL = ITEMS.registerItem("raw_dragonsteel", p -> new Item(p.fireResistant()));
    public static final DeferredItem<Item> DRAGONSTEEL_INGOT = ITEMS.registerItem("dragonsteel_ingot", p -> new Item(p.fireResistant()));

    public static final DeferredItem<BlockItem> MITHRIL_ORE = ITEMS.registerSimpleBlockItem("mithril_ore", ModBlocks.MITHRIL_ORE);
    public static final DeferredItem<BlockItem> ADAMANT_ORE = ITEMS.registerSimpleBlockItem("adamant_ore", ModBlocks.ADAMANT_ORE);
    public static final DeferredItem<BlockItem> DRAGONSTEEL_ORE = ITEMS.registerSimpleBlockItem("dragonsteel_ore", ModBlocks.DRAGONSTEEL_ORE);

    public static final DeferredItem<BlockItem> STEEL_BLOCK = ITEMS.registerSimpleBlockItem("steel_block", ModBlocks.STEEL_BLOCK);
    public static final DeferredItem<BlockItem> MITHRIL_BLOCK = ITEMS.registerSimpleBlockItem("mithril_block", ModBlocks.MITHRIL_BLOCK);
    public static final DeferredItem<BlockItem> ADAMANT_BLOCK = ITEMS.registerSimpleBlockItem("adamant_block", ModBlocks.ADAMANT_BLOCK);
    public static final DeferredItem<BlockItem> DRAGONSTEEL_BLOCK = ITEMS.registerSimpleBlockItem("dragonsteel_block", ModBlocks.DRAGONSTEEL_BLOCK);

    private static Map<Gem, DeferredItem<GemItem>> registerGems() {
        Map<Gem, DeferredItem<GemItem>> gems = new LinkedHashMap<>();
        for (GemType type : GemType.values()) {
            for (int tier = 1; tier <= type.maxTier(); tier++) {
                Gem gem = new Gem(type, tier);
                gems.put(gem, ITEMS.registerItem(type.id() + "_gem_" + tier, p -> new GemItem(gem, p)));
            }
        }
        return gems;
    }

    public static GemItem gem(Gem gem) {
        return GEMS.get(gem).get();
    }

    /** Every gem item, by kind and then tier. */
    public static List<GemItem> gems() {
        return GEMS.values().stream().map(DeferredItem::get).toList();
    }

    private ModItems() {}
}
