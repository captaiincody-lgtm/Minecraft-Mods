package com.captaincody.easystorageexpanded.test;

import java.util.List;
import java.util.function.Consumer;

import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.captaincody.easystorageexpanded.block.CookStation;
import com.captaincody.easystorageexpanded.block.Station;
import com.captaincody.easystorageexpanded.block.TerminalBlock;
import com.captaincody.easystorageexpanded.block.TerminalBlockEntity;
import com.captaincody.easystorageexpanded.block.TerminalPart;
import com.captaincody.easystorageexpanded.menu.TerminalMenu;
import com.captaincody.easystorageexpanded.net.ModNetwork;
import com.captaincody.easystorageexpanded.registry.ModBlocks;
import com.captaincody.easystorageexpanded.registry.ModDataComponents;
import com.captaincody.easystorageexpanded.registry.ModItems;
import com.captaincody.easystorageexpanded.storage.GasSupport;
import com.captaincody.easystorageexpanded.storage.ResourceStore;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** In-game checks, run by {@code ./gradlew runGameTestServer}. They are only registered in that kind of run. */
public final class StorageGameTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS =
            DeferredRegister.create(Registries.TEST_FUNCTION, EasyStorageExpanded.MODID);
    private static final BlockPos SCREEN = new BlockPos(2, 2, 2);
    private static final BlockPos HOLDER = SCREEN.west();

    public static void register(IEventBus modBus) {
        if (System.getProperty("neoforge.enabledGameTestNamespaces") == null) {
            return;
        }
        TESTS.register("limits", () -> StorageGameTests::limits);
        TESTS.register("aborted_transfer", () -> StorageGameTests::abortedTransfer);
        TESTS.register("upgrade_keeps_items", () -> StorageGameTests::upgradeKeepsItems);
        TESTS.register("hoppers", () -> StorageGameTests::hoppers);
        TESTS.register("furnace", () -> StorageGameTests::furnace);
        TESTS.register("crafting", () -> StorageGameTests::crafting);
        TESTS.register("clicks", () -> StorageGameTests::clicks);
        TESTS.register("fluids", () -> StorageGameTests::fluids);
        TESTS.register("breaking", () -> StorageGameTests::breaking);
        TESTS.register("recipes", () -> StorageGameTests::recipes);
        if (GasSupport.isLoaded()) {
            TESTS.register("gases", () -> StorageGameTests::gases);
        }
        TESTS.register(modBus);
        modBus.addListener((RegisterGameTestsEvent event) -> {
            Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(EasyStorageExpanded.id("default"));
            for (DeferredHolder<Consumer<GameTestHelper>, ? extends Consumer<GameTestHelper>> test : TESTS.getEntries()) {
                event.registerTest(test.getId(), new FunctionGameTestInstance(test.getKey(),
                        new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 400, 0, true,
                                net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, true, 8)));
            }
        });
    }

    // ---------------------------------------------------------------- helpers

    private static TerminalBlockEntity place(GameTestHelper test) {
        BlockState state = ModBlocks.TERMINAL.get().defaultBlockState();
        test.setBlock(SCREEN, state);
        test.setBlock(HOLDER, state.setValue(TerminalBlock.PART, TerminalPart.HOLDER));
        return test.getBlockEntity(SCREEN, TerminalBlockEntity.class);
    }

    private static TerminalBlockEntity placeWithCrystal(GameTestHelper test) {
        TerminalBlockEntity terminal = place(test);
        test.assertTrue(terminal.items() == null, "no storage without a crystal");
        test.assertTrue(terminal.install(new ItemStack(ModItems.CRYSTALS.get(0).get())), "crystal goes in");
        return terminal;
    }

    private static void equal(GameTestHelper test, long actual, long expected, String what) {
        test.assertTrue(actual == expected, what + ": expected " + expected + " but got " + actual);
    }

    private static long stored(TerminalBlockEntity terminal, Item item) {
        return terminal.items().amountOf(ItemResource.of(item));
    }

    private static ItemResource named(int i) {
        return ItemResource.of(Items.PAPER).with(DataComponents.CUSTOM_NAME, Component.literal("paper " + i));
    }

    private static ServerPlayer open(GameTestHelper test, TerminalBlockEntity terminal) {
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        BlockPos at = test.absolutePos(SCREEN);
        player.setPos(at.getX() + 0.5, at.getY(), at.getZ() - 1);
        player.containerMenu = new TerminalMenu(1, player.getInventory(), terminal);
        return player;
    }

    // ---------------------------------------------------------------- tests

    private static void limits(GameTestHelper test) {
        TerminalBlockEntity terminal = placeWithCrystal(test);
        equal(test, terminal.items().insertNow(ItemResource.of(Items.STONE), 1000), 256, "4 stacks of stone fit");
        equal(test, terminal.items().insertNow(ItemResource.of(Items.ENDER_PEARL), 1000), 64, "4 stacks of 16 fit");
        for (int i = 0; i < 100; i++) {
            terminal.items().insertNow(named(i), 1);
        }
        equal(test, terminal.items().types(), 64, "64 types fit");
        equal(test, terminal.items().extractNow(ItemResource.of(Items.STONE), 1000), 256, "all stone comes out");
        equal(test, terminal.items().insertNow(named(99), 1), 1, "the freed place can be used");
        test.succeed();
    }

    private static void abortedTransfer(GameTestHelper test) {
        ResourceStore<ItemResource> items = placeWithCrystal(test).items();
        ItemResource stone = ItemResource.of(Items.STONE);
        ItemResource dirt = ItemResource.of(Items.DIRT);
        items.insertNow(stone, 10);
        try (Transaction outer = Transaction.openRoot()) {
            items.extract(stone, 10, outer);
            items.insert(dirt, 5, outer);
            try (Transaction inner = Transaction.open(outer)) {
                items.insert(dirt, 7, inner);
                inner.commit();
            }
            equal(test, items.amountOf(dirt), 12, "dirt during the transfer");
        }
        equal(test, items.amountOf(stone), 10, "stone after undoing");
        equal(test, items.amountOf(dirt), 0, "dirt after undoing");
        equal(test, items.types(), 1, "types after undoing");
        try (Transaction outer = Transaction.openRoot()) {
            try (Transaction inner = Transaction.open(outer)) {
                items.extract(stone, 4, inner);
            }
            items.extract(stone, 1, outer);
            outer.commit();
        }
        equal(test, items.amountOf(stone), 9, "only the outer change stays");
        test.succeed();
    }

    private static void upgradeKeepsItems(GameTestHelper test) {
        TerminalBlockEntity terminal = placeWithCrystal(test);
        terminal.items().insertNow(ItemResource.of(Items.STONE), 256);
        terminal.items().insertNow(named(1), 3);
        ItemStack crystal = terminal.parts().removeItem(0, 1);
        test.assertTrue(terminal.items() == null, "storage is gone with the crystal");
        test.assertTrue(crystal.get(ModDataComponents.SUMMARY.get()).types() == 2, "the crystal says what it holds");
        Item[] materials = {Items.GOLD_BLOCK, Items.EMERALD_BLOCK, Items.NETHERITE_INGOT, Items.NETHER_STAR};
        for (int tier = 2; tier <= StoreType.MAX_TIER; tier++) {
            Item material = materials[tier - 2];
            int count = tier == 5 ? 1 : 4;
            List<ItemStack> grid = new java.util.ArrayList<>(List.of(crystal));
            for (int i = 1; i < 9; i++) {
                grid.add(i <= count ? new ItemStack(material) : ItemStack.EMPTY);
            }
            CraftingInput input = CraftingInput.of(3, 3, grid);
            crystal = test.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, test.getLevel())
                    .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
            test.assertTrue(crystal.getItem() == ModItems.CRYSTALS.get(tier - 1).get(), "crafted tier " + tier + ", got " + crystal);
        }
        test.assertTrue(terminal.install(crystal), "the upgraded crystal goes back in");
        equal(test, stored(terminal, Items.STONE), 256, "stone kept");
        equal(test, terminal.items().amountOf(named(1)), 3, "named paper kept");
        equal(test, terminal.items().insertNow(ItemResource.of(Items.STONE), 2_000_000), 16384 * 64 - 256, "much more fits");
        equal(test, test.getLevel().getBlockState(test.absolutePos(HOLDER)).getValue(TerminalBlock.CRYSTAL), 5, "the holder shows the crystal");
        test.succeed();
    }

    /** A hopper on top of each half puts items in, and one under the holder takes them out. */
    private static void hoppers(GameTestHelper test) {
        TerminalBlockEntity terminal = placeWithCrystal(test);
        test.setBlock(SCREEN.above(), Blocks.HOPPER);
        test.setBlock(HOLDER.above(), Blocks.HOPPER);
        ((Container) test.getLevel().getBlockEntity(test.absolutePos(SCREEN.above()))).setItem(0, new ItemStack(Items.STONE, 3));
        ((Container) test.getLevel().getBlockEntity(test.absolutePos(HOLDER.above()))).setItem(0, new ItemStack(Items.DIRT, 3));
        test.runAfterDelay(60, () -> {
            equal(test, stored(terminal, Items.STONE), 3, "stone from the hopper on the screen");
            equal(test, stored(terminal, Items.DIRT), 3, "dirt from the hopper on the holder");
            test.setBlock(HOLDER.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        });
        test.runAfterDelay(140, () -> {
            Container below = (Container) test.getLevel().getBlockEntity(test.absolutePos(HOLDER.below()));
            equal(test, below.countItem(Items.STONE), 3, "stone pulled out by the hopper below");
            equal(test, below.countItem(Items.DIRT), 3, "dirt pulled out by the hopper below");
            equal(test, terminal.items().total(), 0, "items left in the crystal");
            test.succeed();
        });
    }

    private static void furnace(GameTestHelper test) {
        TerminalBlockEntity terminal = placeWithCrystal(test);
        test.assertTrue(terminal.install(new ItemStack(Items.FURNACE)), "furnace goes in");
        test.assertTrue(terminal.install(new ItemStack(Items.FURNACE)), "a second furnace goes in");
        test.assertTrue(terminal.install(new ItemStack(Items.CRAFTING_TABLE)), "crafting table goes in");
        test.assertFalse(terminal.install(new ItemStack(Items.CRAFTING_TABLE)), "only one crafting table");
        CookStation cook = terminal.cooking(Station.FURNACE);
        cook.items().setItem(CookStation.INPUT, new ItemStack(Items.RAW_IRON, 3));
        cook.items().setItem(CookStation.FUEL, new ItemStack(Items.COAL));
        test.runAfterDelay(110, () -> equal(test, stored(terminal, Items.IRON_INGOT), 1, "two furnaces cook in 100 ticks"));
        test.runAfterDelay(310, () -> {
            equal(test, stored(terminal, Items.IRON_INGOT), 3, "iron ingots in the crystal");
            cook.items().setItem(CookStation.INPUT, new ItemStack(Items.RAW_GOLD, 2));
            for (int i = 1; i < TerminalBlockEntity.PARTS; i++) {
                if (terminal.parts().getItem(i).getItem() == Items.FURNACE) {
                    terminal.parts().removeItem(i, 1);
                }
            }
            equal(test, stored(terminal, Items.RAW_GOLD), 2, "taking the furnace out keeps what was in it");
            test.succeed();
        });
    }

    private static void crafting(GameTestHelper test) {
        TerminalBlockEntity terminal = placeWithCrystal(test);
        terminal.install(new ItemStack(Items.CRAFTING_TABLE));
        terminal.items().insertNow(ItemResource.of(Items.IRON_INGOT), 256);
        terminal.items().insertNow(ItemResource.of(Items.STICK), 20);
        ServerPlayer player = open(test, terminal);
        TerminalMenu menu = (TerminalMenu) player.containerMenu;
        menu.fillGrid(player, Identifier.withDefaultNamespace("iron_pickaxe"));
        test.assertTrue(menu.getSlot(TerminalMenu.RESULT).getItem().getItem() == Items.IRON_PICKAXE, "a pickaxe is ready");
        equal(test, stored(terminal, Items.IRON_INGOT), 253, "iron moved into the grid");
        menu.clicked(TerminalMenu.RESULT, 0, ContainerInput.PICKUP, player);
        test.assertTrue(menu.getCarried().getItem() == Items.IRON_PICKAXE, "took the pickaxe");
        equal(test, stored(terminal, Items.IRON_INGOT), 250, "the grid refilled itself");
        menu.setCarried(ItemStack.EMPTY);

        menu.fillGrid(player, Identifier.withDefaultNamespace("iron_bars"));
        equal(test, stored(terminal, Items.STICK), 18, "the old recipe went back into the crystal");
        menu.clicked(TerminalMenu.RESULT, 0, ContainerInput.QUICK_MOVE, player);
        int bars = player.getInventory().countItem(Items.IRON_BARS);
        equal(test, bars, 64, "a shift-click crafts one stack");
        menu.removed(player);
        equal(test, stored(terminal, Items.IRON_INGOT), 253 - bars / 16 * 6, "closing puts the grid back");
        player.discard();
        test.succeed();
    }

    private static void clicks(GameTestHelper test) {
        TerminalBlockEntity terminal = placeWithCrystal(test);
        terminal.install(new ItemStack(Items.BLAST_FURNACE));
        ServerPlayer player = open(test, terminal);
        TerminalMenu menu = (TerminalMenu) player.containerMenu;
        ItemResource ore = ItemResource.of(Items.RAW_IRON);
        menu.setCarried(new ItemStack(Items.RAW_IRON, 40));
        menu.click(player, new ModNetwork.Click(1, StoreType.ITEM, ModNetwork.Action.PUT_ONE, ItemResource.EMPTY));
        equal(test, stored(terminal, Items.RAW_IRON), 1, "right-click puts one in");
        menu.click(player, new ModNetwork.Click(1, StoreType.ITEM, ModNetwork.Action.PUT_ALL, ItemResource.EMPTY));
        equal(test, stored(terminal, Items.RAW_IRON), 40, "left-click puts all in");
        test.assertTrue(menu.getCarried().isEmpty(), "nothing left in hand");
        menu.click(player, new ModNetwork.Click(1, StoreType.ITEM, ModNetwork.Action.TAKE_HALF, ore));
        equal(test, menu.getCarried().getCount(), 20, "right-click takes half");
        menu.click(player, new ModNetwork.Click(1, StoreType.ITEM, ModNetwork.Action.PUT_ALL, ore));
        menu.click(player, new ModNetwork.Click(1, StoreType.ITEM, ModNetwork.Action.QUICK_MOVE, ore));
        equal(test, terminal.cooking(Station.BLAST_FURNACE).items().getItem(CookStation.INPUT).getCount(), 40, "shift-click sends ore to the furnace");

        player.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 64));
        menu.clicked(TerminalMenu.INVENTORY_START, 0, ContainerInput.QUICK_MOVE, player);
        equal(test, stored(terminal, Items.COBBLESTONE), 64, "shift-click from the inventory stores it");
        menu.click(player, new ModNetwork.Click(1, StoreType.ITEM, ModNetwork.Action.QUICK_MOVE, ItemResource.of(Items.COBBLESTONE)));
        equal(test, player.getInventory().countItem(Items.COBBLESTONE), 64, "shift-click takes a stack back");
        menu.removed(player);
        player.discard();
        test.succeed();
    }

    private static void fluids(GameTestHelper test) {
        TerminalBlockEntity terminal = place(test);
        test.assertTrue(terminal.install(new ItemStack(ModItems.FLUID_TANKS.get(0).get())), "tank goes in");
        ServerPlayer player = open(test, terminal);
        TerminalMenu menu = (TerminalMenu) player.containerMenu;
        FluidResource water = FluidResource.of(Fluids.WATER);
        menu.setCarried(new ItemStack(Items.WATER_BUCKET));
        menu.click(player, new ModNetwork.Click(1, StoreType.FLUID, ModNetwork.Action.PUT_ALL, FluidResource.EMPTY));
        equal(test, terminal.fluids().amountOf(water), 1000, "bucket emptied into the tank");
        test.assertTrue(menu.getCarried().getItem() == Items.BUCKET, "left with an empty bucket");
        menu.click(player, new ModNetwork.Click(1, StoreType.FLUID, ModNetwork.Action.PUT_ALL, water));
        equal(test, terminal.fluids().amountOf(water), 0, "bucket filled from the tank");
        test.assertTrue(menu.getCarried().getItem() == Items.WATER_BUCKET, "left with a full bucket");
        ResourceHandler<FluidResource> pipe = test.getLevel().getCapability(Capabilities.Fluid.BLOCK, test.absolutePos(HOLDER), Direction.UP);
        try (Transaction transaction = Transaction.openRoot()) {
            equal(test, pipe.insert(water, 100_000, transaction), 32_000, "32 buckets fit from a pipe");
            transaction.commit();
        }
        menu.setCarried(ItemStack.EMPTY);
        menu.removed(player);
        player.discard();
        test.succeed();
    }

    private static void breaking(GameTestHelper test) {
        TerminalBlockEntity terminal = placeWithCrystal(test);
        terminal.items().insertNow(ItemResource.of(Items.STONE), 100);
        test.getLevel().destroyBlock(test.absolutePos(HOLDER), true);
        test.runAfterDelay(5, () -> {
            test.assertBlockNotPresent(ModBlocks.TERMINAL.get(), SCREEN);
            List<ItemEntity> drops = test.getLevel().getEntitiesOfClass(ItemEntity.class,
                    new net.minecraft.world.phys.AABB(test.absolutePos(SCREEN)).inflate(4));
            equal(test, drops.stream().filter(e -> e.getItem().getItem() == ModItems.TERMINAL.get()).count(), 1, "terminals dropped");
            ItemStack crystal = drops.stream().map(ItemEntity::getItem)
                    .filter(stack -> stack.getItem() == ModItems.CRYSTALS.get(0).get()).findFirst().orElse(ItemStack.EMPTY);
            TerminalBlockEntity again = place(test);
            test.assertTrue(again.install(crystal), "the dropped crystal goes into a new terminal");
            equal(test, stored(again, Items.STONE), 100, "stone is still in the crystal");
            drops.forEach(ItemEntity::discard);
            test.succeed();
        });
    }

    /** Every recipe file of the mod loaded. */
    private static void recipes(GameTestHelper test) {
        long loaded = test.getLevel().getServer().getRecipeManager().getRecipes().stream()
                .filter(recipe -> recipe.id().identifier().getNamespace().equals(EasyStorageExpanded.MODID)).count();
        equal(test, loaded, GasSupport.isLoaded() ? 16 : 11, "recipes loaded");
        test.succeed();
    }

    /** Only with Mekanism installed. */
    private static void gases(GameTestHelper test) {
        TerminalBlockEntity terminal = place(test);
        test.assertTrue(GasSupport.type() != null, "Mekanism's chemicals were found");
        test.assertTrue(terminal.install(new ItemStack(ModItems.GAS_TANKS.get(0).get())), "gas tank goes in");
        Resource hydrogen = GasSupport.type().codec()
                .parse(net.minecraft.nbt.NbtOps.INSTANCE, net.minecraft.nbt.StringTag.valueOf("mekanism:hydrogen"))
                .getOrThrow();
        ResourceHandler<Resource> pipe = test.getLevel().getCapability(GasSupport.BLOCK, test.absolutePos(HOLDER), Direction.UP);
        try (Transaction transaction = Transaction.openRoot()) {
            equal(test, pipe.insert(hydrogen, 5000, transaction), 5000, "hydrogen goes in");
            transaction.commit();
        }
        equal(test, terminal.gases().amountOf(hydrogen), 5000, "hydrogen stored");
        EasyStorageExpanded.LOGGER.info("Stored gas: {} colour {}", GasSupport.name(hydrogen).getString(), Integer.toHexString(GasSupport.color(hydrogen)));
        test.succeed();
    }

    private StorageGameTests() {}
}
