package com.captaincody.easystorageexpanded.block;

import java.util.ArrayList;
import java.util.List;

import com.captaincody.easystorageexpanded.registry.ModBlocks;
import com.captaincody.easystorageexpanded.storage.OpenStores;
import com.captaincody.easystorageexpanded.storage.ResourceStore;
import com.captaincody.easystorageexpanded.storage.StoreItem;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.ItemResource;

/** 9 crystals, each with a slot beside it for the material that upgrades it. */
public class ExtenderBlockEntity extends BlockEntity {
    public static final int CRYSTALS = 9;
    public static final int MATERIAL_START = CRYSTALS;
    public static final int PARTS = CRYSTALS * 2;

    private final SimpleContainer parts = new SimpleContainer(PARTS) {
        @Override
        public ItemStack removeItem(int slot, int count) {
            ExtenderBlockEntity.this.open.summarize();
            return super.removeItem(slot, count);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ExtenderBlockEntity.this.open.summarize();
            return super.removeItemNoUpdate(slot);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            ExtenderBlockEntity.this.partsChanged();
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return fits(this, slot, stack);
        }
    };
    private final OpenStores open = new OpenStores(this.parts, CRYSTALS);
    private boolean ready;
    /** The tier of each crystal, 0 for an empty socket. The client is told, to draw them in their colours. */
    private final int[] tiers = new int[CRYSTALS];

    public ExtenderBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.EXTENDER_ENTITY.get(), pos, state);
    }

    public SimpleContainer parts() {
        return this.parts;
    }

    /** Crystals go in the crystal slots, and only what a crystal needs next goes in the slot beside it. */
    public static boolean fits(SimpleContainer parts, int slot, ItemStack stack) {
        if (slot < CRYSTALS) {
            return StoreItem.isKind(stack, StoreType.ITEM);
        }
        StoreType.Upgrade next = StoreItem.nextUpgrade(parts.getItem(slot - MATERIAL_START));
        return next != null && stack.is(next.material());
    }

    /** Puts one crystal into the first free socket. */
    public boolean install(ItemStack held) {
        for (int i = 0; i < CRYSTALS; i++) {
            if (this.parts.getItem(i).isEmpty() && fits(this.parts, i, held)) {
                this.parts.setItem(i, held.split(1));
                return true;
            }
        }
        return false;
    }

    /** Puts one crystal into a chosen socket, if that is free. */
    public boolean install(ItemStack held, int slot) {
        if (this.parts.getItem(slot).isEmpty() && fits(this.parts, slot, held)) {
            this.parts.setItem(slot, held.split(1));
            return true;
        }
        return false;
    }

    /** The tier of the crystal in a socket, or 0. Works on the client too. */
    public int tier(int slot) {
        return this.tiers[slot];
    }

    /** The contents of the crystal in a socket, or null. */
    @SuppressWarnings("unchecked")
    public ResourceStore<ItemResource> crystal(int slot) {
        if (!this.ready && this.level instanceof ServerLevel server) {
            this.ready = true;
            this.open.open(server.getServer());
            this.showCrystals(server);
        }
        return (ResourceStore<ItemResource>) this.open.get(slot);
    }

    private void partsChanged() {
        this.setChanged();
        if (this.level instanceof ServerLevel server && this.ready) {
            this.open.open(server.getServer());
            this.showCrystals(server);
            this.tellTerminals(server);
        }
    }

    private void showCrystals(ServerLevel server) {
        BlockState state = this.getBlockState();
        BlockState now = state;
        boolean changed = false;
        for (int i = 0; i < CRYSTALS; i++) {
            int tier = this.parts.getItem(i).getItem() instanceof StoreItem crystal ? crystal.tier() : 0;
            changed |= tier != this.tiers[i];
            this.tiers[i] = tier;
            now = now.setValue(ExtenderBlock.FILLED.get(i), tier > 0);
        }
        if (now != state) {
            server.setBlock(this.worldPosition, now, Block.UPDATE_ALL);
        }
        if (changed) {
            server.sendBlockUpdated(this.worldPosition, state, now, Block.UPDATE_CLIENTS);
        }
    }

    private void tellTerminals(ServerLevel server) {
        for (Direction direction : Direction.values()) {
            BlockPos next = this.worldPosition.relative(direction);
            TerminalBlockEntity terminal = server.isLoaded(next) ? TerminalBlock.find(server, next, server.getBlockState(next)) : null;
            if (terminal != null) {
                terminal.refreshNetwork();
            }
        }
    }

    // ---------------------------------------------------------------- ticking

    void serverTick(ServerLevel level) {
        this.crystal(0);
        for (int i = 0; i < CRYSTALS; i++) {
            if (!this.parts.getItem(MATERIAL_START + i).isEmpty()) {
                this.upgrade(level, i);
            }
        }
        if (level.getGameTime() % 10 == 0 && this.open.summarize()) {
            this.setChanged();
        }
    }

    /** Upgrades a crystal where it sits once its slot holds enough. It uses the crafting recipe, so changes to that count here too. */
    private void upgrade(ServerLevel level, int slot) {
        ItemStack crystal = this.parts.getItem(slot);
        ItemStack material = this.parts.getItem(MATERIAL_START + slot);
        if (crystal.isEmpty() || material.getCount() > 8) {
            return;
        }
        this.open.summarize();
        List<ItemStack> grid = new ArrayList<>();
        grid.add(crystal.copy());
        for (int i = 1; i < 9; i++) {
            grid.add(i <= material.getCount() ? material.copyWithCount(1) : ItemStack.EMPTY);
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        ItemStack result = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
        if (StoreItem.isKind(result, StoreType.ITEM)) {
            this.parts.setItem(MATERIAL_START + slot, ItemStack.EMPTY);
            this.parts.setItem(slot, result);
            level.playSound(null, this.worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    /** Everything drops when the extender is broken. The crystals keep their contents. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level instanceof ServerLevel server) {
            this.crystal(0);
            this.open.summarize();
            this.ready = false;
            Containers.dropContents(server, pos, this.parts);
            this.parts.getItems().replaceAll(stack -> ItemStack.EMPTY);
            this.open.close();
            this.tellTerminals(server);
        }
    }

    // ---------------------------------------------------------------- telling the client

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putIntArray("tiers", this.tiers.clone());
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // ---------------------------------------------------------------- saving

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output.child("parts"), this.parts.getItems());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.ready = false;
        this.parts.getItems().replaceAll(stack -> ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input.childOrEmpty("parts"), this.parts.getItems());
        for (int i = 0; i < CRYSTALS; i++) {
            this.tiers[i] = this.parts.getItem(i).getItem() instanceof StoreItem crystal ? crystal.tier() : 0;
        }
        input.getIntArray("tiers").filter(told -> told.length == CRYSTALS).ifPresent(told -> {
            System.arraycopy(told, 0, this.tiers, 0, CRYSTALS);
            if (this.level != null && this.level.isClientSide()) {
                this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
            }
        });
    }
}
