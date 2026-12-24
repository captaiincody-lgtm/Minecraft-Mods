package com.captaincody.easystorageexpanded.block;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.captaincody.easystorageexpanded.registry.ModBlocks;
import com.captaincody.easystorageexpanded.registry.ModDataComponents;
import com.captaincody.easystorageexpanded.storage.CombinedStore;
import com.captaincody.easystorageexpanded.storage.OpenStores;
import com.captaincody.easystorageexpanded.storage.ResourceStore;
import com.captaincody.easystorageexpanded.storage.Storage;
import com.captaincody.easystorageexpanded.storage.StoreItem;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

/** Holds the crystal and the upgrades, and joins the crystals of touching extenders. What is stored belongs to the crystal and the tanks, not to this block. */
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
            TerminalBlockEntity.this.open.summarize();
            return super.removeItem(slot, count);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            TerminalBlockEntity.this.open.summarize();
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

    /**
     * A crystal that belongs to this terminal: its own at place 0, then those in extenders, 9 to each.
     *
     * @param name given by a player, or empty
     */
    public record Held(ResourceStore<ItemResource> store, int place, String name) {}

    // All of these are only used on the server.
    private final OpenStores open = new OpenStores(this.parts, PARTS);
    private List<Held> crystals = List.of();
    private List<BlockPos> extenders = List.of();
    private Storage<ItemResource> items;
    private ResourceStore<?> fluidTank;
    private ResourceStore<?> gasTank;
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
        this.open.open(server.getServer());
        this.refreshNetwork();
        if (this.tanksChanged()) {
            this.tellPipes(server);
        }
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

    /** Notes which tanks are in, and says whether that is different from before. */
    private boolean tanksChanged() {
        ResourceStore<?> fluid = this.tank(StoreType.FLUID);
        ResourceStore<?> gas = this.tank(StoreType.GAS);
        boolean changed = fluid != this.fluidTank || gas != this.gasTank;
        this.fluidTank = fluid;
        this.gasTank = gas;
        return changed;
    }

    private ResourceStore<?> tank(int kind) {
        for (int i = UPGRADE_START; i < PARTS; i++) {
            ResourceStore<?> store = this.open.get(i);
            if (store != null && store.type().kind() == kind) {
                return store;
            }
        }
        return null;
    }

    private BlockPos otherHalf() {
        return this.worldPosition.relative(TerminalBlock.directionToOtherHalf(this.getBlockState()));
    }

    /**
     * Finds the extenders touching either half and joins their crystals to this terminal's. It runs every tick and whenever
     * a crystal moves, and does nothing more when all is as it was.
     */
    void refreshNetwork() {
        if (!(this.level instanceof ServerLevel server) || !this.ready || !this.getBlockState().hasProperty(TerminalBlock.PART)) {
            return;
        }
        List<BlockPos> touching = new ArrayList<>();
        List<Held> held = new ArrayList<>();
        Set<ResourceStore<?>> seen = new HashSet<>();
        if (this.open.get(CRYSTAL_SLOT) != null) {
            this.hold(held, seen, this.open.get(CRYSTAL_SLOT), 0, this.parts.getItem(CRYSTAL_SLOT));
        }
        for (BlockPos half : List.of(this.worldPosition, this.otherHalf())) {
            for (Direction direction : Direction.values()) {
                BlockPos next = half.relative(direction);
                if (server.isLoaded(next) && !touching.contains(next) && server.getBlockState(next).is(ModBlocks.EXTENDER.get())
                        && server.getBlockEntity(next) instanceof ExtenderBlockEntity extender) {
                    for (int i = 0; i < ExtenderBlockEntity.CRYSTALS; i++) {
                        this.hold(held, seen, extender.crystal(i), 1 + touching.size() * ExtenderBlockEntity.CRYSTALS + i,
                                extender.parts().getItem(i));
                    }
                    touching.add(next);
                }
            }
        }
        if (!held.equals(this.crystals) || !touching.equals(this.extenders)) {
            Set<BlockPos> changed = new HashSet<>(this.extenders);
            changed.addAll(touching);
            this.crystals = List.copyOf(held);
            this.extenders = List.copyOf(touching);
            List<ResourceStore<ItemResource>> stores = held.stream().map(Held::store).toList();
            // A new name or place alone changes nothing for pipes and open screens.
            if (this.items == null || !this.items.stores().equals(stores)) {
                this.items = stores.isEmpty() ? null : new CombinedStore<>(stores);
            }
            changed.forEach(server::invalidateCapabilities);
            this.tellPipes(server);
        }
        this.showState(server);
    }

    @SuppressWarnings("unchecked")
    private void hold(List<Held> held, Set<ResourceStore<?>> seen, ResourceStore<?> store, int place, ItemStack stack) {
        // Copies of one crystal (from creative mode) share their contents, so count them once.
        if (store != null && seen.add(store)) {
            held.add(new Held((ResourceStore<ItemResource>) store, place, StoreItem.customName(stack)));
        }
    }

    /** Pipes hold on to what they found, so tell them to look again. */
    private void tellPipes(ServerLevel server) {
        server.invalidateCapabilities(this.worldPosition);
        server.invalidateCapabilities(this.otherHalf());
        this.extenders.forEach(server::invalidateCapabilities);
    }

    /** Both halves show the crystal, and the screen is on while there is any storage. */
    private void showState(ServerLevel server) {
        int tier = this.parts.getItem(CRYSTAL_SLOT).getItem() instanceof StoreItem crystal ? crystal.tier() : 0;
        boolean on = !this.crystals.isEmpty();
        BlockPos other = this.otherHalf();
        for (BlockPos half : List.of(this.worldPosition, other)) {
            BlockState state = server.getBlockState(half);
            if (state.is(ModBlocks.TERMINAL.get()) && (state.getValue(TerminalBlock.CRYSTAL) != tier || state.getValue(TerminalBlock.LIT) != on)) {
                server.setBlock(half, state.setValue(TerminalBlock.CRYSTAL, tier).setValue(TerminalBlock.LIT, on), Block.UPDATE_ALL);
            }
        }
    }

    // ---------------------------------------------------------------- contents (null without a crystal or tank)

    /** A pipe may ask before the first tick after loading. */
    private void prepare() {
        if (!this.ready && this.level instanceof ServerLevel server) {
            this.ready = true;
            this.open.open(server.getServer());
            this.tanksChanged();
            this.refreshNetwork();
        }
    }

    /** The items in the terminal's crystal and in all touching extenders. */
    public Storage<ItemResource> items() {
        this.prepare();
        return this.items;
    }

    @SuppressWarnings("unchecked")
    public Storage<FluidResource> fluids() {
        this.prepare();
        return (Storage<FluidResource>) this.fluidTank;
    }

    @SuppressWarnings("unchecked")
    public Storage<Resource> gases() {
        this.prepare();
        return (Storage<Resource>) this.gasTank;
    }

    public List<Held> crystals() {
        this.prepare();
        return this.crystals;
    }

    /** Names the crystal or tank with this id, wherever it sits. An empty name takes the old one away. */
    public void rename(UUID id, String name) {
        rename(this.parts, id, name);
        for (BlockPos pos : this.extenders) {
            if (this.level != null && this.level.getBlockEntity(pos) instanceof ExtenderBlockEntity extender) {
                rename(extender.parts(), id, name);
            }
        }
    }

    private static void rename(SimpleContainer parts, UUID id, String name) {
        for (ItemStack stack : parts.getItems()) {
            if (id.equals(stack.get(ModDataComponents.STORE_ID.get()))) {
                StoreItem.rename(stack, name);
                parts.setChanged();
                return;
            }
        }
    }

    /** The name of the tank of this kind, or an empty string. */
    public String tankName(int kind) {
        for (int i = UPGRADE_START; i < PARTS; i++) {
            if (StoreItem.isKind(this.parts.getItem(i), kind)) {
                return StoreItem.customName(this.parts.getItem(i));
            }
        }
        return "";
    }

    public int extenderCount() {
        return this.extenders.size();
    }

    /** Moves as much of the stack as fits into the crystal, shrinking it. Returns how many went in. */
    public int store(ItemStack stack) {
        return store(this.items(), stack);
    }

    /** The same for only some of the crystals. */
    public static int store(Storage<ItemResource> items, ItemStack stack) {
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
        this.prepare();
        this.refreshNetwork();
        for (Map.Entry<Station, CookStation> entry : this.cooking.entrySet()) {
            int installed = count(this.parts, entry.getKey());
            if (installed > 0) {
                entry.getValue().tick(level, this, installed);
            }
        }
        if (level.getGameTime() % 10 == 0 && this.open.summarize()) {
            this.setChanged();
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
            this.prepare();
            this.open.summarize();
            this.ready = false;
            Containers.dropContents(server, pos, this.parts);
            this.parts.getItems().replaceAll(stack -> ItemStack.EMPTY);
            this.open.close();
            this.extenders.forEach(server::invalidateCapabilities);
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
