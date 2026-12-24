package com.captaincody.easystorageexpanded.block;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A furnace, blast furnace or smoker inside the terminal. It follows the vanilla rules, burns ordinary fuel, and sends what
 * it makes into the crystal. Every extra furnace of the same kind adds its own speed.
 */
public final class CookStation {
    public static final int INPUT = 0;
    public static final int FUEL = 1;
    public static final int OUTPUT = 2;

    private final Station station;
    private final RecipeType<? extends AbstractCookingRecipe> recipeType;
    private final RecipeManager.CachedCheck<SingleRecipeInput, ? extends AbstractCookingRecipe> check;
    private final SimpleContainer items;
    private int lit;
    private int litTotal;
    private int progress;
    private int total;
    private float experience;

    CookStation(Station station, Runnable onChanged) {
        this.station = station;
        this.recipeType = recipeType(station);
        this.check = RecipeManager.createCheck(this.recipeType);
        this.items = new SimpleContainer(3) {
            @Override
            public void setChanged() {
                super.setChanged();
                onChanged.run();
            }
        };
    }

    public static RecipeType<? extends AbstractCookingRecipe> recipeType(Station station) {
        return switch (station) {
            case BLAST_FURNACE -> RecipeType.BLASTING;
            case SMOKER -> RecipeType.SMOKING;
            default -> RecipeType.SMELTING;
        };
    }

    public SimpleContainer items() {
        return this.items;
    }

    public int progressPercent() {
        return this.total <= 0 ? 0 : Math.min(100, this.progress * 100 / this.total);
    }

    public int litPercent() {
        return this.lit <= 0 || this.litTotal <= 0 ? 0 : (int) Math.clamp(this.lit * 100L / this.litTotal, 1, 100);
    }

    public static int burnTime(Station station, ItemStack fuel, Level level) {
        int ticks = fuel.isEmpty() ? 0 : fuel.getBurnTime(recipeType(station), level.fuelValues());
        return station == Station.FURNACE ? ticks : ticks / 2;
    }

    /** Whether this station can cook an item. */
    public boolean canCook(ItemStack stack, ServerLevel level) {
        return this.check.getRecipeFor(new SingleRecipeInput(stack), level).isPresent();
    }

    /** @param speed how many furnaces of this kind are installed */
    void tick(ServerLevel level, TerminalBlockEntity terminal, int speed) {
        this.storeOutput(terminal);
        if (this.lit > 0) {
            this.lit -= speed;
            terminal.setChanged();
        }
        ItemStack input = this.items.getItem(INPUT);
        SingleRecipeInput recipeInput = new SingleRecipeInput(input);
        RecipeHolder<? extends AbstractCookingRecipe> recipe =
                input.isEmpty() ? null : this.check.getRecipeFor(recipeInput, level).orElse(null);
        ItemStack result = recipe == null ? ItemStack.EMPTY : recipe.value().assemble(recipeInput);
        if (result.isEmpty() || !this.hasRoomFor(result)) {
            this.progress = 0;
            return;
        }
        if (this.lit <= 0 && !this.light(level)) {
            this.progress = Math.max(0, this.progress - 2);
            return;
        }
        this.total = recipe.value().cookingTime();
        this.progress += speed;
        if (this.progress >= this.total) {
            this.progress = 0;
            this.experience += recipe.value().experience();
            input.shrink(1);
            ItemStack output = this.items.getItem(OUTPUT);
            if (output.isEmpty()) {
                this.items.setItem(OUTPUT, result.copy());
            } else {
                output.grow(result.getCount());
            }
            this.items.setChanged();
            this.storeOutput(terminal);
        }
        terminal.setChanged();
    }

    private boolean hasRoomFor(ItemStack result) {
        ItemStack output = this.items.getItem(OUTPUT);
        return output.isEmpty() || ItemStack.isSameItemSameComponents(output, result)
                && output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    private boolean light(ServerLevel level) {
        ItemStack fuel = this.items.getItem(FUEL);
        int ticks = burnTime(this.station, fuel, level);
        if (ticks <= 0) {
            return false;
        }
        this.lit = ticks;
        this.litTotal = ticks;
        ItemStackTemplate leftover = fuel.getItem().getCraftingRemainder();
        fuel.shrink(1);
        if (fuel.isEmpty() && leftover != null) {
            this.items.setItem(FUEL, leftover.create());
        }
        this.items.setChanged();
        return true;
    }

    private void storeOutput(TerminalBlockEntity terminal) {
        ItemStack output = this.items.getItem(OUTPUT);
        if (!output.isEmpty() && terminal.store(output) > 0) {
            this.items.setChanged();
        }
    }

    /** Whole experience points earned since last asked. */
    int takeExperience() {
        int whole = (int) this.experience;
        this.experience -= whole;
        return whole;
    }

    void save(ValueOutput output) {
        net.minecraft.world.ContainerHelper.saveAllItems(output, this.items.getItems());
        output.putInt("lit", this.lit);
        output.putInt("lit_total", this.litTotal);
        output.putInt("progress", this.progress);
        output.putInt("total", this.total);
        output.putFloat("experience", this.experience);
    }

    void load(ValueInput input) {
        this.items.getItems().replaceAll(stack -> ItemStack.EMPTY);
        net.minecraft.world.ContainerHelper.loadAllItems(input, this.items.getItems());
        this.lit = input.getIntOr("lit", 0);
        this.litTotal = input.getIntOr("lit_total", 0);
        this.progress = input.getIntOr("progress", 0);
        this.total = input.getIntOr("total", 0);
        this.experience = input.getFloatOr("experience", 0);
    }
}
