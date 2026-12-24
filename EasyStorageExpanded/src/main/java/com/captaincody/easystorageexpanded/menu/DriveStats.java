package com.captaincody.easystorageexpanded.menu;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.captaincody.easystorageexpanded.block.TerminalBlockEntity;
import com.captaincody.easystorageexpanded.net.ModNetwork;
import com.captaincody.easystorageexpanded.storage.ResourceStore;
import com.captaincody.easystorageexpanded.storage.Storage;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;

/** The numbers behind the terminal's capacity display and the Crystal Drive screen. */
public final class DriveStats {
    /** In place of a drive's number: every crystal together, or nothing at all. */
    public static final int ALL = -1;
    public static final int NONE = -2;
    /** How many lines each list on the Crystal Drive screen has at most. */
    private static final int LINES = 50;

    /**
     * One crystal or tank.
     *
     * @param id stays the same when the crystal moves
     * @param name given by a player, or empty
     * @param place for crystals, 0 in the terminal's holder, then 9 for each extender
     * @param fullness from 0 to 1
     */
    public record Drive(UUID id, String name, int kind, int place, int tier, int types, long total, double fullness) {
        public int maxTypes() {
            return StoreType.maxTypes(this.kind, this.tier);
        }

        public long unitsPerType() {
            return StoreType.unitsPerType(this.kind, this.tier);
        }
    }

    /** One crystal, or several added up. */
    public record Sum(int types, int maxTypes, long total, long unitsPerType, double fullness) {
        /** Every crystal counts towards the fullness by how much it can hold. */
        public static Sum of(List<Drive> drives) {
            int types = 0;
            int maxTypes = 0;
            long total = 0;
            long units = 0;
            double used = 0;
            double room = 0;
            for (Drive drive : drives) {
                types += drive.types();
                maxTypes += drive.maxTypes();
                total += drive.total();
                units += drive.unitsPerType();
                double size = (double) drive.maxTypes() * drive.unitsPerType();
                used += size * drive.fullness();
                room += size;
            }
            return new Sum(types, maxTypes, total, units, room == 0 ? 0 : used / room);
        }
    }

    public record ModLine(String mod, int types, long total) {}

    static List<Drive> drives(TerminalBlockEntity terminal) {
        List<Drive> drives = new ArrayList<>();
        for (TerminalBlockEntity.Held held : terminal.crystals()) {
            drives.add(drive(held.store(), held.place(), held.name()));
        }
        for (Storage<?> tank : tanks(terminal)) {
            drives.add(drive(tank.stores().getFirst(), 0, terminal.tankName(tank.stores().getFirst().type().kind())));
        }
        return drives;
    }

    private static List<Storage<?>> tanks(TerminalBlockEntity terminal) {
        List<Storage<?>> tanks = new ArrayList<>();
        if (terminal.fluids() != null) {
            tanks.add(terminal.fluids());
        }
        if (terminal.gases() != null) {
            tanks.add(terminal.gases());
        }
        return tanks;
    }

    private static Drive drive(ResourceStore<?> store, int place, String name) {
        return new Drive(store.id(), name, store.type().kind(), place, store.tier(), store.types(), store.total(), store.fullness());
    }

    /** The storage behind a number in the list from {@link #drives}, or null. */
    static Storage<?> find(TerminalBlockEntity terminal, int drive) {
        if (drive == ALL) {
            return terminal.items();
        }
        List<TerminalBlockEntity.Held> crystals = terminal.crystals();
        if (drive >= 0 && drive < crystals.size()) {
            return crystals.get(drive).store();
        }
        List<Storage<?>> tanks = tanks(terminal);
        int tank = drive - crystals.size();
        return tank >= 0 && tank < tanks.size() ? tanks.get(tank) : null;
    }

    static <T extends Resource> ModNetwork.Detail detail(int containerId, int drive, Storage<T> storage) {
        List<ModNetwork.Line> all = new ArrayList<>();
        Map<String, long[]> mods = new HashMap<>();
        Map<Resource, Double> fullness = new HashMap<>();
        storage.forEach((resource, amount) -> {
            all.add(new ModNetwork.Line(resource, amount));
            fullness.put(resource, (double) amount / Math.max(1, storage.capacityOf(resource)));
            if (resource instanceof ItemResource item) {
                long[] sum = mods.computeIfAbsent(BuiltInRegistries.ITEM.getKey(item.getItem()).getNamespace(), mod -> new long[2]);
                sum[0]++;
                sum[1] += amount;
            }
        });
        List<ModNetwork.Line> most = all.stream().sorted(Comparator.comparingLong(ModNetwork.Line::amount).reversed()).limit(LINES).toList();
        List<ModNetwork.Line> fullest = all.stream()
                .sorted(Comparator.comparingDouble((ModNetwork.Line line) -> fullness.get(line.resource())).reversed()).limit(LINES).toList();
        List<ModLine> modLines = mods.entrySet().stream().map(entry -> new ModLine(entry.getKey(), (int) entry.getValue()[0], entry.getValue()[1]))
                .sorted(Comparator.comparingInt(ModLine::types).reversed().thenComparing(ModLine::mod)).limit(LINES).toList();
        return new ModNetwork.Detail(containerId, drive, storage.stores().getFirst().type().kind(), most, fullest, modLines);
    }

    private DriveStats() {}
}
