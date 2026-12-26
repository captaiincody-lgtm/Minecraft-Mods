package com.captaincody.easyenergyexpanded.reactor;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.captaincody.easyenergyexpanded.crystal.CrystalHolderBlockEntity;
import com.captaincody.easyenergyexpanded.registry.ModBlocks;
import com.captaincody.easyenergyexpanded.registry.ModDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * The star, its fuel and its power. It also raises, checks and takes down its casing. Without a finished casing a big star falls back to
 * what a single block at full heat makes, so damage is never worse than that.
 */
public class StarReactorBlockEntity extends BlockEntity {
    /** Loaded reactors, so that casing blocks can find theirs without storing anything. */
    private static final Set<StarReactorBlockEntity> LOADED = ConcurrentHashMap.newKeySet();
    /** A casing takes about this many ticks to build, whatever its size. */
    private static final int BUILD_TICKS = 80;
    private static final int CHECK_EVERY = 20;

    private int heat = 1;
    private int tier = 1;
    private boolean formed;
    private boolean building;
    private boolean outline;
    private int water;
    private long stored;
    private int boostTicks;
    private int boostPercent = 100;
    /** Casing blocks already paid for and not placed yet, by part. */
    private final int[] owed = new int[CasingShape.Part.values().length];

    private final SimpleContainer boosterSlot = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            StarReactorBlockEntity.this.setChanged();
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return StarTier.boost(stack) != null;
        }
    };

    private final Energy energy = new Energy();
    private final Water waterTank = new Water();
    private final ResourceHandler<ItemResource> boosters = VanillaContainerWrapper.of(this.boosterSlot);

    private record Outlet(Direction side, BlockCapabilityCache<EnergyHandler, Direction> target) {}

    private List<Outlet> outlets;
    private int nextOutlet;
    private boolean checkNow = true;
    private boolean lit;
    /** On the client, when the casing was last seen to finish. The star swells up from there. */
    private long formedAt = -1000;
    private long viewedAt = -100;

    public StarReactorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.STAR_REACTOR_ENTITY.get(), pos, state);
        this.lit = state.getValue(StarReactorBlock.LIT);
    }

    // ---------------------------------------------------------------- finding

    /** The reactor at a position, or the one whose finished casing holds it. Null if there is none. */
    public static StarReactorBlockEntity find(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof StarReactorBlockEntity reactor) {
            return reactor;
        }
        for (StarReactorBlockEntity reactor : LOADED) {
            if (reactor.formed && reactor.level == level && !reactor.isRemoved()
                    && reactor.shape().partAt(pos.subtract(reactor.worldPosition)) != null) {
                return reactor;
            }
        }
        return null;
    }

    /** Lets go of a world that was closed. */
    public static void forgetAll() {
        LOADED.clear();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level instanceof ServerLevel) {
            LOADED.add(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        LOADED.remove(this);
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        LOADED.remove(this);
    }

    // ---------------------------------------------------------------- reading

    public int heat() {
        return this.heat;
    }

    public int tier() {
        return this.tier;
    }

    public CasingShape shape() {
        return CasingShape.of(this.tier);
    }

    /** Whether the casing of this tier is finished. Always false for a single block. */
    public boolean isFormed() {
        return this.formed;
    }

    public boolean isBuilding() {
        return this.building;
    }

    public boolean showsOutline() {
        return this.outline;
    }

    public boolean isLit() {
        return this.lit;
    }

    public long formedAt() {
        return this.formedAt;
    }

    public int waterAmount() {
        return this.water;
    }

    public long storedEnergy() {
        return this.stored;
    }

    public int boostTicks() {
        return this.boostTicks;
    }

    public int boostPercent() {
        return this.boostTicks > 0 ? this.boostPercent : 100;
    }

    /** FE per tick before any booster. */
    public long basePower() {
        return StarTier.power(this.heat, this.formed ? this.tier : 1);
    }

    public long power() {
        return this.basePower() * this.boostPercent() / 100;
    }

    public long capacity() {
        return this.basePower() * StarTier.BUFFER_TICKS;
    }

    public EnergyHandler energy() {
        return this.energy;
    }

    public ResourceHandler<FluidResource> water() {
        return this.waterTank;
    }

    public ResourceHandler<ItemResource> boosters() {
        return this.boosters;
    }

    public SimpleContainer boosterSlot() {
        return this.boosterSlot;
    }

    /** The casing the player would build next: this tier's while it is unfinished, or else the next tier's. Null when there is none. */
    public CasingShape nextShape() {
        if (this.tier > 1 && !this.formed) {
            return this.shape();
        }
        return this.heat == StarTier.MAX_HEAT && this.tier < StarTier.MAX_TIER ? CasingShape.of(this.tier + 1) : null;
    }

    /** How many blocks of each part a casing still lacks, as the world is now. */
    private int[] missing(CasingShape shape) {
        int[] missing = new int[this.owed.length];
        for (CasingShape.Spot spot : shape.spots()) {
            BlockState state = this.level.getBlockState(this.worldPosition.offset(spot.offset()));
            boolean old = shape != this.shape() && this.shape().partAt(spot.offset()) != null;
            if (old ? !stays(spot.part(), state) : !spot.part().accepts(state)) {
                missing[spot.part().ordinal()]++;
            }
        }
        return missing;
    }

    /** Whether a block of the old casing can stay where it is. Ports move along to where the next casing has them. */
    private static boolean stays(CasingShape.Part next, BlockState state) {
        return next != null && state.is(next.block());
    }

    /** How many blocks of each part come free when this tier's casing makes way for the next. */
    private int[] reusable(CasingShape next) {
        int[] reused = new int[this.owed.length];
        for (CasingShape.Spot spot : this.shape().spots()) {
            BlockState state = this.level.getBlockState(this.worldPosition.offset(spot.offset()));
            CasingShape.Part is = partOf(state);
            if (is != null && !stays(next.partAt(spot.offset()), state)) {
                reused[is.ordinal()]++;
            }
        }
        return reused;
    }

    /** What a player has to bring for {@link #nextShape}, by part. Works on the client too. */
    public int[] blocksToBring() {
        CasingShape next = this.nextShape();
        int[] bring = this.missing(next);
        int[] reused = next == this.shape() ? new int[bring.length] : this.reusable(next);
        for (int i = 0; i < bring.length; i++) {
            bring[i] = Math.max(0, bring[i] - reused[i] - this.owed[i]);
        }
        return bring;
    }

    // ---------------------------------------------------------------- what the screen's buttons do

    public void open(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new ReactorMenu(id, inventory, this),
                Component.translatable("block.easyenergyexpanded.star_reactor")), this.worldPosition);
    }

    void viewed() {
        if (this.level.getGameTime() - this.viewedAt >= 10) {
            this.viewedAt = this.level.getGameTime();
            this.sync();
        }
    }

    public void toggleOutline() {
        this.outline = !this.outline;
        this.sync();
    }

    /** Looks at the casing again on the next tick. */
    public void checkSoon() {
        this.checkNow = true;
    }

    /** Heats the single block up, or grows the star a whole tier along with its casing. False if something is missing. */
    public boolean grow(Player player) {
        StarTier.Cost cost = StarTier.next(this.heat, this.tier);
        if (!(this.level instanceof ServerLevel server) || cost == null || this.building || this.tier > 1 && !this.formed
                || !player.hasInfiniteMaterials() && count(player.getInventory(), cost) < cost.count()) {
            return false;
        }
        if (this.tier == 1 && this.heat < StarTier.MAX_HEAT) {
            this.pay(player, cost);
            this.heat++;
            server.playSound(null, this.worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.8F, 0.6F + this.heat * 0.15F);
            this.sync();
            return true;
        }
        CasingShape next = CasingShape.of(this.tier + 1);
        if (!obstacles(server, this.worldPosition, next, this.shape(), true).isEmpty()) {
            return false;
        }
        int[] need = this.missing(next);
        int[] reused = this.reusable(next);
        if (!player.hasInfiniteMaterials()) {
            for (CasingShape.Part part : CasingShape.Part.values()) {
                if (need[part.ordinal()] > reused[part.ordinal()] + this.owed[part.ordinal()] + count(player.getInventory(), part)) {
                    return false;
                }
            }
        }
        this.pay(player, cost);
        this.takeDown(server, next);
        for (CasingShape.Part part : CasingShape.Part.values()) {
            int i = part.ordinal();
            this.owed[i] += reused[i];
            this.collect(player, part, need[i] - this.owed[i]);
            // Give back what the bigger casing has no use for.
            give(player, part, this.owed[i] - need[i]);
            this.owed[i] = need[i];
        }
        this.tier++;
        this.outline = false;
        this.startBuilding(server);
        return true;
    }

    /** Raises or repairs this tier's casing with whatever blocks the player has. */
    public boolean build(Player player) {
        if (!(this.level instanceof ServerLevel server) || this.tier == 1 || this.formed || this.building) {
            return false;
        }
        int[] need = this.missing(this.shape());
        int total = 0;
        for (CasingShape.Part part : CasingShape.Part.values()) {
            this.collect(player, part, need[part.ordinal()] - this.owed[part.ordinal()]);
            total += this.owed[part.ordinal()];
        }
        if (total == 0) {
            return false;
        }
        this.outline = false;
        this.startBuilding(server);
        return true;
    }

    /** Takes the casing down and gives its blocks to the player. The star keeps its tier. */
    public boolean packUp(Player player) {
        if (!(this.level instanceof ServerLevel server) || this.tier == 1 || this.building) {
            return false;
        }
        int[] found = new int[this.owed.length];
        for (CasingShape.Spot spot : this.shape().spots()) {
            BlockState state = server.getBlockState(this.worldPosition.offset(spot.offset()));
            if (spot.part().accepts(state)) {
                found[partOf(state).ordinal()]++;
            }
        }
        this.takeDown(server, null);
        for (CasingShape.Part part : CasingShape.Part.values()) {
            give(player, part, found[part.ordinal()] + this.owed[part.ordinal()]);
            this.owed[part.ordinal()] = 0;
        }
        server.playSound(null, this.worldPosition, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 1.0F);
        this.sync();
        return true;
    }

    private void startBuilding(ServerLevel server) {
        this.building = true;
        server.playSound(null, this.worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 2.0F, 0.7F);
        this.sync();
    }

    private static CasingShape.Part partOf(BlockState state) {
        for (CasingShape.Part part : CasingShape.Part.values()) {
            if (state.is(part.block())) {
                return part;
            }
        }
        return null;
    }

    /** Removes this tier's casing, except for blocks that already fit the next one. */
    private void takeDown(ServerLevel server, CasingShape next) {
        this.setFormed(server, false);
        for (CasingShape.Spot spot : this.shape().spots()) {
            BlockPos at = this.worldPosition.offset(spot.offset());
            BlockState state = server.getBlockState(at);
            boolean ours = next != null ? partOf(state) != null : spot.part().accepts(state);
            if (ours && !stays(next == null ? null : next.partAt(spot.offset()), state)) {
                server.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    /**
     * Blocks in the way of a casing. Anything that grass could be replaced by is fine, and so is the casing that is already there. The
     * inside only has to be clear when a star first moves in.
     */
    public static List<BlockPos> obstacles(Level level, BlockPos reactor, CasingShape shape, CasingShape old, boolean inside) {
        List<BlockPos> found = new ArrayList<>();
        for (CasingShape.Spot spot : shape.spots()) {
            check(level, reactor, spot.offset(), spot.part(), old, found);
        }
        if (inside) {
            for (BlockPos offset : shape.inside()) {
                check(level, reactor, offset, null, old, found);
            }
        }
        return found;
    }

    private static void check(Level level, BlockPos reactor, BlockPos offset, CasingShape.Part part, CasingShape old, List<BlockPos> found) {
        BlockPos at = reactor.offset(offset);
        if (level.isOutsideBuildHeight(at) || !level.isLoaded(at)) {
            found.add(at);
            return;
        }
        BlockState state = level.getBlockState(at);
        if (state.canBeReplaced() || part != null && part.accepts(state)) {
            return;
        }
        if (old != null && old.partAt(offset) != null && partOf(state) != null) {
            return;
        }
        found.add(at);
    }

    public static int count(Inventory inventory, StarTier.Cost cost) {
        int count = 0;
        for (ItemStack stack : inventory.getNonEquipmentItems()) {
            count += stack.is(cost.material()) ? stack.getCount() : 0;
        }
        return count;
    }

    public static int count(Inventory inventory, CasingShape.Part part) {
        int count = 0;
        for (ItemStack stack : inventory.getNonEquipmentItems()) {
            count += stack.is(part.block().asItem()) ? stack.getCount() : 0;
        }
        return count;
    }

    private void pay(Player player, StarTier.Cost cost) {
        if (!player.hasInfiniteMaterials()) {
            player.getInventory().clearOrCountMatchingItems(stack -> stack.is(cost.material()), cost.count(), player.inventoryMenu.getCraftSlots());
        }
    }

    /** Takes up to so many blocks from the player and puts them aside for building. */
    private void collect(Player player, CasingShape.Part part, int wanted) {
        if (wanted <= 0) {
            return;
        }
        if (player.hasInfiniteMaterials()) {
            this.owed[part.ordinal()] += wanted;
            return;
        }
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.is(part.block().asItem())) {
                int take = Math.min(wanted, stack.getCount());
                stack.shrink(take);
                this.owed[part.ordinal()] += take;
                wanted -= take;
            }
        }
        player.getInventory().setChanged();
    }

    private static void give(Player player, CasingShape.Part part, int count) {
        while (count > 0) {
            int size = Math.min(64, count);
            player.getInventory().placeItemBackInInventory(new ItemStack(part.block(), size));
            count -= size;
        }
    }

    // ---------------------------------------------------------------- ticking

    void serverTick(ServerLevel level) {
        if (this.building) {
            this.buildSome(level);
        } else if (this.checkNow || (level.getGameTime() + this.worldPosition.asLong()) % CHECK_EVERY == 0) {
            this.check(level);
        }
        boolean burning = this.burn();
        if (burning != this.lit) {
            this.lit = burning;
            level.setBlock(this.worldPosition, this.getBlockState().setValue(StarReactorBlock.LIT, burning), Block.UPDATE_ALL);
            this.sync();
        }
        if (this.stored > 0) {
            this.push(level);
        }
    }

    /** Makes a tick of power, if there is water and room for it. */
    private boolean burn() {
        if (this.water <= 0) {
            return false;
        }
        // While it is full it rests, and uses nothing.
        long room = this.capacity() - this.stored;
        if (room <= 0) {
            return this.lit;
        }
        if (this.boostTicks > 0) {
            this.boostTicks--;
        }
        if (this.boostTicks <= 0) {
            ItemStack stack = this.boosterSlot.getItem(0);
            StarTier.Boost boost = StarTier.boost(stack);
            if (boost != null) {
                this.boostTicks = boost.ticks();
                this.boostPercent = boost.percent();
                this.boosterSlot.removeItem(0, 1);
            }
        }
        this.stored += Math.min(room, this.power());
        if (this.level.getGameTime() % StarTier.TICKS_PER_MILLIBUCKET == 0) {
            this.water--;
        }
        this.setChanged();
        return true;
    }

    private void push(ServerLevel level) {
        if (this.outlets == null) {
            this.outlets = this.findOutlets(level);
        }
        int count = this.outlets.size();
        if (count == 0) {
            return;
        }
        // Start at a different one each tick, so that they all get a share when there isn't enough.
        this.nextOutlet = (this.nextOutlet + 1) % count;
        for (int i = 0; i < count && this.stored > 0; i++) {
            Outlet outlet = this.outlets.get((this.nextOutlet + i) % count);
            // Holders only take power through their top and sides, but one standing on a reactor should just work.
            EnergyHandler target = outlet.side() == Direction.DOWN
                    && level.getBlockEntity(outlet.target().pos()) instanceof CrystalHolderBlockEntity holder ? holder.energy(null)
                            : outlet.target().getCapability();
            if (target == null || target instanceof Energy) {
                continue;
            }
            try (Transaction transaction = Transaction.openRoot()) {
                int moved = target.insert((int) Math.min(Integer.MAX_VALUE, this.stored), transaction);
                if (moved > 0) {
                    this.energy.updateSnapshots(transaction);
                    this.stored -= moved;
                    transaction.commit();
                }
            }
        }
    }

    /** Every block face that touches the reactor or one of its ports from outside. */
    private List<Outlet> findOutlets(ServerLevel level) {
        List<Outlet> found = new ArrayList<>();
        List<BlockPos> from = new ArrayList<>(List.of(this.worldPosition));
        from.addAll(this.ports(level));
        for (BlockPos port : from) {
            for (Direction direction : Direction.values()) {
                BlockPos next = port.relative(direction);
                if (!this.formed || this.shape().partAt(next.subtract(this.worldPosition)) == null && !next.equals(this.worldPosition)) {
                    found.add(new Outlet(direction.getOpposite(),
                            BlockCapabilityCache.create(Capabilities.Energy.BLOCK, level, next, direction.getOpposite())));
                }
            }
        }
        return found;
    }

    private List<BlockPos> ports(ServerLevel level) {
        List<BlockPos> ports = new ArrayList<>();
        if (this.formed) {
            for (CasingShape.Spot spot : this.shape().spots()) {
                BlockPos at = this.worldPosition.offset(spot.offset());
                if (spot.part() != CasingShape.Part.GLASS && level.getBlockState(at).is(ModBlocks.STAR_PORT.get())) {
                    ports.add(at);
                }
            }
        }
        return ports;
    }

    /** Sees whether the casing is complete, and drinks from water that touches the reactor or a port. */
    private void check(ServerLevel level) {
        boolean complete = this.tier > 1;
        if (complete) {
            for (CasingShape.Spot spot : this.shape().spots()) {
                BlockPos at = this.worldPosition.offset(spot.offset());
                if (!level.isLoaded(at)) {
                    // Part of it is in a chunk that isn't loaded. Leave things as they were.
                    return;
                }
                if (!spot.part().accepts(level.getBlockState(at))) {
                    complete = false;
                    break;
                }
            }
        }
        if (complete != this.formed) {
            this.setFormed(level, complete);
            level.playSound(null, this.worldPosition, complete ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE,
                    SoundSource.BLOCKS, 1.0F + this.tier * 0.4F, 1.3F - this.tier * 0.1F);
            this.sync();
        } else if (this.checkNow) {
            this.portsChanged(level);
        }
        this.checkNow = false;
        if (this.water <= StarTier.WATER_CAPACITY - 1000 && this.touchesWater(level)) {
            this.water = StarTier.WATER_CAPACITY;
            this.setChanged();
        }
    }

    private boolean touchesWater(ServerLevel level) {
        List<BlockPos> from = new ArrayList<>(List.of(this.worldPosition));
        from.addAll(this.ports(level));
        for (BlockPos port : from) {
            for (Direction direction : Direction.values()) {
                FluidState fluid = level.getFluidState(port.relative(direction));
                if (fluid.isSource() && fluid.is(FluidTags.WATER)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void setFormed(ServerLevel level, boolean now) {
        this.formed = now;
        for (CasingShape.Spot spot : this.shape().spots()) {
            BlockPos at = this.worldPosition.offset(spot.offset());
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof CasingBlock && state.getValue(CasingBlock.FORMED) != now) {
                level.setBlock(at, state.setValue(CasingBlock.FORMED, now), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        this.stored = Math.min(this.stored, this.capacity());
        this.portsChanged(level);
        this.setChanged();
    }

    /** Lets cables and pipes see ports that appeared or went away. */
    private void portsChanged(ServerLevel level) {
        this.outlets = null;
        for (CasingShape.Spot spot : this.shape().spots()) {
            BlockPos at = this.worldPosition.offset(spot.offset());
            if (spot.part() != CasingShape.Part.GLASS) {
                level.invalidateCapabilities(at);
            }
        }
    }

    private void buildSome(ServerLevel level) {
        List<CasingShape.Spot> spots = this.shape().spots();
        int left = Math.max(1, spots.size() / BUILD_TICKS);
        for (BlockPos offset : this.shape().inside()) {
            BlockPos at = this.worldPosition.offset(offset);
            BlockState state = level.isLoaded(at) ? level.getBlockState(at) : Blocks.AIR.defaultBlockState();
            // Clears out grass, snow and water.
            if (!state.isAir() && state.canBeReplaced()) {
                level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        for (CasingShape.Spot spot : spots) {
            BlockPos at = this.worldPosition.offset(spot.offset());
            if (this.owed[spot.part().ordinal()] <= 0 || !level.isLoaded(at)) {
                continue;
            }
            BlockState state = level.getBlockState(at);
            if (spot.part().accepts(state) || !state.canBeReplaced()) {
                continue;
            }
            if (left-- <= 0) {
                this.setChanged();
                return;
            }
            level.setBlock(at, spot.part().block().defaultBlockState(), Block.UPDATE_ALL);
            this.owed[spot.part().ordinal()]--;
            if (left == 0) {
                level.playSound(null, at, spot.part() == CasingShape.Part.GLASS ? SoundEvents.GLASS_PLACE : SoundEvents.COPPER_PLACE,
                        SoundSource.BLOCKS, 0.8F, 0.6F + 0.8F * spot.offset().getY() / this.shape().size());
            }
        }
        this.building = false;
        this.checkNow = true;
        this.sync();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level instanceof ServerLevel server) {
            Containers.dropContents(server, pos, this.boosterSlot);
            this.boosterSlot.clearContent();
            for (CasingShape.Part part : CasingShape.Part.values()) {
                for (int left = this.owed[part.ordinal()]; left > 0; left -= 64) {
                    Containers.dropItemStack(server, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(part.block(), Math.min(64, left)));
                }
                this.owed[part.ordinal()] = 0;
            }
            this.setFormed(server, false);
        }
    }

    // ---------------------------------------------------------------- power and water for other blocks

    /** Power only comes out. */
    private final class Energy extends SnapshotJournal<Long> implements EnergyHandler {
        @Override
        public long getAmountAsLong() {
            return StarReactorBlockEntity.this.stored;
        }

        @Override
        public long getCapacityAsLong() {
            return StarReactorBlockEntity.this.capacity();
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            return 0;
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            int moved = (int) Math.min(amount, StarReactorBlockEntity.this.stored);
            if (moved > 0) {
                this.updateSnapshots(transaction);
                StarReactorBlockEntity.this.stored -= moved;
            }
            return moved;
        }

        @Override
        protected Long createSnapshot() {
            return StarReactorBlockEntity.this.stored;
        }

        @Override
        protected void revertToSnapshot(Long snapshot) {
            StarReactorBlockEntity.this.stored = snapshot;
        }

        @Override
        protected void onRootCommit(Long original) {
            StarReactorBlockEntity.this.setChanged();
        }
    }

    /** Water only goes in. */
    private final class Water extends SnapshotJournal<Integer> implements ResourceHandler<FluidResource> {
        @Override
        public int size() {
            return 1;
        }

        @Override
        public FluidResource getResource(int index) {
            return StarReactorBlockEntity.this.water > 0 ? FluidResource.of(Fluids.WATER) : FluidResource.EMPTY;
        }

        @Override
        public long getAmountAsLong(int index) {
            return StarReactorBlockEntity.this.water;
        }

        @Override
        public long getCapacityAsLong(int index, FluidResource resource) {
            return StarTier.WATER_CAPACITY;
        }

        @Override
        public boolean isValid(int index, FluidResource resource) {
            return resource.getFluid() == Fluids.WATER;
        }

        @Override
        public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
            int moved = this.isValid(index, resource) ? Math.min(amount, StarTier.WATER_CAPACITY - StarReactorBlockEntity.this.water) : 0;
            if (moved > 0) {
                this.updateSnapshots(transaction);
                StarReactorBlockEntity.this.water += moved;
            }
            return Math.max(0, moved);
        }

        @Override
        public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
            return 0;
        }

        @Override
        protected Integer createSnapshot() {
            return StarReactorBlockEntity.this.water;
        }

        @Override
        protected void revertToSnapshot(Integer snapshot) {
            StarReactorBlockEntity.this.water = snapshot;
        }

        @Override
        protected void onRootCommit(Integer original) {
            StarReactorBlockEntity.this.setChanged();
        }
    }

    // ---------------------------------------------------------------- saving and sending

    private void sync() {
        this.setChanged();
        if (this.level instanceof ServerLevel server) {
            server.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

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
        output.putInt("heat", this.heat);
        output.putInt("tier", this.tier);
        output.putBoolean("formed", this.formed);
        output.putBoolean("building", this.building);
        output.putBoolean("outline", this.outline);
        output.putBoolean("lit", this.lit);
        output.putInt("water", this.water);
        output.putLong("energy", this.stored);
        output.putInt("boost_ticks", this.boostTicks);
        output.putInt("boost_percent", this.boostPercent);
        output.putIntArray("owed", this.owed.clone());
        output.store("booster", ItemStack.OPTIONAL_CODEC, this.boosterSlot.getItem(0));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.heat = Math.clamp(input.getIntOr("heat", 1), 1, StarTier.MAX_HEAT);
        this.tier = Math.clamp(input.getIntOr("tier", 1), 1, StarTier.MAX_TIER);
        boolean wasFormed = this.formed;
        this.formed = input.getBooleanOr("formed", false);
        if (this.formed && !wasFormed && this.level != null && this.level.isClientSide()) {
            this.formedAt = this.level.getGameTime();
        }
        this.building = input.getBooleanOr("building", false);
        this.outline = input.getBooleanOr("outline", false);
        this.lit = input.getBooleanOr("lit", false);
        this.water = input.getIntOr("water", 0);
        this.stored = input.getLongOr("energy", 0);
        this.boostTicks = input.getIntOr("boost_ticks", 0);
        this.boostPercent = input.getIntOr("boost_percent", 100);
        int[] saved = input.getIntArray("owed").orElse(new int[0]);
        System.arraycopy(saved, 0, this.owed, 0, Math.min(saved.length, this.owed.length));
        this.boosterSlot.getItems().set(0, input.read("booster", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        ModDataComponents.Star star = components.get(ModDataComponents.STAR.get());
        if (star != null) {
            this.heat = Math.clamp(star.heat(), 1, StarTier.MAX_HEAT);
            this.tier = Math.clamp(star.tier(), 1, StarTier.MAX_TIER);
        }
    }

    /** A new reactor has nothing to remember, so it stacks with other new ones. */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (this.heat > 1 || this.tier > 1) {
            components.set(ModDataComponents.STAR.get(), new ModDataComponents.Star(this.heat, this.tier));
        }
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard("heat");
        output.discard("tier");
    }
}
