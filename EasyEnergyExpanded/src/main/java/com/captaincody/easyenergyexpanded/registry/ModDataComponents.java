package com.captaincody.easyenergyexpanded.registry;

import com.captaincody.easyenergyexpanded.EasyEnergyExpanded;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, EasyEnergyExpanded.MODID);

    /** The energy in a crystal. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> CHARGE = COMPONENTS.registerComponentType(
            "charge", b -> b.persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG));

    /** How far a reactor's star has grown. A picked up reactor keeps it. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Star>> STAR = COMPONENTS.registerComponentType(
            "star", b -> b.persistent(Star.CODEC).networkSynchronized(Star.STREAM_CODEC));

    public record Star(int heat, int tier) {
        static final Codec<Star> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("heat").forGetter(Star::heat),
                Codec.INT.fieldOf("tier").forGetter(Star::tier)).apply(i, Star::new));
        static final StreamCodec<ByteBuf, Star> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Star::heat, ByteBufCodecs.VAR_INT, Star::tier, Star::new);
    }

    private ModDataComponents() {}
}
