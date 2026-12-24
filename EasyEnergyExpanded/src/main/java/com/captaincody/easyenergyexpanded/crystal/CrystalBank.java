package com.captaincody.easyenergyexpanded.crystal;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * All the holders that touch each other, sharing their crystals. The energy itself stays with each crystal. A bank is found again
 * whenever a holder or crystal comes or goes.
 */
public final class CrystalBank extends SnapshotJournal<long[]> implements EnergyHandler {
    private final List<CrystalHolderBlockEntity> crystals = new ArrayList<>();
    private boolean valid = true;
    private long capacity;
    private long stored;

    static CrystalBank find(CrystalHolderBlockEntity start) {
        CrystalBank bank = new CrystalBank();
        Level level = start.getLevel();
        Set<BlockPos> seen = new HashSet<>(Set.of(start.getBlockPos()));
        Deque<CrystalHolderBlockEntity> open = new ArrayDeque<>(List.of(start));
        while (!open.isEmpty()) {
            CrystalHolderBlockEntity holder = open.poll();
            holder.join(bank);
            if (holder.crystalTier() > 0) {
                bank.crystals.add(holder);
                bank.capacity += EnergyCrystalItem.capacity(holder.crystalTier());
                bank.stored += holder.charge();
            }
            for (Direction direction : Direction.values()) {
                BlockPos next = holder.getBlockPos().relative(direction);
                if (level.isLoaded(next) && seen.add(next) && level.getBlockEntity(next) instanceof CrystalHolderBlockEntity other) {
                    open.add(other);
                }
            }
        }
        return bank;
    }

    boolean isValid() {
        return this.valid;
    }

    void forget() {
        this.valid = false;
    }

    public int crystals() {
        return this.crystals.size();
    }

    public long stored() {
        return this.stored;
    }

    public long capacity() {
        return this.capacity;
    }

    /** What a comparator reads. */
    int signal() {
        return this.stored == 0 ? 0 : 1 + (int) (14.0 * this.stored / this.capacity);
    }

    @Override
    public long getAmountAsLong() {
        return this.stored;
    }

    @Override
    public long getCapacityAsLong() {
        return this.capacity;
    }

    @Override
    public int insert(int amount, TransactionContext transaction) {
        if (!this.valid || amount <= 0 || this.stored >= this.capacity) {
            return 0;
        }
        this.updateSnapshots(transaction);
        long left = amount;
        for (CrystalHolderBlockEntity crystal : this.crystals) {
            long moved = Math.min(left, EnergyCrystalItem.capacity(crystal.crystalTier()) - crystal.charge());
            crystal.setCharge(crystal.charge() + moved);
            left -= moved;
            if (left == 0) {
                break;
            }
        }
        this.stored += amount - left;
        return (int) (amount - left);
    }

    @Override
    public int extract(int amount, TransactionContext transaction) {
        if (!this.valid || amount <= 0 || this.stored <= 0) {
            return 0;
        }
        this.updateSnapshots(transaction);
        long left = amount;
        // Empty the last one first, so that charge stays where it is instead of moving along the row.
        for (int i = this.crystals.size() - 1; i >= 0 && left > 0; i--) {
            CrystalHolderBlockEntity crystal = this.crystals.get(i);
            long moved = Math.min(left, crystal.charge());
            crystal.setCharge(crystal.charge() - moved);
            left -= moved;
        }
        this.stored -= amount - left;
        return (int) (amount - left);
    }

    @Override
    protected long[] createSnapshot() {
        return this.crystals.stream().mapToLong(CrystalHolderBlockEntity::charge).toArray();
    }

    @Override
    protected void revertToSnapshot(long[] snapshot) {
        this.stored = 0;
        for (int i = 0; i < snapshot.length; i++) {
            this.crystals.get(i).setCharge(snapshot[i]);
            this.stored += snapshot[i];
        }
    }

    @Override
    protected void onRootCommit(long[] original) {
        for (int i = 0; i < original.length; i++) {
            if (this.crystals.get(i).charge() != original[i]) {
                this.crystals.get(i).setChanged();
            }
        }
    }
}
