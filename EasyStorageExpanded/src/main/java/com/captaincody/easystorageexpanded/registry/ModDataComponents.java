package com.captaincody.easystorageexpanded.registry;

import java.util.UUID;

import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, EasyStorageExpanded.MODID);

    /** Which saved contents a crystal or tank points to. The contents live in the world's save, so the item stays small. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> STORE_ID = COMPONENTS.registerComponentType(
            "store_id", b -> b.persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC));

    /** How full a crystal or tank was when last looked at. Only used for its tooltip. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Summary>> SUMMARY = COMPONENTS.registerComponentType(
            "summary", b -> b.persistent(Summary.CODEC).networkSynchronized(Summary.STREAM_CODEC));

    public record Summary(int types, long amount) {
        static final Codec<Summary> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("types").forGetter(Summary::types),
                Codec.LONG.fieldOf("amount").forGetter(Summary::amount)).apply(i, Summary::new));
        static final StreamCodec<ByteBuf, Summary> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Summary::types, ByteBufCodecs.VAR_LONG, Summary::amount, Summary::new);
    }

    private ModDataComponents() {}
}
