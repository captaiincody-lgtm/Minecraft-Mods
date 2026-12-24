package com.captaincody.easystorageexpanded.storage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiConsumer;

import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * The contents of one crystal or tank. Other mods' pipes talk to this directly.
 *
 * <p>Each index holds one resource, and there is always one more empty index at the end for new resources. An index keeps
 * its place when it runs empty, so a pipe that is walking through the indices never skips one. Changes inside a transaction
 * are kept in a log and undone from it, so nothing has to be copied however full the crystal is.
 */
public final class ResourceStore<T extends Resource> extends SnapshotJournal<Integer> implements Storage<T> {
    private static final class Entry<T> {
        T resource;
        long amount;
        long added;

        Entry(T resource) {
            this.resource = resource;
        }
    }

    private record Change<T>(T resource, long delta) {}

    private record Recent<T>(T resource, long version) {}

    /** How many changes are remembered, so open screens only have to be told what is different. */
    private static final int REMEMBERED = 2048;

    /** The clock behind {@link #addedAt}. It never gives the same time twice, so the order is always clear. */
    private static final AtomicLong LAST_ADDED = new AtomicLong();

    private final StoreType<T> type;
    private final UUID id;
    private final Runnable onChanged;
    private final List<Entry<T>> entries = new ArrayList<>();
    private final Map<T, Integer> places = new HashMap<>();
    private final List<Change<T>> log = new ArrayList<>();
    private final Deque<Recent<T>> recent = new ArrayDeque<>();
    /** Changes up to this version are no longer remembered. */
    private long forgotten;
    private int types;
    private long total;
    private int tier = 1;
    private long version;
    private double fullness;
    private long fullnessVersion = -1;

    public ResourceStore(StoreType<T> type, UUID id, Runnable onChanged) {
        this.type = type;
        this.id = id;
        this.onChanged = onChanged;
    }

    public StoreType<T> type() {
        return this.type;
    }

    /** Which crystal or tank this is. It stays the same when the crystal moves or is upgraded. */
    public UUID id() {
        return this.id;
    }

    /** The tier of the crystal or tank these contents are in. It decides how much fits. */
    public void setTier(int tier) {
        if (this.tier != tier) {
            this.tier = tier;
            this.fullnessVersion = -1;
        }
    }

    public int tier() {
        return this.tier;
    }

    @Override
    public List<ResourceStore<T>> stores() {
        return List.of(this);
    }

    @Override
    public long capacityOf(T resource) {
        return this.type.capacity(resource, this.tier);
    }

    @Override
    public int maxTypes() {
        return StoreType.maxTypes(this.type.kind(), this.tier);
    }

    @Override
    public int types() {
        return this.types;
    }

    /** Goes up with every finished change. */
    public long version() {
        return this.version;
    }

    @Override
    public long amountOf(T resource) {
        Integer place = this.places.get(resource);
        return place == null ? 0 : this.entries.get(place).amount;
    }

    @Override
    public long addedAt(T resource) {
        Integer place = this.places.get(resource);
        return place == null ? 0 : this.entries.get(place).added;
    }

    @Override
    public long total() {
        return this.total;
    }

    /** From 0 to 1, where 1 means that every kind is in use and holds as much as it can. */
    public double fullness() {
        if (this.fullnessVersion != this.version) {
            this.fullnessVersion = this.version;
            double sum = 0;
            for (Entry<T> entry : this.entries) {
                if (entry.amount > 0) {
                    sum += (double) entry.amount / this.capacityOf(entry.resource);
                }
            }
            this.fullness = sum / this.maxTypes();
        }
        return this.fullness;
    }

    /** What changed after a version, or null if that is too long ago to tell. */
    public Set<T> changedSince(long since) {
        if (since < this.forgotten) {
            return null;
        }
        Set<T> changed = new HashSet<>();
        Iterator<Recent<T>> newestFirst = this.recent.descendingIterator();
        while (newestFirst.hasNext()) {
            Recent<T> change = newestFirst.next();
            if (change.version() <= since) {
                break;
            }
            changed.add(change.resource());
        }
        return changed;
    }

    @Override
    public void forEach(BiConsumer<T, Long> action) {
        for (Entry<T> entry : this.entries) {
            if (entry.amount > 0) {
                action.accept(entry.resource, entry.amount);
            }
        }
    }

    // ---------------------------------------------------------------- changes

    /** Used when loading: puts contents back without any limit. */
    void load(T resource, long amount, long added) {
        this.change(resource, amount, -1);
        this.entries.get(this.places.get(resource)).added = added;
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
                reused.added = 0;
            }
            this.places.put(resource, place);
        }
        Entry<T> entry = this.entries.get(place);
        boolean before = entry.amount > 0;
        entry.amount += delta;
        this.total += delta;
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
        this.version++;
        for (Change<T> change : this.log) {
            this.recent.addLast(new Recent<>(change.resource(), this.version));
            Integer place = change.delta() > 0 ? this.places.get(change.resource()) : null;
            if (place != null) {
                this.entries.get(place).added = LAST_ADDED.updateAndGet(last -> Math.max(last + 1, System.currentTimeMillis()));
            }
        }
        this.log.clear();
        while (this.recent.size() > REMEMBERED) {
            this.forgotten = this.recent.removeFirst().version();
        }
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
