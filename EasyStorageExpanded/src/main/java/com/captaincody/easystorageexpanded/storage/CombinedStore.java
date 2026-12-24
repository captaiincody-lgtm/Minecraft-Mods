package com.captaincody.easystorageexpanded.storage;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Several crystals working as one: the terminal's own and those in the extenders touching it.
 *
 * <p>A resource stays together in the crystal that already has it. Only when that one is full does it spill into another.
 * Each crystal keeps its own tier and limits. The index list is that of every crystal, one after the other.
 */
public final class CombinedStore<T extends Resource> implements Storage<T> {
    private final StoreType<T> type;
    private final List<ResourceStore<T>> stores;

    /** @param stores at least one */
    public CombinedStore(List<ResourceStore<T>> stores) {
        this.type = stores.getFirst().type();
        this.stores = List.copyOf(stores);
    }

    @Override
    public List<ResourceStore<T>> stores() {
        return this.stores;
    }

    @Override
    public long amountOf(T resource) {
        long amount = 0;
        for (ResourceStore<T> store : this.stores) {
            amount += store.amountOf(resource);
        }
        return amount;
    }

    @Override
    public long addedAt(T resource) {
        long added = 0;
        for (ResourceStore<T> store : this.stores) {
            added = Math.max(added, store.addedAt(resource));
        }
        return added;
    }

    @Override
    public long capacityOf(T resource) {
        long capacity = 0;
        for (ResourceStore<T> store : this.stores) {
            capacity += store.capacityOf(resource);
        }
        return capacity;
    }

    @Override
    public int types() {
        int types = 0;
        for (ResourceStore<T> store : this.stores) {
            types += store.types();
        }
        return types;
    }

    @Override
    public int maxTypes() {
        int types = 0;
        for (ResourceStore<T> store : this.stores) {
            types += store.maxTypes();
        }
        return types;
    }

    @Override
    public long total() {
        long total = 0;
        for (ResourceStore<T> store : this.stores) {
            total += store.total();
        }
        return total;
    }

    @Override
    public void forEach(BiConsumer<T, Long> action) {
        if (this.stores.size() == 1) {
            this.stores.getFirst().forEach(action);
            return;
        }
        Map<T, Long> all = new LinkedHashMap<>();
        for (ResourceStore<T> store : this.stores) {
            store.forEach((resource, amount) -> all.merge(resource, amount, Long::sum));
        }
        all.forEach(action);
    }

    // ---------------------------------------------------------------- ResourceHandler

    @Override
    public int insert(T resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int moved = 0;
        for (ResourceStore<T> store : this.stores) {
            if (moved < amount && store.amountOf(resource) > 0) {
                moved += store.insert(resource, amount - moved, transaction);
            }
        }
        for (ResourceStore<T> store : this.stores) {
            if (moved < amount) {
                moved += store.insert(resource, amount - moved, transaction);
            }
        }
        return moved;
    }

    /** Takes from the last crystal first, so what spilled over is used up before the rest. */
    @Override
    public int extract(T resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int moved = 0;
        for (int i = this.stores.size() - 1; i >= 0 && moved < amount; i--) {
            moved += this.stores.get(i).extract(resource, amount - moved, transaction);
        }
        return moved;
    }

    @Override
    public int size() {
        int size = 0;
        for (ResourceStore<T> store : this.stores) {
            size += store.size();
        }
        return size;
    }

    private interface At<T extends Resource, R> {
        R apply(ResourceStore<T> store, int index);
    }

    private <R> R at(int index, R outside, At<T, R> action) {
        int left = index;
        for (ResourceStore<T> store : this.stores) {
            if (left >= 0 && left < store.size()) {
                return action.apply(store, left);
            }
            left -= store.size();
        }
        return outside;
    }

    @Override
    public T getResource(int index) {
        return this.at(index, this.type.empty(), ResourceStore::getResource);
    }

    @Override
    public long getAmountAsLong(int index) {
        return this.at(index, 0L, ResourceStore::getAmountAsLong);
    }

    @Override
    public long getCapacityAsLong(int index, T resource) {
        return this.at(index, 0L, (store, i) -> store.getCapacityAsLong(i, resource));
    }

    @Override
    public boolean isValid(int index, T resource) {
        return this.at(index, false, (store, i) -> store.isValid(i, resource));
    }

    /** The index only has to be one that takes the resource. Which crystal it goes to is decided as for any other insert. */
    @Override
    public int insert(int index, T resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        return this.isValid(index, resource) ? this.insert(resource, amount, transaction) : 0;
    }

    @Override
    public int extract(int index, T resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        return this.at(index, 0, (store, i) -> store.extract(i, resource, amount, transaction));
    }
}
