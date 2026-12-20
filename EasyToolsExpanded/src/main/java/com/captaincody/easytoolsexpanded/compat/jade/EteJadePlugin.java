package com.captaincody.easytoolsexpanded.compat.jade;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.block.WorkbenchBlock;
import com.captaincody.easytoolsexpanded.block.WorkbenchBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * Jade support: looking at a Tool Bench shows its tier and how much each material it can hold.
 * This class is only loaded when Jade is installed.
 */
@WailaPlugin(EasyToolsExpanded.MODID)
public class EteJadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(BenchTierProvider.INSTANCE, WorkbenchBlock.class);
    }

    private enum BenchTierProvider implements IBlockComponentProvider {
        INSTANCE;

        private static final Identifier UID = EasyToolsExpanded.id("bench_tier");

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (!accessor.getBlockState().hasProperty(WorkbenchBlock.TIER)) {
                return;
            }
            int tier = accessor.getBlockState().getValue(WorkbenchBlock.TIER);
            tooltip.add(Component.translatable("jade.easytoolsexpanded.bench_tier", tier,
                    WorkbenchBlockEntity.BASE_CAPACITY << tier).withStyle(ChatFormatting.GRAY));
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }
}
