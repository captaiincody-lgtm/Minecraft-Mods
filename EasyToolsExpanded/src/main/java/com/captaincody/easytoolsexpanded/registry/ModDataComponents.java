package com.captaincody.easytoolsexpanded.registry;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.mojang.serialization.Codec;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Data stored on ETE item stacks. */
public final class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, EasyToolsExpanded.MODID);

    /** Material id of a part, or of a tool's head (e.g. "iron"). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> MATERIAL = COMPONENTS.registerComponentType(
            "material", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** Material id of a tool's rod. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> ROD_MATERIAL = COMPONENTS.registerComponentType(
            "rod_material", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    private ModDataComponents() {}
}
