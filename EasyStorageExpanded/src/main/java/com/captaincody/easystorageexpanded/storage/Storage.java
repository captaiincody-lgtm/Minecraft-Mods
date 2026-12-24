package com.captaincody.easystorageexpanded.storage;

import java.util.List;
import java.util.function.BiConsumer;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** What a terminal works with: the contents of one crystal or tank, or of several crystals together. */
public interface Storage<T extends Resource> extends ResourceHandler<T> {
    /** The crystals or tanks behind this. */
    List<ResourceStore<T>> stores();

    long amountOf(T resource);

    /** When some of a resource last came in, in milliseconds. 0 if that was never noted. */
    long addedAt(T resource);

    /** How much of one resource can be stored in total, if there is a free place for it. */
    long capacityOf(T resource);

    /** Kinds in use. */
    int types();

    int maxTypes();

    /** Single items, or millibuckets. */
    long total();

    /** Visits every stored resource once. */
    void forEach(BiConsumer<T, Long> action);

    /** Insert outside of any transaction. Returns how much went in. */
    default int insertNow(T resource, int amount) {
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
    default int extractNow(T resource, int amount) {
        if (resource.isEmpty() || amount <= 0) {
            return 0;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            int moved = this.extract(resource, amount, transaction);
            transaction.commit();
            return moved;
        }
    }
}
