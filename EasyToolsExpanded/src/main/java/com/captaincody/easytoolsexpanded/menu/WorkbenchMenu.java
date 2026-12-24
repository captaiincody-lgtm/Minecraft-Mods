package com.captaincody.easytoolsexpanded.menu;

import com.captaincody.easytoolsexpanded.block.WorkbenchBlockEntity;
import com.captaincody.easytoolsexpanded.registry.ModBlocks;
import com.captaincody.easytoolsexpanded.registry.ModMenus;
import com.captaincody.easytoolsexpanded.tool.EteMaterial;
import com.captaincody.easytoolsexpanded.tool.Gem;
import com.captaincody.easytoolsexpanded.tool.Gems;
import com.captaincody.easytoolsexpanded.tool.Leveling;
import com.captaincody.easytoolsexpanded.tool.PartRecipes;
import com.captaincody.easytoolsexpanded.tool.PartType;
import com.captaincody.easytoolsexpanded.tool.Plating;
import com.captaincody.easytoolsexpanded.tool.Repairs;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.Tags;

/**
 * Workbench container.
 * <p>Craft tab: a 3x3 grid that makes parts, and an assembly area (head + rod) that makes tools.
 * <p>Repair tab: a shred slot that feeds the bench's material bank, and a repair slot.
 * <p>Gems tab: a tool, weapon or plated armor piece, and the gem slots its level has unlocked.
 * Only the slots of the visible tab are active; the tab is synced to the server so shift-click goes to the right place.
 *
 * <pre>
 * Slot indexes
 *   0-8    crafting grid
 *   9      part result
 *   10     head
 *   11     rod
 *   12     tool result
 *   13     shred input
 *   14     item to repair
 *   15-41  player inventory
 *   42-50  hotbar
 *   51     gear to slot gems into
 *   52-56  its gem slots
 * </pre>
 */
public class WorkbenchMenu extends AbstractContainerMenu {
    public static final int GRID_START = 0;
    public static final int PART_RESULT = 9;
    public static final int HEAD = 10;
    public static final int ROD = 11;
    public static final int TOOL_RESULT = 12;
    public static final int SHRED = 13;
    public static final int REPAIR = 14;
    public static final int INV_START = 15;
    public static final int INV_END = 51;
    public static final int GEM_TOOL = 51;
    public static final int GEM_START = 52;
    public static final int GEM_END = GEM_START + Leveling.MAX_SLOTS;

    /** Button ids sent from the screen with {@code handleInventoryButtonClick}. */
    public static final int BUTTON_SHRED = 0;
    public static final int BUTTON_REPAIR = 1;
    public static final int BUTTON_CRAFT_TAB = 2;
    public static final int BUTTON_REPAIR_TAB = 3;
    public static final int BUTTON_UPGRADE = 4;
    public static final int BUTTON_REPAIR_ARMOR = 5;
    public static final int BUTTON_GEMS_TAB = 6;

    public enum Tab { CRAFT, REPAIR, GEMS }

    // Layout (pixels from the panel's top-left corner). The screen is 272 x 230.
    public static final int WIDTH = 272;
    public static final int HEIGHT = 230;
    public static final int GRID_X = 16;
    public static final int GRID_Y = 40;
    public static final int PART_RESULT_X = 104;
    public static final int PART_RESULT_Y = 58;
    public static final int HEAD_X = 162;
    public static final int HEAD_Y = 42;
    public static final int ROD_X = 162;
    public static final int ROD_Y = 82;
    public static final int TOOL_RESULT_X = 232;
    public static final int TOOL_RESULT_Y = 62;
    public static final int SHRED_X = 12;
    public static final int SHRED_Y = 32;
    public static final int REPAIR_X = 12;
    public static final int REPAIR_Y = 74;
    public static final int GEM_TOOL_X = 18;
    public static final int GEM_TOOL_Y = 26;
    public static final int GEMS_X = 32;
    public static final int GEMS_Y = 58;
    public static final int GEM_SPACING = 48;
    public static final int INVENTORY_X = (WIDTH - 162) / 2;
    public static final int INVENTORY_Y = HEIGHT - 82;
    public static final int HOTBAR_Y = HEIGHT - 24;

    private final ContainerLevelAccess access;
    private final Player player;
    private final SimpleContainer grid = new NotifyingContainer(9);
    private final SimpleContainer partResult = new SimpleContainer(1);
    private final SimpleContainer assembly = new NotifyingContainer(2);
    private final SimpleContainer toolResult = new SimpleContainer(1);
    private final SimpleContainer repairInputs = new SimpleContainer(2);
    private final SimpleContainer gemTool = new SimpleContainer(1);

    /** The bench's bank (server only; null on the client). */
    private final WorkbenchBlockEntity bench;
    /** Bank grams per material, then capacity. Synced to the client. */
    private final ContainerData bankData;

