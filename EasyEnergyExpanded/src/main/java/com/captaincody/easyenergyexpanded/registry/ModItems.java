package com.captaincody.easyenergyexpanded.registry;

import java.util.ArrayList;
import java.util.List;

import com.captaincody.easyenergyexpanded.EasyEnergyExpanded;
import com.captaincody.easyenergyexpanded.crystal.EnergyCrystalItem;
import com.captaincody.easyenergyexpanded.item.GuideBookItem;
import com.captaincody.easyenergyexpanded.reactor.StarReactorItem;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EasyEnergyExpanded.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, EasyEnergyExpanded.MODID);

    public static final DeferredItem<StarReactorItem> STAR_REACTOR = ITEMS.registerItem("star_reactor",
            p -> new StarReactorItem(ModBlocks.STAR_REACTOR.get(), p.useBlockDescriptionPrefix().fireResistant()));
    public static final DeferredItem<BlockItem> STAR_CASING = ITEMS.registerSimpleBlockItem("star_casing", ModBlocks.STAR_CASING);
    public static final DeferredItem<BlockItem> STAR_GLASS = ITEMS.registerSimpleBlockItem("star_glass", ModBlocks.STAR_GLASS);
    public static final DeferredItem<BlockItem> STAR_PORT = ITEMS.registerSimpleBlockItem("star_port", ModBlocks.STAR_PORT);
    public static final DeferredItem<BlockItem> CRYSTAL_HOLDER = ITEMS.registerSimpleBlockItem("crystal_holder", ModBlocks.CRYSTAL_HOLDER);

    /** Explains the whole mod. The first Star Reactor gives one for free. */
    public static final DeferredItem<GuideBookItem> GUIDE_BOOK = ITEMS.registerItem("guide_book", p -> new GuideBookItem(p.stacksTo(1)));

    /** Every tier of energy crystal, in order. */
    public static final List<DeferredItem<EnergyCrystalItem>> CRYSTALS = crystals();

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.easyenergyexpanded"))
            .withTabsBefore(CreativeModeTabs.FUNCTIONAL_BLOCKS)
            .icon(() -> STAR_REACTOR.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(GUIDE_BOOK.get());
                output.accept(STAR_REACTOR.get());
                output.accept(STAR_CASING.get());
                output.accept(STAR_GLASS.get());
                output.accept(STAR_PORT.get());
                output.accept(CRYSTAL_HOLDER.get());
                CRYSTALS.forEach(item -> output.accept(item.get()));
                CRYSTALS.forEach(item -> output.accept(EnergyCrystalItem.charged(new ItemStack(item.get()))));
            })
            .build());

    private static List<DeferredItem<EnergyCrystalItem>> crystals() {
        List<DeferredItem<EnergyCrystalItem>> items = new ArrayList<>();
        for (int tier = 1; tier <= EnergyCrystalItem.MAX_TIER; tier++) {
            int t = tier;
            items.add(ITEMS.registerItem("energy_crystal_" + tier, p -> new EnergyCrystalItem(p.stacksTo(1).fireResistant(), t)));
        }
        return List.copyOf(items);
    }

    private ModItems() {}
}
