package com.captaincody.easytoolsexpanded.registry;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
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
                // Every part in every material, then every tool with a matching rod.
                for (EteMaterial material : EteMaterial.ALL) {
                    for (PartType part : PartType.values()) {
                        output.accept(ToolBuilder.buildPart(part, material, 1));
                    }
                }
                for (EteMaterial material : EteMaterial.ALL) {
                    for (ToolType tool : ToolType.values()) {
                        output.accept(ToolBuilder.buildTool(tool, material, material, parameters.holders()));
                    }
                }
            })
            .build());

    private ModCreativeTabs() {}
}
