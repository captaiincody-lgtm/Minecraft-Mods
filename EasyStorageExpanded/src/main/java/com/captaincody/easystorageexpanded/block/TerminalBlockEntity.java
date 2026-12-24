package com.captaincody.easystorageexpanded.block;

import java.util.EnumMap;
import java.util.Map;

import com.captaincody.easystorageexpanded.registry.ModBlocks;
import com.captaincody.easystorageexpanded.storage.ResourceStore;
import com.captaincody.easystorageexpanded.storage.StoreItem;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;

/** Holds the crystal and the upgrades. What is stored belongs to the crystal and the tanks, not to this block. */
public class TerminalBlockEntity extends BlockEntity {
    public static final int CRYSTAL_SLOT = 0;
    public static final int UPGRADE_START = 1;
    public static final int UPGRADES = 8;
    public static final int PARTS = UPGRADE_START + UPGRADES;

    private final SimpleContainer parts = new SimpleContainer(PARTS) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public ItemStack removeItem(int slot, int count) {
            TerminalBlockEntity.this.updateSummaries();
            return super.removeItem(slot, count);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            TerminalBlockEntity.this.updateSummaries();
            return super.removeItemNoUpdate(slot);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            TerminalBlockEntity.this.partsChanged();
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return fits(this, slot, stack);
        }
    };
    private final Map<Station, CookStation> cooking = new EnumMap<>(Station.class);

    /** The open contents of the crystal and tanks, by kind. Only on the server. */
    private final ResourceStore<?>[] stores = new ResourceStore<?>[StoreType.KINDS];
    private final long[] summarized = {-1, -1, -1};
    private boolean ready;

    public TerminalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.TERMINAL_ENTITY.get(), pos, state);
        for (Station station : Station.values()) {
            if (station.cooks()) {
                this.cooking.put(station, new CookStation(station, this::setChanged));
            }
        }
    }

    // ---------------------------------------------------------------- crystal and upgrades

    public SimpleContainer parts() {
        return this.parts;
    }

    public static boolean isPart(ItemStack stack) {
        return StoreItem.isKind(stack, StoreType.ITEM) || Station.of(stack) != null;
    }

    /** One of each upgrade, except furnaces: extra ones make cooking faster. */
    public static boolean fits(SimpleContainer parts, int slot, ItemStack stack) {
        if (slot == CRYSTAL_SLOT) {
            return StoreItem.isKind(stack, StoreType.ITEM);
        }
        Station station = Station.of(stack);
        if (station == null) {
            return false;
        }
        for (int i = UPGRADE_START; i < PARTS && !station.cooks(); i++) {
            if (i != slot && Station.of(parts.getItem(i)) == station) {
                return false;
            }
        }
        return true;
    }

    public static int count(SimpleContainer parts, Station station) {
        int count = 0;
        for (int i = UPGRADE_START; i < PARTS; i++) {
            if (Station.of(parts.getItem(i)) == station) {
                count++;
            }
        }
        return count;
    }

    /** Puts one of the held item into the first slot it fits. */
    public boolean install(ItemStack held) {
        for (int i = 0; i < PARTS; i++) {
            if (this.parts.getItem(i).isEmpty() && fits(this.parts, i, held)) {
                this.parts.setItem(i, held.split(1));
                return true;
            }
        }
        return false;
    }

    public CookStation cooking(Station station) {
        return this.cooking.get(station);
    }

    private void partsChanged() {
        this.setChanged();
        if (!(this.level instanceof ServerLevel server) || !this.ready) {
            return;
        }
        this.openStores(server);
        // Items left in a furnace that was taken out go to the crystal, or drop.
        for (Map.Entry<Station, CookStation> entry : this.cooking.entrySet()) {
            SimpleContainer items = entry.getValue().items();
            if (!items.isEmpty() && count(this.parts, entry.getKey()) == 0) {
                for (ItemStack stack : items.removeAllItems()) {
                    this.storeOrDrop(stack);
                }
            }
        }
    }

    private void openStores(ServerLevel server) {
        ResourceStore<?>[] now = new ResourceStore<?>[StoreType.KINDS];
        for (int i = 0; i < PARTS; i++) {
            ItemStack stack = this.parts.getItem(i);
            if (stack.getItem() instanceof StoreItem item && now[item.kind()] == null) {
                now[item.kind()] = StoreItem.open(server.getServer(), stack);
            }
        }
        boolean changed = false;
        for (int kind = 0; kind < now.length; kind++) {
            if (now[kind] != this.stores[kind]) {
                this.stores[kind] = now[kind];
                this.summarized[kind] = -1;
                changed = true;
            }
        }
        BlockState state = this.getBlockState();
        BlockPos other = this.worldPosition.relative(TerminalBlock.directionToOtherHalf(state));
        if (changed) {
            // Pipes hold on to what they found here, so tell them to look again.
            server.invalidateCapabilities(this.worldPosition);
            server.invalidateCapabilities(other);
        }
        int tier = this.parts.getItem(CRYSTAL_SLOT).getItem() instanceof StoreItem crystal ? crystal.tier() : 0;
        if (state.getValue(TerminalBlock.CRYSTAL) != tier) {
            server.setBlock(this.worldPosition, state.setValue(TerminalBlock.CRYSTAL, tier), Block.UPDATE_ALL);
            BlockState otherState = server.getBlockState(other);
            if (otherState.is(state.getBlock())) {
                server.setBlock(other, otherState.setValue(TerminalBlock.CRYSTAL, tier), Block.UPDATE_ALL);
            }
        }
    }

    private void updateSummaries() {
        for (int i = 0; i < PARTS; i++) {
            ItemStack stack = this.parts.getItem(i);
            if (stack.getItem() instanceof StoreItem item) {
                ResourceStore<?> store = this.stores[item.kind()];
                if (store != null && store.version() != this.summarized[item.kind()]) {
                    this.summarized[item.kind()] = store.version();
                    StoreItem.updateSummary(stack, store);
                    this.setChanged();
                }
            }
        }
    }

    // ---------------------------------------------------------------- contents (null without a crystal or tank)

    @SuppressWarnings("unchecked")
    private <T extends Resource> ResourceStore<T> contents(int kind) {
        // A pipe may ask before the first tick after loading.
        if (!this.ready && this.level instanceof ServerLevel server) {
            this.ready = true;
            this.openStores(server);
        }
        return (ResourceStore<T>) this.stores[kind];
    }

    public ResourceStore<ItemResource> items() {
        return this.contents(StoreType.ITEM);
    }

    public ResourceStore<FluidResource> fluids() {
        return this.contents(StoreType.FLUID);
    }

    public ResourceStore<Resource> gases() {
        return this.contents(StoreType.GAS);
    }

    /** Moves as much of the stack as fits into the crystal, shrinking it. Returns how many went in. */
    public int store(ItemStack stack) {
        ResourceStore<ItemResource> items = this.items();
        if (items == null || stack.isEmpty()) {
            return 0;
        }
        int moved = items.insertNow(ItemResource.of(stack), stack.getCount());
        stack.shrink(moved);
        return moved;
    }

    private void storeOrDrop(ItemStack stack) {
        this.store(stack);
        if (!stack.isEmpty() && this.level != null) {
            Containers.dropItemStack(this.level, this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ(), stack);
        }
    }

    // ---------------------------------------------------------------- ticking

    void serverTick(ServerLevel level) {
        this.contents(StoreType.ITEM);
        for (Map.Entry<Station, CookStation> entry : this.cooking.entrySet()) {
            int installed = count(this.parts, entry.getKey());
            if (installed > 0) {
                entry.getValue().tick(level, this, installed);
            }
        }
        if (level.getGameTime() % 10 == 0) {
            this.updateSummaries();
        }
    }

    /** Hands over the experience from cooking. Called when a player opens the terminal. */
    public void giveExperience(ServerPlayer player) {
        for (CookStation station : this.cooking.values()) {
            int points = station.takeExperience();
            if (points > 0) {
                ExperienceOrb.award(player.level(), player.position(), points);
                this.setChanged();
            }
        }
    }

    /** The crystal, the upgrades and anything in the furnaces drop when the terminal is broken. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level instanceof ServerLevel server) {
            this.updateSummaries();
            this.ready = false;
            Containers.dropContents(server, pos, this.parts);
            for (CookStation station : this.cooking.values()) {
                Containers.dropContents(server, pos, station.items());
                int points = station.takeExperience();
                if (points > 0) {
                    ExperienceOrb.award(server, Vec3.atCenterOf(pos), points);
                }
            }
        }
    }

    // ---------------------------------------------------------------- saving

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output.child("parts"), this.parts.getItems());
        this.cooking.forEach((station, cook) -> cook.save(output.child(station.name().toLowerCase(java.util.Locale.ROOT))));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.ready = false;
        this.parts.getItems().replaceAll(stack -> ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input.childOrEmpty("parts"), this.parts.getItems());
        this.cooking.forEach((station, cook) -> cook.load(input.childOrEmpty(station.name().toLowerCase(java.util.Locale.ROOT))));
    }
}
