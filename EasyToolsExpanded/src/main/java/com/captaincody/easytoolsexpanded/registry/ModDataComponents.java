package com.captaincody.easytoolsexpanded.registry;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    /** Material id of the plate on a piece of armor (any armor: vanilla, modded or ETE's). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> PLATE = COMPONENTS.registerComponentType(
            "plate", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** Present on a tool that hit 0 durability: it works like a bare hand until repaired. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> BROKEN = COMPONENTS.registerComponentType(
            "broken", b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    /** Grams per material stored in a Workbench; kept on the item when the bench is broken. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Map<String, Integer>>> BANK = COMPONENTS.registerComponentType(
            "bank", b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.INT))
                    .networkSynchronized(ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT)));

    /** Total experience of a tool or weapon; its level follows from it (see Leveling). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> XP = COMPONENTS.registerComponentType(
            "xp", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).ignoreSwapAnimation());

    /** Gems slotted into a tool or weapon, by slot, e.g. ["speed_2", "", "luck_1"] ("" = empty slot). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<String>>> GEMS = COMPONENTS.registerComponentType(
            "gems", b -> b.persistent(Codec.STRING.listOf())
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())));

    private ModDataComponents() {}
}
