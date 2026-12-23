package com.captaincody.easytoolsexpanded.registry;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.tool.ArmorPiece;
import com.captaincody.easytoolsexpanded.tool.ArmorStats;
import com.captaincody.easytoolsexpanded.tool.EteMaterial;
import com.captaincody.easytoolsexpanded.tool.PartType;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;
import com.captaincody.easytoolsexpanded.tool.ToolType;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, EasyToolsExpanded.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.easytoolsexpanded"))
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> ModItems.WORKBENCH.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(ModItems.WORKBENCH.get());
                output.accept(ModItems.GUIDE_BOOK.get());
                output.accept(ModItems.STEEL_INGOT.get());
                output.accept(ModItems.STEEL_BLOCK.get());
                output.accept(ModItems.MITHRIL_ORE.get());
                output.accept(ModItems.RAW_MITHRIL.get());
                output.accept(ModItems.MITHRIL_INGOT.get());
                output.accept(ModItems.MITHRIL_BLOCK.get());
                output.accept(ModItems.ADAMANT_ORE.get());
                output.accept(ModItems.RAW_ADAMANT.get());
                output.accept(ModItems.ADAMANT_INGOT.get());
                output.accept(ModItems.ADAMANT_BLOCK.get());
                output.accept(ModItems.DRAGONSTEEL_ORE.get());
                output.accept(ModItems.RAW_DRAGONSTEEL.get());
                output.accept(ModItems.DRAGONSTEEL_INGOT.get());
                output.accept(ModItems.DRAGONSTEEL_BLOCK.get());
                ModItems.gems().forEach(output::accept);
                // Every part in every material, then every tool with a matching rod.
                for (EteMaterial material : EteMaterial.all()) {
                    for (PartType part : PartType.values()) {
                        output.accept(ToolBuilder.buildPart(part, material, 1));
                    }
                }
                for (EteMaterial material : EteMaterial.all()) {
                    for (ToolType tool : ToolType.values()) {
                        output.accept(ToolBuilder.buildTool(tool, material, material, parameters.holders()));
                    }
                }
                for (EteMaterial material : EteMaterial.all()) {
                    if (ArmorStats.hasArmor(material)) {
                        for (ArmorPiece piece : ArmorPiece.values()) {
                            output.accept(ToolBuilder.buildArmor(piece, material, parameters.holders()));
                        }
                    }
                }
            })
            .build());

    private ModCreativeTabs() {}
}