    /** The tab that is showing (synced from the client's tab buttons). Hidden slots can't be used. */
    private Tab tab = Tab.CRAFT;

    /** Client-side constructor (the client has no level position or bank to check). */
    public WorkbenchMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, ContainerLevelAccess.NULL, null);
    }

    public WorkbenchMenu(int containerId, Inventory playerInventory, ContainerLevelAccess access, WorkbenchBlockEntity bench) {
        super(ModMenus.WORKBENCH.get(), containerId);
        this.access = access;
        this.player = playerInventory.player;
        this.bench = bench;
        this.bankData = bench != null ? bench.dataAccess() : new SimpleContainerData(EteMaterial.all().size() + 2);

        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 3; ++col) {
                this.addSlot(new TabSlot(Tab.CRAFT, this.grid, col + row * 3, GRID_X + col * 18, GRID_Y + row * 18));
            }
        }
        this.addSlot(new OutputSlot(this.partResult, 0, PART_RESULT_X, PART_RESULT_Y, this::consumeGrid));
        this.addSlot(new TabSlot(Tab.CRAFT, this.assembly, 0, HEAD_X, HEAD_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                PartType part = PartType.of(stack);
                return (part != null && part.isHead()) || Plating.isPlateable(stack) || ToolBuilder.isTool(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 64;
            }
        });
        this.addSlot(new TabSlot(Tab.CRAFT, this.assembly, 1, ROD_X, ROD_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                PartType part = PartType.of(stack);
                return part == PartType.ROD || part == PartType.PLATE || stack.is(Tags.Items.STRINGS);
            }
        });
        this.addSlot(new OutputSlot(this.toolResult, 0, TOOL_RESULT_X, TOOL_RESULT_Y, this::consumeAssembly));
        this.addSlot(new TabSlot(Tab.REPAIR, this.repairInputs, 0, SHRED_X, SHRED_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return EteMaterial.shreddableAs(stack).isPresent();
            }
        });
        this.addSlot(new TabSlot(Tab.REPAIR, this.repairInputs, 1, REPAIR_X, REPAIR_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ToolBuilder.isGear(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; ++col) {
            this.addSlot(new Slot(playerInventory, col, INVENTORY_X + col * 18, HOTBAR_Y));
        }
        this.addSlot(new TabSlot(Tab.GEMS, this.gemTool, 0, GEM_TOOL_X, GEM_TOOL_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return Leveling.canLevel(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        GemContainer gems = new GemContainer(this.gemTool, this.player);
        for (int i = 0; i < Leveling.MAX_SLOTS; i++) {
            this.addSlot(new TabSlot(Tab.GEMS, gems, i, GEMS_X + i * GEM_SPACING, GEMS_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    Gem gem = Gem.of(stack);
                    int slot = this.getContainerSlot();
                    return gem != null && slot < WorkbenchMenu.this.openGemSlots()
                            && Gems.fits(WorkbenchMenu.this.getGemTool(), slot, gem);
                }
            });
        }
        this.addDataSlots(this.bankData);
    }

    // ---------------------------------------------------------------- results

    @Override
    public void slotsChanged(Container container) {
        if (container == this.grid) {
            this.partResult.setItem(0, PartRecipes.match(this.grid, this.player.level().registryAccess()));
        } else if (container == this.assembly) {
            this.toolResult.setItem(0, this.assembledTool());
        }
        super.slotsChanged(container);
    }

    private ItemStack assembledTool() {
        ItemStack head = this.assembly.getItem(0);
        ItemStack rod = this.assembly.getItem(1);
        // Armor + plate = plated armor (any armor, vanilla or modded).
        if (Plating.isPlateable(head) && PartType.of(rod) == PartType.PLATE) {
            return ToolBuilder.materialOf(rod)
                    .map(plate -> Plating.plated(head, plate, this.player.level().registryAccess()))
                    .orElse(ItemStack.EMPTY);
        }
        // Assembled ETE tool + new rod = swap rod without recrafting the head.
        if (ToolBuilder.isTool(head) && PartType.of(rod) == PartType.ROD) {
            return ToolBuilder.materialOf(rod)
                    .map(newRod -> ToolBuilder.swapRod(head, newRod, this.player.level().registryAccess()))
                    .orElse(ItemStack.EMPTY);
        }
        PartType headType = PartType.of(head);
        // Bow handle or slingshot frame + string.
        if (headType != null && headType.takesString()) {
            if (!rod.is(Tags.Items.STRINGS)) {
                return ItemStack.EMPTY;
            }
            return ToolBuilder.materialOf(head)
                    .map(handle -> ToolBuilder.buildTool(headType.tool(), handle, handle, this.player.level().registryAccess()))
                    .orElse(ItemStack.EMPTY);
        }
        if (headType == null || !headType.isHead() || PartType.of(rod) != PartType.ROD) {
            return ItemStack.EMPTY;
        }
        EteMaterial headMaterial = ToolBuilder.materialOf(head).orElse(null);
        EteMaterial rodMaterial = ToolBuilder.materialOf(rod).orElse(null);
        if (headMaterial == null || rodMaterial == null) {
            return ItemStack.EMPTY;
        }
        return ToolBuilder.buildTool(headType.tool(), headMaterial, rodMaterial, this.player.level().registryAccess());
    }

    private void consumeGrid() {
        for (int i = 0; i < 9; i++) {
            if (!this.grid.getItem(i).isEmpty()) {
                this.grid.removeItem(i, 1);
            }
        }
    }

    private void consumeAssembly() {
        this.assembly.removeItem(0, 1);
        this.assembly.removeItem(1, 1);
    }

    // ---------------------------------------------------------------- bank and repair

    /** Whether the first assembly slot holds a bow handle or slingshot frame, which needs string (not a rod). */
    public boolean needsString() {
        PartType part = PartType.of(this.assembly.getItem(0));
        return part != null && part.takesString();
    }

    /** Grams of a material in the bench's bank (works on both sides). */
    public int getGrams(EteMaterial material) {
        return this.bankData.get(EteMaterial.all().indexOf(material));
    }

    public int getCapacity() {
        return this.bankData.get(EteMaterial.all().size());
    }

    public int getBenchTier() {
        return this.bankData.get(EteMaterial.all().size() + 1);
    }

    /** Whether the bank can pay for the next upgrade (works on both sides). */
    public boolean canUpgrade() {
        WorkbenchBlockEntity.UpgradeCost cost = WorkbenchBlockEntity.upgradeCost(this.getBenchTier());
        return cost != null && this.getGrams(cost.material()) >= cost.grams();
    }

    /** The tool, weapon or armor piece on the Gems tab. */
    public ItemStack getGemTool() {
        return this.gemTool.getItem(0);
    }

    /** Gem slots the tool on the Gems tab has unlocked (0 without a tool). */
    public int openGemSlots() {
        ItemStack tool = this.getGemTool();
        return tool.isEmpty() ? 0 : Leveling.slots(Leveling.level(tool));
    }

    public ItemStack getRepairItem() {
        return this.repairInputs.getItem(1);
    }

    /** The repair that pressing Repair would do right now. */
    public Repairs.Plan repairPlan() {
        ItemStack stack = this.getRepairItem();
        EteMaterial material = ToolBuilder.repairMaterialOf(stack).orElse(null);
        if (material == null) {
            return Repairs.Plan.NONE;
        }
        return Repairs.plan(stack, this.getGrams(material));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        switch (id) {
            case BUTTON_CRAFT_TAB -> this.tab = Tab.CRAFT;
            case BUTTON_REPAIR_TAB -> this.tab = Tab.REPAIR;
            case BUTTON_GEMS_TAB -> this.tab = Tab.GEMS;
            case BUTTON_SHRED -> this.shred();
            case BUTTON_REPAIR -> this.repair();
            case BUTTON_REPAIR_ARMOR -> this.repairWornArmor();
            case BUTTON_UPGRADE -> {
                if (this.bench != null && this.bench.tryUpgrade()) {
                    this.broadcastChanges();
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Turn the shred slot's items into grams, as many as fit in the bank. */
    private void shred() {
        ItemStack stack = this.repairInputs.getItem(0);
        EteMaterial material = EteMaterial.shreddableAs(stack).orElse(null);
        if (this.bench == null || material == null) {
            return;
        }
        int each = material.shredGrams(stack);
        int count = Math.min(stack.getCount(), this.bench.spaceFor(material) / each);
        if (count <= 0) {
            return;
        }
        stack.shrink(count);
        this.repairInputs.setChanged();
        this.bench.addGrams(material, count * each);
        this.broadcastChanges();
    }

    private void repair() {
        ItemStack stack = this.getRepairItem();
        EteMaterial material = ToolBuilder.repairMaterialOf(stack).orElse(null);
        if (this.bench == null || material == null) {
            return;
        }
        Repairs.Plan plan = Repairs.plan(stack, this.bench.getGrams(material));
        if (!plan.possible()) {
            return;
        }
        this.bench.spendGrams(material, plan.grams());
        Repairs.apply(stack, plan, this.player.level().registryAccess());
        this.repairInputs.setChanged();
        this.broadcastChanges();
    }

    /** ETE armor the player is wearing that needs repair, head to feet. */
    public java.util.List<ItemStack> wornArmorNeedingRepair() {
        java.util.List<ItemStack> worn = new java.util.ArrayList<>();
        for (net.minecraft.world.entity.EquipmentSlot slot : new net.minecraft.world.entity.EquipmentSlot[] {
                net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
            ItemStack stack = this.player.getItemBySlot(slot);
            if ((ToolBuilder.isArmor(stack) || Plating.isPlated(stack)) && stack.getDamageValue() > 0) {
                worn.add(stack);
            }
        }
        return worn;
    }

    /** Total grams to fully repair all worn ETE armor, and whether the bank covers all of it. */
    public int wornArmorRepairCost() {
        int total = 0;
        for (ItemStack stack : this.wornArmorNeedingRepair()) {
            total += Repairs.cost(ToolBuilder.repairItemCost(stack), stack.getDamageValue(), stack.getMaxDamage());
        }
        return total;
    }

    /** Repair the armor the player is wearing, piece by piece, as far as the bank allows. */
    private void repairWornArmor() {
        if (this.bench == null) {
            return;
        }
        boolean changed = false;
        for (ItemStack stack : this.wornArmorNeedingRepair()) {
            EteMaterial material = ToolBuilder.repairMaterialOf(stack).orElse(null);
            Repairs.Plan plan = material == null ? Repairs.Plan.NONE : Repairs.plan(stack, this.bench.getGrams(material));
            if (plan.possible()) {
                this.bench.spendGrams(material, plan.grams());
                Repairs.apply(stack, plan, this.player.level().registryAccess());
                changed = true;
            }
        }
        if (changed) {
            this.broadcastChanges();
        }
    }

    // ---------------------------------------------------------------- tabs

    public void setTab(Tab tab) {
        this.tab = tab;
    }

    // ---------------------------------------------------------------- vanilla hooks

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index == PART_RESULT || index == TOOL_RESULT) {
            if (!this.moveItemStackTo(stack, INV_START, INV_END, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, original);
        } else if (index < INV_START || index >= INV_END) {
            if (!this.moveItemStackTo(stack, INV_START, INV_END, false)) {
                return ItemStack.EMPTY;
            }
        } else if (this.tab == Tab.GEMS) {
            // Gems tab: tools, weapons and plated armor to the tool slot, gems to the first open gem slot (one of each type).
            boolean isTool = Leveling.canLevel(stack);
            if (!this.moveItemStackTo(stack, isTool ? GEM_TOOL : GEM_START, isTool ? GEM_TOOL + 1 : GEM_END, false)) {
                return ItemStack.EMPTY;
            }
        } else if (this.tab == Tab.REPAIR) {
            // Repair tab: tools to the repair slot, materials to the shred slot.
            if (ToolBuilder.isGear(stack)) {
                if (!this.moveItemStackTo(stack, REPAIR, REPAIR + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, SHRED, SHRED + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Craft tab: heads and armor go to the first assembly slot, rods, plates and string to the second,
            // anything else to the grid.
            PartType part = PartType.of(stack);
            if ((part != null && part.isHead()) || Plating.isPlateable(stack) || ToolBuilder.isTool(stack)) {
                if (!this.moveItemStackTo(stack, HEAD, HEAD + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (part == PartType.ROD || part == PartType.PLATE || stack.is(Tags.Items.STRINGS)) {
                if (!this.moveItemStackTo(stack, ROD, ROD + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, GRID_START, GRID_START + 9, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, ModBlocks.WORKBENCH.get());
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        // Give back anything left in the grid or assembly slots.
        this.access.execute((level, pos) -> {
            this.clearContainer(player, this.grid);
            this.clearContainer(player, this.assembly);
            this.clearContainer(player, this.repairInputs);
            this.clearContainer(player, this.gemTool);
        });
    }

    // ---------------------------------------------------------------- containers and slot types

    /** An input container that tells the menu whenever its contents change, so the result updates. */
    private class NotifyingContainer extends SimpleContainer {
        NotifyingContainer(int size) {
            super(size);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            WorkbenchMenu.this.slotsChanged(this);
        }
    }

    /** A slot that only exists while its tab is showing. */
    private class TabSlot extends Slot {
        private final Tab tab;

        TabSlot(Tab tab, Container container, int index, int x, int y) {
            super(container, index, x, y);
            this.tab = tab;
        }

        @Override
        public boolean isActive() {
            return WorkbenchMenu.this.tab == this.tab;
        }
    }

    /** A take-only result slot; taking from it uses up the inputs. */
    private class OutputSlot extends TabSlot {
        private final Runnable consumeInputs;

        OutputSlot(Container container, int index, int x, int y, Runnable consumeInputs) {
            super(Tab.CRAFT, container, index, x, y);
            this.consumeInputs = consumeInputs;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            this.consumeInputs.run();
            super.onTake(player, stack);
        }
    }
}
