package com.captaincody.easystorageexpanded.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.transfer.resource.Resource;

/** One crystal's or tank's contents in the world save, in a file of its own. */
public final class StoreData<T extends Resource> extends SavedData {
    /** Added is when some last came in. Saves from before that was noted have 0. */
    private record Line<T>(T resource, long amount, long added) {}

    private final ResourceStore<T> store;
    /** Contents that couldn't be read, such as items from a mod that was removed. They are kept, and come back with the mod. */
    private final List<Tag> unreadable = new ArrayList<>();

    private StoreData(StoreType<T> type, UUID id) {
        this.store = new ResourceStore<>(type, id, this::setDirty);
    }

    public static <T extends Resource> ResourceStore<T> get(MinecraftServer server, StoreType<T> type, UUID id) {
        return server.getDataStorage().computeIfAbsent(new SavedDataType<>(
                EasyStorageExpanded.id("stores/" + type.name() + "/" + id), () -> new StoreData<>(type, id), codec(type, id))).store;
    }

    static <T extends Resource> Codec<StoreData<T>> codec(StoreType<T> type, UUID id) {
        Codec<Line<T>> lineCodec = RecordCodecBuilder.create(i -> i.group(
                type.codec().fieldOf("resource").forGetter(Line::resource),
                Codec.LONG.fieldOf("amount").forGetter(Line::amount),
                Codec.LONG.optionalFieldOf("added", 0L).forGetter(Line::added)).apply(i, Line::new));
        return new Codec<>() {
            @Override
            public <D> DataResult<D> encode(StoreData<T> data, DynamicOps<D> ops, D prefix) {
                List<D> lines = new ArrayList<>();
                data.store.forEach((resource, amount) -> lineCodec.encodeStart(ops, new Line<>(resource, amount, data.store.addedAt(resource)))
                        .resultOrPartial(error -> EasyStorageExpanded.LOGGER.error("Could not save {} x {}: {}", amount, resource, error))
                        .ifPresent(lines::add));
                for (Tag tag : data.unreadable) {
                    lines.add(NbtOps.INSTANCE.convertTo(ops, tag));
                }
                return DataResult.success(ops.createMap(Map.of(ops.createString("contents"), ops.createList(lines.stream()))));
            }

            @Override
            public <D> DataResult<Pair<StoreData<T>, D>> decode(DynamicOps<D> ops, D input) {
                StoreData<T> data = new StoreData<>(type, id);
                ops.get(input, "contents").flatMap(ops::getStream).result().ifPresent(stream -> stream.forEach(raw -> {
                    Line<T> line = lineCodec.parse(ops, raw).result().orElse(null);
                    if (line == null || line.resource().isEmpty()) {
                        data.unreadable.add(ops.convertTo(NbtOps.INSTANCE, raw));
                    } else if (line.amount() > 0) {
                        data.store.load(line.resource(), line.amount(), line.added());
                    }
                }));
                if (!data.unreadable.isEmpty()) {
                    EasyStorageExpanded.LOGGER.warn("Kept {} stored entries that can't be read right now", data.unreadable.size());
                }
                return DataResult.success(Pair.of(data, ops.empty()));
            }
        };
    }
}
