package com.captaincody.easyenergyexpanded.crystal;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.captaincody.easyenergyexpanded.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** One holder. A crystal and its energy belong to the north-west holder of its square, and the others point there. */
public class CrystalHolderBlockEntity extends BlockEntity {
    /** How often a crystal's look is checked against its charge, and in how many steps. */
    private static final int SHOW_EVERY = 10;
    private static final int SHOW_STEPS = 40;

    private ItemStack crystal = ItemStack.EMPTY;
    private long charge;
    /** Where the crystal over this holder belongs, seen from here. Null without one. */
    private BlockPos owner;

    private CrystalBank bank;
    private long shownCharge;
    private int signal;
    private BlockCapabilityCache<EnergyHandler, Direction> below;
    private final EnergyHandler sides = new Side(true);
    private final EnergyHandler bottom = new Side(false);

    public CrystalHolderBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.CRYSTAL_HOLDER_ENTITY.get(), pos, state);
    }

    // ---------------------------------------------------------------- the crystal

    /** The tier of the crystal that belongs to this very holder, or 0. */
    public int crystalTier() {
        return EnergyCrystalItem.tier(this.crystal);
    }

    public long charge() {
        return this.charge;
    }

    /** How full this holder's crystal is, from 0 to 1. */
    public float fill() {
        return this.crystalTier() == 0 ? 0 : (float) ((double) this.charge / EnergyCrystalItem.capacity(this.crystalTier()));
    }

    void setCharge(long charge) {
        this.charge = charge;
    }

    public boolean isTaken() {
        if (this.owner == null) {
            return false;
        }
        // If the crystal went away while this holder's chunk wasn't loaded, the holder is free again.
        BlockPos corner = this.worldPosition.offset(this.owner);
        return !this.level.isLoaded(corner) || this.level.getBlockEntity(corner) instanceof CrystalHolderBlockEntity first && first.crystalTier() > 0;
    }

    /** Puts one crystal in, over a free square of holders that this one is part of. The stack itself is left alone. */
    public boolean install(ItemStack stack) {
        int size = EnergyCrystalItem.tier(stack);
        BlockPos corner = this.freeSquare(size);
        if (corner == null || !(this.level.getBlockEntity(corner) instanceof CrystalHolderBlockEntity first)) {
            return false;
        }
        first.crystal = EnergyCrystalItem.withCharge(stack.copyWithCount(1), 0);
        first.charge = EnergyCrystalItem.charge(stack);
        for (CrystalHolderBlockEntity holder : square(corner, size)) {
            holder.owner = corner.subtract(holder.worldPosition);
            holder.changed();
        }
        first.showSquare(corner, size);
        return true;
    }

    /** Takes out the crystal over this holder, with its charge. */
    public ItemStack takeOut() {
        if (this.owner == null) {
            return ItemStack.EMPTY;
        }
        BlockPos corner = this.worldPosition.offset(this.owner);
        if (!(this.level.getBlockEntity(corner) instanceof CrystalHolderBlockEntity first) || first.crystalTier() == 0) {
            this.owner = null;
            this.changed();
            return ItemStack.EMPTY;
        }
        int size = first.crystalTier();
        ItemStack taken = EnergyCrystalItem.withCharge(first.crystal, first.charge);
        first.crystal = ItemStack.EMPTY;
        first.charge = 0;
        for (CrystalHolderBlockEntity holder : this.square(corner, size)) {
            holder.owner = null;
            holder.changed();
        }
        this.showSquare(corner, size);
        return taken;
    }

    /** The holders of a square that are there. */
    private List<CrystalHolderBlockEntity> square(BlockPos corner, int size) {
        List<CrystalHolderBlockEntity> found = new ArrayList<>();
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                BlockPos at = corner.offset(x, 0, z);
                if (this.level.isLoaded(at) && this.level.getBlockEntity(at) instanceof CrystalHolderBlockEntity holder) {
                    found.add(holder);
                }
            }
        }
        return found;
    }

    private BlockPos freeSquare(int size) {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                BlockPos corner = this.worldPosition.offset(-x, 0, -z);
                List<CrystalHolderBlockEntity> holders = this.square(corner, size);
                if (holders.size() == size * size && holders.stream().noneMatch(CrystalHolderBlockEntity::isTaken)) {
                    return corner;
                }
            }
        }
        return null;
    }

    /** Opens or closes the walls between the holders of a square. */
    private void showSquare(BlockPos corner, int size) {
        for (CrystalHolderBlockEntity holder : this.square(corner, size)) {
            BlockPos at = holder.worldPosition;
            // Leave out a holder that is being broken right now.
            if (!this.level.getBlockState(at).is(ModBlocks.CRYSTAL_HOLDER.get())) {
                continue;
            }
            BlockState state = holder.getBlockState().setValue(CrystalHolderBlock.FILLED, holder.isTaken());
            for (Map.Entry<Direction, BooleanProperty> side : CrystalHolderBlock.OPEN.entrySet()) {
                BlockPos next = at.relative(side.getKey()).subtract(corner);
                boolean inside = next.getX() >= 0 && next.getX() < size && next.getZ() >= 0 && next.getZ() < size;
                state = state.setValue(side.getValue(), holder.isTaken() && inside);
            }
            if (state != holder.getBlockState()) {
                this.level.setBlock(at, state, Block.UPDATE_ALL);
            }
        }
    }

    // ---------------------------------------------------------------- the bank

    /** Every crystal connected to this holder. */
    public CrystalBank bank() {
        if (this.bank == null || !this.bank.isValid()) {
            this.bank = CrystalBank.find(this);
        }
        return this.bank;
    }

    void join(CrystalBank bank) {
        if (this.bank != null && this.bank != bank) {
            this.bank.forget();
        }
        this.bank = bank;
    }

    /** Makes this holder's bank, and those of its neighbours, look for their holders again. */
    private void forgetBanks() {
        if (this.bank != null) {
            this.bank.forget();
        }
        for (Direction direction : Direction.values()) {
            BlockPos next = this.worldPosition.relative(direction);
            if (this.level.isLoaded(next) && this.level.getBlockEntity(next) instanceof CrystalHolderBlockEntity other && other.bank != null) {
                other.bank.forget();
            }
        }
    }

    /** Power goes in through the top and sides, and anything may pull it out. Underneath it only comes out. */
    public EnergyHandler energy(Direction side) {
        return side == Direction.DOWN ? this.bottom : this.sides;
    }

    /** Looks its bank up on every call, so that cables can hold on to it. */
    private final class Side implements EnergyHandler {
        private final boolean takes;

        private Side(boolean takes) {
            this.takes = takes;
        }

        @Override
        public long getAmountAsLong() {
            return CrystalHolderBlockEntity.this.bank().getAmountAsLong();
        }

        @Override
        public long getCapacityAsLong() {
            return CrystalHolderBlockEntity.this.bank().getCapacityAsLong();
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            return this.takes ? CrystalHolderBlockEntity.this.bank().insert(amount, transaction) : 0;
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            return CrystalHolderBlockEntity.this.bank().extract(amount, transaction);
        }
    }

    // ---------------------------------------------------------------- ticking

    void serverTick(ServerLevel level) {
        if (this.bank().stored() > 0) {
            if (this.below == null) {
                this.below = BlockCapabilityCache.create(Capabilities.Energy.BLOCK, level, this.worldPosition.below(), Direction.UP);
            }
            EnergyHandler target = this.below.getCapability();
            // Holders under holders are part of the same bank.
            if (target != null && !(target instanceof Side)) {
                EnergyHandlerUtil.move(this.bank(), target, Integer.MAX_VALUE, null);
            }
        }
        if ((level.getGameTime() + this.worldPosition.asLong()) % SHOW_EVERY != 0) {
            return;
        }
        this.wakePipes(level);
        if (this.bank().signal() != this.signal) {
            this.signal = this.bank().signal();
            level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
        }
        if (this.crystalTier() > 0) {
            long step = Math.max(1, EnergyCrystalItem.capacity(this.crystalTier()) / SHOW_STEPS);
            if (this.shownCharge / step != this.charge / step || this.shownCharge == 0 != (this.charge == 0)) {
                this.changedLook(level);
            }
        }
    }

    /** Some pipes, like those of Pipez, only start to pull once the block beside them has asked for their side. */
    private void wakePipes(ServerLevel level) {
        if (this.bank().stored() == 0) {
            return;
        }
        for (Direction direction : Direction.values()) {
            BlockPos next = this.worldPosition.relative(direction);
            // The one below is asked every tick anyway.
            if (direction != Direction.DOWN && level.isLoaded(next)) {
                level.getCapability(Capabilities.Energy.BLOCK, next, direction.getOpposite());
            }
        }
    }

    private void changedLook(ServerLevel level) {
        this.shownCharge = this.charge;
        level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
    }

    private void changed() {
        this.setChanged();
        this.forgetBanks();
        if (this.level instanceof ServerLevel server) {
            this.changedLook(server);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level instanceof ServerLevel) {
            this.forgetBanks();
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this.bank != null) {
            this.bank.forget();
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        if (this.bank != null) {
            this.bank.forget();
        }
    }

    /** Breaking any holder of a square drops its crystal, with its charge. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level instanceof ServerLevel server) {
            ItemStack dropped = this.takeOut();
            if (!dropped.isEmpty()) {
                Containers.dropItemStack(server, pos.getX(), pos.getY(), pos.getZ(), dropped);
            }
        }
    }

    // ---------------------------------------------------------------- saving and sending

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("crystal", ItemStack.OPTIONAL_CODEC, this.crystal);
        output.putLong("charge", this.charge);
        output.storeNullable("owner", BlockPos.CODEC, this.owner);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.crystal = input.read("crystal", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.charge = Math.clamp(input.getLongOr("charge", 0), 0, EnergyCrystalItem.capacity(this.crystalTier()));
        this.owner = input.read("owner", BlockPos.CODEC).orElse(null);
        this.shownCharge = this.charge;
    }
}
