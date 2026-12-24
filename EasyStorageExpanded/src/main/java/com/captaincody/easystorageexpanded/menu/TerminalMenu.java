package com.captaincody.easystorageexpanded.menu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.captaincody.easystorageexpanded.block.CookStation;
import com.captaincody.easystorageexpanded.block.Station;
import com.captaincody.easystorageexpanded.block.TerminalBlockEntity;
import com.captaincody.easystorageexpanded.net.ModNetwork;
import com.captaincody.easystorageexpanded.registry.ModMenus;
import com.captaincody.easystorageexpanded.storage.CombinedStore;
import com.captaincody.easystorageexpanded.storage.GasSupport;
import com.captaincody.easystorageexpanded.storage.ResourceStore;
import com.captaincody.easystorageexpanded.storage.Storage;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;

/**
 * The terminal's screen on the server, and its mirror on the client.
 *
 * <p>The stored items are not slots: the server sends the list, and the client sends clicks on it. Everything else is a
 * normal slot. The slots of a station only work while that station is installed and showing.
 *
 * <pre>
 * Slot indexes
 *   0      crystal
 *   1-8    upgrades
 *   9-17   crafting grid
 *   18     crafting result
 *   19-27  input, fuel and output of the furnace, blast furnace and smoker
 *   28-54  player inventory
 *   55-63  hotbar
 * </pre>
 */
public class TerminalMenu extends AbstractContainerMenu {
    public static final int GRID_START = TerminalBlockEntity.PARTS;
    public static final int RESULT = GRID_START + 9;
    public static final int COOK_START = RESULT + 1;
    public static final int INVENTORY_START = COOK_START + 9;
    public static final int INVENTORY_END = INVENTORY_START + 36;

    /** Button ids: 0-5 show a station, this one empties the crafting grid. */
    public static final int BUTTON_CLEAR_GRID = 10;

    // Layout, in pixels from the panel's top-left corner.
    public static final int WIDTH = 302;
    public static final int HEIGHT = 228;
    public static final int COLUMNS = 9;
    public static final int ROWS = 6;
    public static final int STORAGE_X = 9;
    public static final int STORAGE_Y = 23;
    public static final int INVENTORY_Y = 146;
    public static final int SIDE_X = 190;
    public static final int STATION_Y = 40;
    public static final int PARTS_Y = 148;

    private static final int LINES_PER_MESSAGE = 200;
    private static final int CHOSEN = 3;

    private final Player player;
    /** Null on the client. */
    private final TerminalBlockEntity terminal;
    private final SimpleContainer parts;
    private final TransientCraftingContainer grid = new TransientCraftingContainer(this, 3, 3);
    private final ResultContainer result = new ResultContainer();
    private final ContainerData cookData;

    private Station station;
    private RecipeHolder<CraftingRecipe> lastRecipe;
    private boolean gridBusy;
    /** How many more items this shift-click may craft. */
    private int craftBudget;
    private final List<Tracker> trackers = new ArrayList<>();
    private int ticks;
    private List<DriveStats.Drive> sentDrives;
    /** The crystal or tank that the Crystal Drive screen shows. */
    private int inspected = DriveStats.NONE;
    private boolean inspectedChanged;

    /** The crystals the player wants to see, out of all. Empty for all of them. Kept on both sides. */
    private Set<UUID> chosen = Set.of();
    /** Server: the chosen crystals together. Only made again when they change. */
    private Storage<ItemResource> chosenItems;

    /** The client's copy of what is stored, by kind. The last one holds the items of the chosen crystals. */
    private final List<Map<Resource, Long>> shown = List.of(new HashMap<>(), new LinkedHashMap<>(), new LinkedHashMap<>(), new HashMap<>());
    private final Map<Resource, Long> added = new HashMap<>();
    private int shownVersion;
    private int kindsVersion;
    private List<DriveStats.Drive> drives = List.of();
    private ModNetwork.Detail detail;

