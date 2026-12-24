package com.captaincody.easystorageexpanded.storage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * The contents of one crystal or tank. Other mods' pipes talk to this directly.
 *
 * <p>Each index holds one resource, and there is always one more empty index at the end for new resources. An index keeps
 * its place when it runs empty, so a pipe that is walking through the indices never skips one. Changes inside a transaction
 * are kept in a log and undone from it, so nothing has to be copied however full the crystal is.
 */
public final class ResourceStore<T extends Resource> extends SnapshotJournal<Integer> implements ResourceHandler<T> {
    private static final class Entry<T> {
        T resource;
        long amount;

        Entry(T resource) {
            this.resource = resource;
        }
    }

    private record Change<T>(T resource, long delta) {}

    private final StoreType<T> type;
    private final Runnable onChanged;
    private final List<Entry<T>> entries = new ArrayList<>();
    private final Map<T, Integer> places = new HashMap<>();
    private final List<Change<T>> log = new ArrayList<>();
    private int types;
    private int tier = 1;
    private long version;

    public ResourceStore(StoreType<T> type, Runnable onChanged) {
        this.type = type;
        this.onChanged = onChanged;
    }

    public StoreType<T> type() {
        return this.type;
    }

    /** The tier of the crystal or tank these contents are in. It decides how much fits. */
    public void setTier(int tier) {
        this.tier = tier;
    }

    public int maxTypes() {
        return StoreType.maxTypes(this.type.kind(), this.tier);
    }

    public int types() {
        return this.types;
    }

    /** Goes up with every finished change. */
    public long version() {
        return this.version;
    }

    public long amountOf(T resource) {
        Integer place = this.places.get(resource);
        return place == null ? 0 : this.entries.get(place).amount;
    }

    public long total() {
        long total = 0;
        for (Entry<T> entry : this.entries) {
            total += entry.amount;
        }
        return total;
    }

    public void forEach(BiConsumer<T, Long> action) {
        for (Entry<T> entry : this.entries) {
            if (entry.amount > 0) {
                action.accept(entry.resource, entry.amount);
            }
        }
    }

    // ---------------------------------------------------------------- changes

    /** Used when loading: puts contents back without any limit. */
    void load(T resource, long amount) {
        this.change(resource, amount, -1);
    }

    /** Insert outside of any transaction. Returns how much went in. */
    public int insertNow(T resource, int amount) {
        if (resource.isEmpty() || amount <= 0) {
            return 0;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            int moved = this.insert(resource, amount, transaction);
            transaction.commit();
            return moved;
        }
    }

    /** Extract outside of any transaction. Returns how much came out. */
    public int extractNow(T resource, int amount) {
        if (resource.isEmpty() || amount <= 0) {
            return 0;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            int moved = this.extract(resource, amount, transaction);
            transaction.commit();
            return moved;
        }
    }

    private void change(T resource, long delta, int wantedPlace) {
        Integer place = this.places.get(resource);
        if (place == null) {
            place = wantedPlace >= 0 ? wantedPlace : this.freePlace();
            if (place == this.entries.size()) {
                this.entries.add(new Entry<>(resource));
            } else {
                Entry<T> reused = this.entries.get(place);
                this.places.remove(reused.resource);
                reused.resource = resource;
            }
            this.places.put(resource, place);
        }
        Entry<T> entry = this.entries.get(place);
        boolean before = entry.amount > 0;
        entry.amount += delta;
        boolean after = entry.amount > 0;
        if (before != after) {
            this.types += after ? 1 : -1;
        }
    }

    private int freePlace() {
        if (this.types < this.entries.size()) {
            for (int i = 0; i < this.entries.size(); i++) {
                if (this.entries.get(i).amount == 0) {
                    return i;
                }
            }
        }
        return this.entries.size();
    }

    private int insertAt(T resource, int amount, int wantedPlace, TransactionContext transaction) {
        long stored = this.amountOf(resource);
        if (stored == 0 && this.types >= this.maxTypes()) {
            return 0;
        }
        int moved = (int) Math.min(amount, Math.max(0, this.type.capacity(resource, this.tier) - stored));
        if (moved > 0) {
            this.updateSnapshots(transaction);
            this.change(resource, moved, wantedPlace);
            this.log.add(new Change<>(resource, moved));
        }
        return moved;
    }

    @Override
    protected Integer createSnapshot() {
        return this.log.size();
    }

    @Override
    protected void revertToSnapshot(Integer size) {
        while (this.log.size() > size) {
            Change<T> last = this.log.removeLast();
            this.change(last.resource(), -last.delta(), -1);
        }
    }

    @Override
    protected void onRootCommit(Integer originalState) {
        this.log.clear();
        this.version++;
        this.onChanged.run();
    }

    // ---------------------------------------------------------------- ResourceHandler

    @Override
    public int size() {
        return this.entries.size() + 1;
    }

    private Entry<T> filled(int index) {
        if (index < 0 || index >= this.entries.size()) {
            return null;
        }
        Entry<T> entry = this.entries.get(index);
        return entry.amount > 0 ? entry : null;
    }

    @Override
    public T getResource(int index) {
        Entry<T> entry = this.filled(index);
        return entry == null ? this.type.empty() : entry.resource;
    }

    @Override
    public long getAmountAsLong(int index) {
        Entry<T> entry = this.filled(index);
        return entry == null ? 0 : entry.amount;
    }

    @Override
    public long getCapacityAsLong(int index, T resource) {
        if (this.filled(index) == null && this.types >= this.maxTypes()) {
            return 0;
        }
        return this.type.capacity(resource, this.tier);
    }

    @Override
    public boolean isValid(int index, T resource) {
        Entry<T> entry = this.filled(index);
        return entry == null ? this.amountOf(resource) == 0 && this.types < this.maxTypes() : entry.resource.equals(resource);
    }

    @Override
    public int insert(int index, T resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (index < 0 || !this.isValid(index, resource)) {
            return 0;
        }
        return this.insertAt(resource, amount, Math.min(index, this.entries.size()), transaction);
    }

    @Override
    public int insert(T resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        return this.insertAt(resource, amount, -1, transaction);
    }

    @Override
    public int extract(int index, T resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        Entry<T> entry = this.filled(index);
        return entry != null && entry.resource.equals(resource) ? this.extract(resource, amount, transaction) : 0;
    }

    @Override
    public int extract(T resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int moved = (int) Math.min(amount, this.amountOf(resource));
        if (moved > 0) {
            this.updateSnapshots(transaction);
            this.change(resource, -moved, -1);
            this.log.add(new Change<>(resource, -moved));
        }
        return moved;
    }
}
