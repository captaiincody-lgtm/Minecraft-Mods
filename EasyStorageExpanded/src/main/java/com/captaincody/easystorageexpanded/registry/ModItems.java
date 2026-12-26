package com.captaincody.easystorageexpanded.registry;

import java.util.ArrayList;
import java.util.List;

import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.captaincody.easystorageexpanded.item.GuideBookItem;
import com.captaincody.easystorageexpanded.storage.GasSupport;
import com.captaincody.easystorageexpanded.storage.StoreItem;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EasyStorageExpanded.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, EasyStorageExpanded.MODID);

    public static final DeferredItem<BlockItem> TERMINAL = ITEMS.registerSimpleBlockItem("storage_terminal", ModBlocks.TERMINAL);
    public static final DeferredItem<BlockItem> EXTENDER = ITEMS.registerSimpleBlockItem("crystal_extender", ModBlocks.EXTENDER);

    /** Explains the whole mod. The first Storage Terminal gives one for free. */
    public static final DeferredItem<GuideBookItem> GUIDE_BOOK = ITEMS.registerItem("guide_book", p -> new GuideBookItem(p.stacksTo(1)));

    /** Every tier of each, in order. */
    public static final List<DeferredItem<StoreItem>> CRYSTALS = tiers("storage_crystal", StoreType.ITEM);
    public static final List<DeferredItem<StoreItem>> FLUID_TANKS = tiers("fluid_tank", StoreType.FLUID);
    public static final List<DeferredItem<StoreItem>> GAS_TANKS = tiers("gas_tank", StoreType.GAS);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.easystorageexpanded"))
            .withTabsBefore(CreativeModeTabs.FUNCTIONAL_BLOCKS)
            .icon(() -> TERMINAL.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(GUIDE_BOOK.get());
                output.accept(TERMINAL.get());
                output.accept(EXTENDER.get());
                CRYSTALS.forEach(item -> output.accept(item.get()));
                FLUID_TANKS.forEach(item -> output.accept(item.get()));
                if (GasSupport.isLoaded()) {
                    GAS_TANKS.forEach(item -> output.accept(item.get()));
                }
            })
            .build());

    private static List<DeferredItem<StoreItem>> tiers(String name, int kind) {
        List<DeferredItem<StoreItem>> items = new ArrayList<>();
        for (int tier = 1; tier <= StoreType.MAX_TIER; tier++) {
            int t = tier;
            items.add(ITEMS.registerItem(name + "_" + tier, p -> new StoreItem(p.stacksTo(1).fireResistant(), kind, t)));
        }
        return List.copyOf(items);
    }

    private ModItems() {}
}