    public TerminalMenu(int containerId, Inventory inventory, TerminalBlockEntity terminal) {
        super(ModMenus.TERMINAL.get(), containerId);
        this.player = inventory.player;
        this.terminal = terminal;
        this.parts = terminal != null ? terminal.parts() : new SimpleContainer(TerminalBlockEntity.PARTS);

        this.addSlot(new PartSlot(0, SIDE_X + 6, PARTS_Y + 9));
        for (int i = 0; i < TerminalBlockEntity.UPGRADES; i++) {
            this.addSlot(new PartSlot(TerminalBlockEntity.UPGRADE_START + i, SIDE_X + 32 + i % 4 * 18, PARTS_Y + i / 4 * 18));
        }
        for (int i = 0; i < 9; i++) {
            this.addSlot(new StationSlot(Station.CRAFTING, this.grid, i, SIDE_X + 5 + i % 3 * 18, STATION_Y + 14 + i / 3 * 18));
        }
        this.addSlot(new CraftResultSlot(SIDE_X + 81, STATION_Y + 32));
        for (Station cook : Station.values()) {
            if (cook.cooks()) {
                Container items = terminal != null ? terminal.cooking(cook).items() : new SimpleContainer(3);
                this.addSlot(new StationSlot(cook, items, CookStation.INPUT, SIDE_X + 14, STATION_Y + 14));
                this.addSlot(new StationSlot(cook, items, CookStation.FUEL, SIDE_X + 14, STATION_Y + 50) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return CookStation.burnTime(cook, stack, TerminalMenu.this.player.level()) > 0;
                    }
                });
                this.addSlot(new StationSlot(cook, items, CookStation.OUTPUT, SIDE_X + 74, STATION_Y + 32) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }
                });
            }
        }
        this.addStandardInventorySlots(inventory, STORAGE_X, INVENTORY_Y);

        this.cookData = terminal == null ? new SimpleContainerData(6) : new ContainerData() {
            @Override
            public int get(int index) {
                CookStation cook = terminal.cooking(Station.values()[Station.FURNACE.ordinal() + index / 2]);
                return index % 2 == 0 ? cook.progressPercent() : cook.litPercent();
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return 6;
            }
        };
        this.addDataSlots(this.cookData);

        if (terminal != null) {
            this.trackers.add(new Tracker(StoreType.ITEM, false));
            this.trackers.add(new Tracker(StoreType.ITEM, true));
            this.trackers.add(new Tracker(StoreType.FLUID, false));
            if (GasSupport.type() != null) {
                this.trackers.add(new Tracker(StoreType.GAS, false));
            }
            if (inventory.player instanceof ServerPlayer serverPlayer) {
                terminal.giveExperience(serverPlayer);
            }
        }
    }

    // ---------------------------------------------------------------- stations

    public boolean isInstalled(Station which) {
        return TerminalBlockEntity.count(this.parts, which) > 0;
    }

    /** The station showing on the right, or null when none is installed. */
    public Station station() {
        if (this.station == null || !this.isInstalled(this.station)) {
            for (Station candidate : Station.values()) {
                if (this.isInstalled(candidate)) {
                    return candidate;
                }
            }
            return null;
        }
        return this.station;
    }

    public void setStation(Station station) {
        this.station = station;
    }

    public SimpleContainer parts() {
        return this.parts;
    }

    public int cookProgress(Station cook) {
        return this.cookData.get((cook.ordinal() - Station.FURNACE.ordinal()) * 2);
    }

    public int cookFlame(Station cook) {
        return this.cookData.get((cook.ordinal() - Station.FURNACE.ordinal()) * 2 + 1);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id < Station.values().length) {
            this.setStation(Station.values()[id]);
            return true;
        }
        if (id == BUTTON_CLEAR_GRID) {
            if (this.terminal != null) {
                this.emptyGrid();
            }
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- crafting

    @Override
    public void slotsChanged(Container container) {
        if (container == this.grid && !this.gridBusy) {
            this.updateResult();
        }
        super.slotsChanged(container);
    }

    private void updateResult() {
        if (!(this.player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        ServerLevel level = serverPlayer.level();
        CraftingInput input = this.grid.asCraftInput();
        ItemStack made = ItemStack.EMPTY;
        if (!input.isEmpty()) {
            Optional<RecipeHolder<CraftingRecipe>> found =
                    level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level, this.lastRecipe);
            if (found.isPresent() && this.result.setRecipeUsed(serverPlayer, found.get())) {
                this.lastRecipe = found.get();
                made = found.get().value().assemble(input);
            }
        }
        this.result.setItem(0, made);
    }

    /** Runs a change to several grid slots, then looks up the recipe once instead of after every slot. */
    private void changeGrid(Runnable change) {
        boolean outer = !this.gridBusy;
        this.gridBusy = true;
        try {
            change.run();
        } finally {
            if (outer) {
                this.gridBusy = false;
                this.updateResult();
            }
        }
    }

    private void emptyGrid() {
        this.changeGrid(() -> {
            for (int i = 0; i < 9; i++) {
                this.giveBack(this.grid.removeItemNoUpdate(i));
            }
        });
    }

    /** Into the crystal, or else to the player, or else on the ground. */
    private void giveBack(ItemStack stack) {
        if (!stack.isEmpty()) {
            this.terminal.store(stack);
            if (!stack.isEmpty()) {
                this.player.getInventory().placeItemBackInInventory(stack);
            }
        }
    }

    /** Lays out a recipe, taking the ingredients from the crystal first and then from the player. */
    public void fillGrid(ServerPlayer player, Identifier recipeId) {
        Optional<RecipeHolder<?>> found = player.level().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, recipeId));
        if (!this.isInstalled(Station.CRAFTING) || found.isEmpty() || !(found.get().value() instanceof CraftingRecipe recipe)) {
            return;
        }
        this.setStation(Station.CRAFTING);
        this.changeGrid(() -> {
            this.emptyGrid();
            PlacementInfo placement = recipe.placementInfo();
            int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
            for (int i = 0; i < placement.slotsToIngredientIndex().size(); i++) {
                int ingredient = placement.slotsToIngredientIndex().getInt(i);
                int slot = i / width * 3 + i % width;
                if (ingredient >= 0 && slot < 9) {
                    this.grid.setItem(slot, this.takeIngredient(placement.ingredients().get(ingredient)));
                }
            }
        });
    }

    private ItemStack takeIngredient(Ingredient ingredient) {
        Storage<ItemResource> items = this.terminal.items();
        if (items != null) {
            // Use what there is the most of.
            ItemResource[] best = {ItemResource.EMPTY};
            long[] most = {0};
            items.forEach((resource, amount) -> {
                if (amount > most[0] && ingredient.test(resource.toStack())) {
                    best[0] = resource;
                    most[0] = amount;
                }
            });
            if (most[0] > 0 && items.extractNow(best[0], 1) == 1) {
                return best[0].toStack();
            }
        }
        for (ItemStack stack : this.player.getInventory().getNonEquipmentItems()) {
            if (!stack.isEmpty() && ingredient.test(stack)) {
                return stack.split(1);
            }
        }
        return ItemStack.EMPTY;
    }

    /** Taking the result uses up the grid, then refills it from the crystal so you can keep crafting. */
    private final class CraftResultSlot extends ResultSlot {
        CraftResultSlot(int x, int y) {
            super(TerminalMenu.this.player, TerminalMenu.this.grid, TerminalMenu.this.result, 0, x, y);
        }

        @Override
        public boolean isActive() {
            return TerminalMenu.this.station() == Station.CRAFTING;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            if (TerminalMenu.this.terminal == null) {
                super.onTake(player, stack);
                return;
            }
            TerminalMenu.this.changeGrid(() -> {
                List<ItemStack> before = TerminalMenu.this.grid.getItems().stream().map(ItemStack::copy).toList();
                super.onTake(player, stack);
                Storage<ItemResource> items = TerminalMenu.this.terminal.items();
                for (int i = 0; i < 9 && items != null; i++) {
                    ItemStack used = before.get(i);
                    if (!used.isEmpty() && TerminalMenu.this.grid.getItem(i).isEmpty() && items.extractNow(ItemResource.of(used), 1) == 1) {
                        TerminalMenu.this.grid.setItem(i, used.copyWithCount(1));
                    }
                }
            });
        }
    }

    // ---------------------------------------------------------------- slots

    private final class PartSlot extends Slot {
        PartSlot(int index, int x, int y) {
            super(TerminalMenu.this.parts, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return TerminalBlockEntity.fits(TerminalMenu.this.parts, this.getContainerSlot(), stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    private class StationSlot extends Slot {
        private final Station owner;

        StationSlot(Station owner, Container container, int index, int x, int y) {
            super(container, index, x, y);
            this.owner = owner;
        }

        @Override
        public boolean isActive() {
            return TerminalMenu.this.station() == this.owner;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return this.isActive();
        }

        @Override
        public boolean mayPickup(Player player) {
            return this.isActive();
        }
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != this.result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput input, Player player) {
        // A shift-click on the result crafts up to one stack, not everything the crystal could make.
        this.craftBudget = this.result.getItem(0).getMaxStackSize();
        super.clicked(slotId, button, input, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        // The server decides; the client is told what moved.
        if (this.terminal == null || !slot.hasItem() || !slot.isActive() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (index == RESULT) {
            if (this.craftBudget < before.getCount() || !this.hasRoom(before)) {
                return ItemStack.EMPTY;
            }
            this.craftBudget -= before.getCount();
            this.moveItemStackTo(stack, INVENTORY_START, INVENTORY_END, true);
            slot.onQuickCraft(stack, before);
            slot.onTake(player, before);
            return before;
        }
        if (index < TerminalBlockEntity.PARTS) {
            ItemStack part = slot.remove(1);
            slot.setChanged();
            player.getInventory().placeItemBackInInventory(part);
            return ItemStack.EMPTY;
        }
        if (index < INVENTORY_START) {
            // Grid and furnace slots: into the crystal, or else to the player.
            if (this.terminal.store(stack) == 0) {
                this.moveItemStackTo(stack, INVENTORY_START, INVENTORY_END, false);
            }
        } else {
            // From the player: a crystal or tank goes to its own slot if that is free, everything else is stored.
            boolean ownSlot = stack.getItem() instanceof com.captaincody.easystorageexpanded.storage.StoreItem && this.terminal.install(stack);
            if (!ownSlot) {
                TerminalBlockEntity.store(this.visibleItems(), stack);
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY, before);
        } else {
            slot.setChanged();
        }
        return ItemStack.EMPTY;
    }

    private boolean hasRoom(ItemStack stack) {
        int room = 0;
        for (int i = INVENTORY_START; i < INVENTORY_END; i++) {
            ItemStack there = this.slots.get(i).getItem();
            if (there.isEmpty()) {
                return true;
            }
            if (ItemStack.isSameItemSameComponents(there, stack)) {
                room += there.getMaxStackSize() - there.getCount();
            }
        }
        return room >= stack.getCount();
    }

    // ---------------------------------------------------------------- choosing and naming crystals

    /** Server: show only these crystals, and put what the player stores by hand into them. */
    public void choose(List<UUID> crystals) {
        this.chosen = Set.copyOf(crystals);
    }

    public void rename(UUID id, String name) {
        this.terminal.rename(id, name);
        this.inspectedChanged = true;
    }

    /** Server: the chosen crystals that are still here, or null when all are shown. */
    private Storage<ItemResource> chosenItems() {
        List<ResourceStore<ItemResource>> stores = this.chosen.isEmpty() ? List.of() : this.terminal.crystals().stream()
                .map(TerminalBlockEntity.Held::store).filter(store -> this.chosen.contains(store.id())).toList();
        if (stores.isEmpty()) {
            this.chosenItems = null;
        } else if (this.chosenItems == null || !this.chosenItems.stores().equals(stores)) {
            this.chosenItems = new CombinedStore<>(stores);
        }
        return this.chosenItems;
    }

    /** Server: the items the player sees. */
    private Storage<ItemResource> visibleItems() {
        Storage<ItemResource> some = this.chosenItems();
        return some != null ? some : this.terminal.items();
    }

    // ---------------------------------------------------------------- clicks on the stored items

    public void click(ServerPlayer player, ModNetwork.Click click) {
        if (click.kind() == StoreType.ITEM) {
            Storage<ItemResource> items = this.visibleItems();
            if (items != null && click.resource() instanceof ItemResource resource) {
                this.clickItem(player, items, click.action(), resource);
            }
        } else if (click.kind() == StoreType.FLUID) {
            this.clickTank(player, this.terminal.fluids(), ItemAccess.forPlayerCursor(player, this).getCapability(Capabilities.Fluid.ITEM), click.resource());
        } else {
            this.clickTank(player, this.terminal.gases(), ItemAccess.forPlayerCursor(player, this).getCapability(GasSupport.ITEM), click.resource());
        }
    }

    private void clickItem(ServerPlayer player, Storage<ItemResource> items, ModNetwork.Action action, ItemResource resource) {
        ItemStack carried = this.getCarried();
        switch (action) {
            case PUT_ALL -> {
                TerminalBlockEntity.store(items, carried);
                this.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
            }
            case PUT_ONE -> {
                if (!carried.isEmpty() && items.insertNow(ItemResource.of(carried), 1) == 1) {
                    carried.shrink(1);
                    this.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
                }
            }
            case TAKE_STACK, TAKE_HALF -> {
                if (carried.isEmpty() && !resource.isEmpty()) {
                    int count = (int) Math.min(items.amountOf(resource), resource.getMaxStackSize());
                    count = items.extractNow(resource, action == ModNetwork.Action.TAKE_HALF ? (count + 1) / 2 : count);
                    this.setCarried(count > 0 ? resource.toStack(count) : ItemStack.EMPTY);
                }
            }
            case QUICK_MOVE -> {
                int count = resource.isEmpty() ? 0 : items.extractNow(resource, resource.getMaxStackSize());
                if (count > 0) {
                    ItemStack stack = resource.toStack(count);
                    this.quickMoveStored(player, stack);
                    if (!stack.isEmpty()) {
                        this.giveBack(stack);
                    }
                }
            }
        }
    }

    /** Shift-clicking a stored item: with a furnace showing it goes in to cook or burn, otherwise to the player. */
    private void quickMoveStored(ServerPlayer player, ItemStack stack) {
        Station showing = this.station();
        if (showing != null && showing.cooks()) {
            int first = COOK_START + (showing.ordinal() - Station.FURNACE.ordinal()) * 3;
            if (this.terminal.cooking(showing).canCook(stack, player.level())) {
                this.moveItemStackTo(stack, first, first + 1, false);
                return;
            }
            if (CookStation.burnTime(showing, stack, player.level()) > 0) {
                this.moveItemStackTo(stack, first + 1, first + 2, false);
                return;
            }
        }
        this.moveItemStackTo(stack, INVENTORY_START, INVENTORY_END, true);
    }

    /** Clicking the tank with a bucket or portable tank empties it in. If it was empty, it is filled with what was clicked. */
    @SuppressWarnings("unchecked")
    private <T extends Resource> void clickTank(ServerPlayer player, Storage<T> store, ResourceHandler<T> held, Resource clicked) {
        if (store == null || held == null) {
            return;
        }
        int moved = ResourceHandlerUtil.move(held, store, resource -> true, Integer.MAX_VALUE, null);
        if (moved == 0 && !clicked.isEmpty()) {
            T wanted = (T) clicked;
            ResourceHandlerUtil.move(store, held, resource -> resource.equals(wanted), Integer.MAX_VALUE, null);
        }
    }

    // ---------------------------------------------------------------- telling the client what is stored

    private final class Tracker {
        private final int kind;
        private final boolean onlyChosen;
        private final Set<Resource> sent = new HashSet<>();
        private Storage<Resource> storage;
        private long[] versions = {};
        private boolean started;

        Tracker(int kind, boolean onlyChosen) {
            this.kind = kind;
            this.onlyChosen = onlyChosen;
        }

        @SuppressWarnings("unchecked")
        void update(ServerPlayer player) {
            Storage<Resource> now = (Storage<Resource>) (Storage<?>) switch (this.kind) {
                case StoreType.ITEM -> this.onlyChosen ? TerminalMenu.this.chosenItems() : TerminalMenu.this.terminal.items();
                case StoreType.FLUID -> TerminalMenu.this.terminal.fluids();
                default -> TerminalMenu.this.terminal.gases();
            };
            if (this.onlyChosen && now == null) {
                this.started = false;
                return;
            }
            boolean reset = !this.started || now != this.storage;
            Set<Resource> changed = reset ? null : this.changed(now);
            if (changed != null && changed.isEmpty()) {
                return;
            }
            reset = changed == null;
            this.started = true;
            this.storage = now;
            this.versions = now == null ? new long[0] : now.stores().stream().mapToLong(ResourceStore::version).toArray();
            List<ModNetwork.Line> lines = new ArrayList<>();
            if (reset) {
                this.sent.clear();
                if (now != null) {
                    now.forEach((resource, amount) -> {
                        this.sent.add(resource);
                        lines.add(new ModNetwork.Line(resource, amount, now.addedAt(resource)));
                    });
                }
            } else {
                for (Resource resource : changed) {
                    long amount = now.amountOf(resource);
                    // Something that came and went again since last time needs no message.
                    boolean known = amount > 0 ? !this.sent.add(resource) : this.sent.remove(resource);
                    if (known || amount > 0) {
                        lines.add(new ModNetwork.Line(resource, amount, now.addedAt(resource)));
                    }
                }
            }
            for (int from = 0; from < lines.size() || reset; from += LINES_PER_MESSAGE) {
                List<ModNetwork.Line> part = List.copyOf(lines.subList(Math.min(from, lines.size()), Math.min(from + LINES_PER_MESSAGE, lines.size())));
                PacketDistributor.sendToPlayer(player, new ModNetwork.Contents(TerminalMenu.this.containerId, this.kind, this.onlyChosen, reset, part));
                reset = false;
            }
        }

        /** What changed since the last message, or null if everything has to be sent again. */
        private Set<Resource> changed(Storage<Resource> now) {
            Set<Resource> changed = new HashSet<>();
            for (int i = 0; now != null && i < this.versions.length; i++) {
                ResourceStore<Resource> store = now.stores().get(i);
                if (store.version() != this.versions[i]) {
                    Set<Resource> part = store.changedSince(this.versions[i]);
                    if (part == null) {
                        return null;
                    }
                    changed.addAll(part);
                }
            }
            return changed;
        }
    }

    /** Which crystal or tank the player looks at on the Crystal Drive screen. */
    public void inspect(int drive) {
        this.inspected = drive;
        this.inspectedChanged = true;
    }

    /** The numbers are counted twice a second, and only sent when they changed. */
    private void updateDrives(ServerPlayer player) {
        boolean due = this.ticks++ % 10 == 0;
        if (due || this.inspectedChanged) {
            List<DriveStats.Drive> now = DriveStats.drives(this.terminal);
            boolean changed = !now.equals(this.sentDrives);
            if (changed) {
                this.sentDrives = now;
                PacketDistributor.sendToPlayer(player, new ModNetwork.Drives(this.containerId, now));
            }
            if (this.inspected != DriveStats.NONE && (changed || this.inspectedChanged)) {
                Storage<?> storage = DriveStats.find(this.terminal, this.inspected);
                PacketDistributor.sendToPlayer(player, storage != null ? DriveStats.detail(this.containerId, this.inspected, storage)
                        : new ModNetwork.Detail(this.containerId, this.inspected, StoreType.ITEM, List.of(), List.of(), List.of()));
            }
            this.inspectedChanged = false;
        }
    }

    @Override
    public void broadcastChanges() {
        if (this.terminal != null && this.player instanceof ServerPlayer serverPlayer) {
            // Someone took the crafting table out: hand back what was in the grid.
            if (!this.grid.isEmpty() && !this.isInstalled(Station.CRAFTING)) {
                this.emptyGrid();
            }
            if (serverPlayer.containerMenu == this && serverPlayer.connection.hasChannel(ModNetwork.Contents.TYPE)) {
                this.trackers.forEach(tracker -> tracker.update(serverPlayer));
                this.updateDrives(serverPlayer);
            }
        }
        super.broadcastChanges();
    }

    /** Client: take in a message from the server. */
    public void receive(ModNetwork.Contents message) {
        Map<Resource, Long> contents = this.shown.get(message.chosen() ? CHOSEN : message.kind());
        if (message.reset()) {
            contents.clear();
            this.kindsVersion++;
        }
        for (ModNetwork.Line line : message.lines()) {
            Long before = line.amount() <= 0 ? contents.remove(line.resource()) : contents.put(line.resource(), line.amount());
            if (before == null || line.amount() <= 0) {
                this.kindsVersion++;
            }
            if (message.kind() == StoreType.ITEM && line.amount() > 0) {
                this.added.merge(line.resource(), line.added(), Math::max);
            }
        }
        this.shownVersion++;
    }

    public void receive(ModNetwork.Drives message) {
        boolean before = this.isChoosing();
        this.drives = message.drives();
        if (before != this.isChoosing()) {
            this.kindsVersion++;
            this.shownVersion++;
        }
    }

    public void receive(ModNetwork.Detail message) {
        this.detail = message;
    }

    /** Client: every crystal in use, then the tanks. */
    public List<DriveStats.Drive> drives() {
        return this.drives;
    }

    /** Client: which crystals to show. The server is told by the screen. */
    public void setChosen(Set<UUID> crystals) {
        this.chosen = Set.copyOf(crystals);
        this.shown.get(CHOSEN).clear();
        this.kindsVersion++;
        this.shownVersion++;
    }

    public Set<UUID> chosen() {
        return this.chosen;
    }

    /** Client: whether only some crystals show. When all of the chosen ones are gone, everything shows again. */
    public boolean isChoosing() {
        return !this.chosen.isEmpty() && this.drives.stream().anyMatch(this::isChosen);
    }

    public boolean isChosen(DriveStats.Drive drive) {
        return drive.kind() == StoreType.ITEM && this.chosen.contains(drive.id());
    }

    /** Client: the crystals that show. */
    public List<DriveStats.Drive> visibleCrystals() {
        boolean choosing = this.isChoosing();
        return this.drives.stream().filter(drive -> drive.kind() == StoreType.ITEM && (!choosing || this.isChosen(drive))).toList();
    }

    /** Client: the items in the crystals that show. */
    public Map<Resource, Long> shownItems() {
        return this.shown.get(this.isChoosing() ? CHOSEN : StoreType.ITEM);
    }

    /** Client: when some of an item last came in. */
    public long addedAt(Resource item) {
        return this.added.getOrDefault(item, 0L);
    }

    /** Client: the crystals together. */
    public DriveStats.Sum crystalSum() {
        return DriveStats.Sum.of(this.drives.stream().filter(drive -> drive.kind() == StoreType.ITEM).toList());
    }

    /** Client: the last answer to {@link ModNetwork.Inspect}, or null. */
    public ModNetwork.Detail detail() {
        return this.detail;
    }

    /** Client: what is stored, by kind. */
    public Map<Resource, Long> shown(int kind) {
        return this.shown.get(kind);
    }

    /** Client: goes up whenever {@link #shown} changes. */
    public int shownVersion() {
        return this.shownVersion;
    }

    /** Client: goes up whenever a kind is added to {@link #shown} or gone from it. */
    public int kindsVersion() {
        return this.kindsVersion;
    }

    // ---------------------------------------------------------------- closing

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (this.terminal != null) {
            this.emptyGrid();
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return this.terminal == null || Container.stillValidBlockEntity(this.terminal, player);
    }
}
