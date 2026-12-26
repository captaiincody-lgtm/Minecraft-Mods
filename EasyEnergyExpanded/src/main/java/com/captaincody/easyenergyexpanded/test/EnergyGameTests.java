package com.captaincody.easyenergyexpanded.test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import com.captaincody.easyenergyexpanded.EasyEnergyExpanded;
import com.captaincody.easyenergyexpanded.crystal.CrystalHolderBlock;
import com.captaincody.easyenergyexpanded.crystal.CrystalHolderBlockEntity;
import com.captaincody.easyenergyexpanded.crystal.EnergyCrystalItem;
import com.captaincody.easyenergyexpanded.reactor.CasingBlock;
import com.captaincody.easyenergyexpanded.reactor.CasingShape;
import com.captaincody.easyenergyexpanded.reactor.StarReactorBlockEntity;
import com.captaincody.easyenergyexpanded.reactor.StarTier;
import com.captaincody.easyenergyexpanded.registry.ModBlocks;
import com.captaincody.easyenergyexpanded.registry.ModDataComponents;
import com.captaincody.easyenergyexpanded.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** In-game checks, run by {@code ./gradlew runGameTestServer}. They are only registered in that kind of run. */
public final class EnergyGameTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS =
            DeferredRegister.create(Registries.TEST_FUNCTION, EasyEnergyExpanded.MODID);
    /** Far enough in for the biggest casing. */
    private static final BlockPos AT = new BlockPos(14, 2, 14);

    public static void register(IEventBus modBus) {
        if (System.getProperty("neoforge.enabledGameTestNamespaces") == null) {
            return;
        }
        TESTS.register("shapes", () -> EnergyGameTests::shapes);
        TESTS.register("single_block", () -> EnergyGameTests::singleBlock);
        TESTS.register("all_the_way_up", () -> EnergyGameTests::allTheWayUp);
        TESTS.register("missing_blocks", () -> EnergyGameTests::missingBlocks);
        TESTS.register("in_the_way", () -> EnergyGameTests::inTheWay);
        TESTS.register("damage_and_repair", () -> EnergyGameTests::damageAndRepair);
        TESTS.register("moving_a_reactor", () -> EnergyGameTests::movingAReactor);
        TESTS.register("water_and_boosters", () -> EnergyGameTests::waterAndBoosters);
        TESTS.register("crystal_sizes", () -> EnergyGameTests::crystalSizes);
        TESTS.register("bank", () -> EnergyGameTests::bank);
        TESTS.register("breaking_a_holder", () -> EnergyGameTests::breakingAHolder);
        TESTS.register("power_flows", () -> EnergyGameTests::powerFlows);
        TESTS.register("saving", () -> EnergyGameTests::saving);
        TESTS.register("guide_book", () -> GuideBookTests::check);
        TESTS.register("recipes", () -> EnergyGameTests::recipes);
        TESTS.register(modBus);
        modBus.addListener((RegisterGameTestsEvent event) -> {
            Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(EasyEnergyExpanded.id("default"));
            for (DeferredHolder<Consumer<GameTestHelper>, ? extends Consumer<GameTestHelper>> test : TESTS.getEntries()) {
                event.registerTest(test.getId(), new FunctionGameTestInstance(test.getKey(),
                        new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 1600, 0, true,
                                net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, true, 32)));
            }
        });
    }

    // ---------------------------------------------------------------- helpers

    private static StarReactorBlockEntity reactor(GameTestHelper test) {
        test.setBlock(AT, ModBlocks.STAR_REACTOR.get());
        return test.getBlockEntity(AT, StarReactorBlockEntity.class);
    }

    private static void equal(GameTestHelper test, long actual, long expected, String what) {
        test.assertTrue(actual == expected, what + ": expected " + expected + " but got " + actual);
    }

    private static ServerPlayer player(GameTestHelper test, GameType mode) {
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        player.setGameMode(mode);
        player.getInventory().clearContent();
        BlockPos at = test.absolutePos(AT);
        player.setPos(at.getX() + 0.5, at.getY() - 1, at.getZ() + 0.5);
        return player;
    }

    private static void give(ServerPlayer player, Item item, int count) {
        for (int left = count; left > 0; left -= 64) {
            player.getInventory().add(new ItemStack(item, Math.min(64, left)));
        }
    }

    private static int has(ServerPlayer player, Item item) {
        return player.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static void fillWater(StarReactorBlockEntity reactor) {
        try (Transaction transaction = Transaction.openRoot()) {
            reactor.water().insert(FluidResource.of(Fluids.WATER), StarTier.WATER_CAPACITY, transaction);
            transaction.commit();
        }
    }

    private static int insert(EnergyHandler to, int amount) {
        try (Transaction transaction = Transaction.openRoot()) {
            int moved = to.insert(amount, transaction);
            transaction.commit();
            return moved;
        }
    }

    private static void heatToFull(GameTestHelper test, StarReactorBlockEntity reactor, ServerPlayer creative) {
        for (int heat = 1; heat < StarTier.MAX_HEAT; heat++) {
            test.assertTrue(reactor.grow(creative), "heats up");
        }
        equal(test, reactor.heat(), StarTier.MAX_HEAT, "heat");
    }

    private static CrystalHolderBlockEntity holders(GameTestHelper test, BlockPos corner, int size) {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                test.setBlock(corner.offset(x, 0, z), ModBlocks.CRYSTAL_HOLDER.get());
            }
        }
        return test.getBlockEntity(corner, CrystalHolderBlockEntity.class);
    }

    private static ItemStack crystal(int tier) {
        return new ItemStack(ModItems.CRYSTALS.get(tier - 1).get());
    }

    // ---------------------------------------------------------------- the reactor

    /** The numbers in the design doc. */
    private static void shapes(GameTestHelper test) {
        int[][] expected = {{0, 0, 0}, {16, 5, 4}, {37, 12, 4}, {57, 36, 4}, {145, 124, 8}, {221, 300, 8}, {376, 692, 13}};
        for (int tier = 1; tier <= StarTier.MAX_TIER; tier++) {
            CasingShape shape = CasingShape.of(tier);
            for (CasingShape.Part part : CasingShape.Part.values()) {
                equal(test, shape.count(part), expected[tier - 1][part.ordinal()], "tier " + tier + " " + part);
            }
        }
        test.succeed();
    }

    private static void singleBlock(GameTestHelper test) {
        StarReactorBlockEntity reactor = reactor(test);
        test.runAfterDelay(10, () -> {
            equal(test, reactor.storedEnergy(), 0, "power without water");
            fillWater(reactor);
        });
        test.runAfterDelay(40, () -> {
            test.assertTrue(reactor.isLit(), "burns");
            test.assertTrue(reactor.storedEnergy() >= 2_500 && reactor.storedEnergy() <= 3_100, "about 30 ticks of 100 FE, got " + reactor.storedEnergy());
            ServerPlayer player = player(test, GameType.SURVIVAL);
            test.assertFalse(reactor.grow(player), "needs copper");
            give(player, Items.COPPER_BLOCK, 5);
            test.assertTrue(reactor.grow(player), "heats up");
            equal(test, has(player, Items.COPPER_BLOCK), 1, "copper left");
            equal(test, reactor.power(), 300, "power at heat 2");
            test.succeed();
        });
    }

    /** Grows a star from an ember to a black hole, as a creative player would. */
    private static void allTheWayUp(GameTestHelper test) {
        StarReactorBlockEntity reactor = reactor(test);
        ServerPlayer player = player(test, GameType.CREATIVE);
        heatToFull(test, reactor, player);
        fillWater(reactor);
        growFrom(test, reactor, player, 1);
    }

    private static void growFrom(GameTestHelper test, StarReactorBlockEntity reactor, ServerPlayer player, int tier) {
        if (tier == StarTier.MAX_TIER) {
            equal(test, reactor.power(), 200_000_000, "power of the finale");
            test.assertTrue(reactor.nextShape() == null, "nothing after it");
            test.assertFalse(reactor.grow(player), "can't grow more");
            test.succeed();
            return;
        }
        test.assertTrue(reactor.grow(player), "grows to tier " + (tier + 1));
        test.runAfterDelay(140, () -> {
            test.assertTrue(reactor.isFormed(), "casing of tier " + (tier + 1) + " is finished");
            // Nothing of the old casing is left over.
            CasingShape shape = reactor.shape();
            for (BlockPos offset : shape.inside()) {
                test.assertTrue(test.getBlockState(AT.offset(offset)).isAir(), "clear inside at " + offset);
            }
            BlockPos port = shape.spots().stream().filter(s -> s.part() == CasingShape.Part.PORT).findFirst().orElseThrow().offset();
            EnergyHandler handler = test.getLevel().getCapability(Capabilities.Energy.BLOCK, test.absolutePos(AT.offset(port)), Direction.UP);
            test.assertTrue(handler == reactor.energy(), "a port gives the reactor's power");
            growFrom(test, reactor, player, tier + 1);
        });
    }

    /** A survival player pays exactly what the casing takes, and old blocks are reused. */
    private static void missingBlocks(GameTestHelper test) {
        StarReactorBlockEntity reactor = reactor(test);
        heatToFull(test, reactor, player(test, GameType.CREATIVE));
        ServerPlayer player = player(test, GameType.SURVIVAL);
        give(player, Items.DIAMOND_BLOCK, 4);
        give(player, ModItems.STAR_CASING.get(), 16);
        give(player, ModItems.STAR_GLASS.get(), 4);
        give(player, ModItems.STAR_PORT.get(), 4);
        test.assertFalse(reactor.grow(player), "one glass short");
        equal(test, has(player, Items.DIAMOND_BLOCK), 4, "nothing was taken");
        give(player, ModItems.STAR_GLASS.get(), 1);
        test.assertTrue(reactor.grow(player), "grows");
        equal(test, has(player, ModItems.STAR_CASING.get()) + has(player, ModItems.STAR_GLASS.get()) + has(player, Items.DIAMOND_BLOCK), 0, "all used");
        test.runAfterDelay(80, () -> {
            test.assertTrue(reactor.isFormed(), "tier 2 is finished");
            int[] bring = reactor.blocksToBring();
            give(player, Items.EMERALD_BLOCK, 4);
            give(player, ModItems.STAR_CASING.get(), bring[0]);
            give(player, ModItems.STAR_GLASS.get(), bring[1]);
            give(player, ModItems.STAR_PORT.get(), bring[2]);
            test.assertTrue(bring[0] < 37 && bring[1] <= 12 && bring[2] == 0, "old blocks count");
            test.assertTrue(reactor.grow(player), "grows with just the difference");
        });
        test.runAfterDelay(220, () -> {
            test.assertTrue(reactor.isFormed(), "tier 3 is finished");
            test.assertTrue(reactor.packUp(player), "packs up");
            equal(test, has(player, ModItems.STAR_CASING.get()), 37, "casing back");
            equal(test, has(player, ModItems.STAR_GLASS.get()), 12, "glass back");
            equal(test, has(player, ModItems.STAR_PORT.get()), 4, "ports back");
            equal(test, reactor.tier(), 3, "the star keeps its tier");
            equal(test, reactor.basePower(), 5_000, "power without a casing");
            test.succeed();
        });
    }

    private static void inTheWay(GameTestHelper test) {
        StarReactorBlockEntity reactor = reactor(test);
        ServerPlayer player = player(test, GameType.CREATIVE);
        heatToFull(test, reactor, player);
        test.setBlock(AT.offset(0, 1, 0), Blocks.STONE);
        test.assertFalse(reactor.grow(player), "stone inside is in the way");
        test.setBlock(AT.offset(0, 1, 0), Blocks.AIR);
        test.setBlock(AT.offset(1, 2, 1), Blocks.STONE);
        test.assertFalse(reactor.grow(player), "stone in the casing is in the way");
        // Blocks placed by hand count.
        test.setBlock(AT.offset(1, 2, 1), ModBlocks.STAR_CASING.get());
        equal(test, reactor.blocksToBring()[0], 15, "casing still needed");
        test.assertTrue(reactor.grow(player), "grows");
        test.succeed();
    }

    private static void damageAndRepair(GameTestHelper test) {
        StarReactorBlockEntity reactor = reactor(test);
        ServerPlayer player = player(test, GameType.CREATIVE);
        heatToFull(test, reactor, player);
        reactor.grow(player);
        test.runAfterDelay(80, () -> {
            equal(test, reactor.power(), 25_000, "power of tier 2");
            test.assertBlockProperty(AT.offset(0, 2, 0), CasingBlock.FORMED, true);
            test.destroyBlock(AT.offset(0, 2, 0));
        });
        test.runAfterDelay(120, () -> {
            test.assertFalse(reactor.isFormed(), "a hole stops it");
            equal(test, reactor.power(), 5_000, "falls back to the single block");
            test.assertBlockProperty(AT.offset(1, 2, 1), CasingBlock.FORMED, false);
            test.assertTrue(reactor.build(player), "repairs");
        });
        test.runAfterDelay(180, () -> {
            equal(test, reactor.power(), 25_000, "power after the repair");
            test.succeed();
        });
    }

    /** A picked up reactor remembers its star. */
    private static void movingAReactor(GameTestHelper test) {
        StarReactorBlockEntity reactor = reactor(test);
        ServerPlayer player = player(test, GameType.CREATIVE);
        heatToFull(test, reactor, player);
        reactor.grow(player);
        test.runAfterDelay(80, () -> {
            test.getLevel().destroyBlock(test.absolutePos(AT), true);
            test.assertBlockProperty(AT.offset(1, 2, 1), CasingBlock.FORMED, false);
            ItemEntity drop = test.getEntities(EntityType.ITEM, AT, 4).getFirst();
            ModDataComponents.Star star = drop.getItem().get(ModDataComponents.STAR.get());
            test.assertTrue(star != null && star.heat() == 5 && star.tier() == 2, "the item remembers " + star);
            StarReactorBlockEntity again = reactor(test);
            again.applyComponentsFromItemStack(drop.getItem());
            equal(test, again.tier(), 2, "tier after placing");
            test.runAfterDelay(30, () -> {
                test.assertTrue(again.isFormed(), "finds the casing again");
                test.succeed();
            });
        });
    }

    private static void waterAndBoosters(GameTestHelper test) {
        StarReactorBlockEntity reactor = reactor(test);
        test.setBlock(AT.west(), Blocks.WATER);
        reactor.boosterSlot().setItem(0, new ItemStack(Items.GLOWSTONE_DUST, 2));
        test.assertFalse(reactor.boosterSlot().canPlaceItem(0, new ItemStack(Items.DIRT)), "dirt is no booster");
        test.runAfterDelay(40, () -> {
            test.assertTrue(reactor.waterAmount() > 15_000, "drinks water beside it");
            equal(test, reactor.power(), 150, "boosted power");
            equal(test, reactor.boosterSlot().getItem(0).getCount(), 1, "glowstone left");
            test.succeed();
        });
    }

    // ---------------------------------------------------------------- crystals

    private static void crystalSizes(GameTestHelper test) {
        CrystalHolderBlockEntity holder = holders(test, AT, 7);
        for (int tier = 1; tier <= EnergyCrystalItem.MAX_TIER; tier++) {
            test.assertTrue(holder.install(crystal(tier)), "tier " + tier + " fits");
            equal(test, holder.bank().capacity(), 4_000_000L << 4 * (tier - 1), "capacity of tier " + tier);
            equal(test, holder.takeOut().getCount(), 1, "comes out again");
        }
        // A smaller one leaves less room.
        test.assertTrue(test.getBlockEntity(AT.offset(3, 0, 3), CrystalHolderBlockEntity.class).install(crystal(1)), "in the middle");
        test.assertFalse(holder.install(crystal(4)), "no free 4x4 left");
        test.assertTrue(holder.install(crystal(3)), "but a free 3x3");
        equal(test, holder.bank().crystals(), 2, "crystals in the bank");
        test.succeed();
    }

    private static void bank(GameTestHelper test) {
        CrystalHolderBlockEntity first = holders(test, AT, 3);
        CrystalHolderBlockEntity last = test.getBlockEntity(AT.offset(2, 0, 2), CrystalHolderBlockEntity.class);
        first.install(crystal(1));
        last.install(crystal(1));
        equal(test, insert(first.energy(Direction.UP), 5_000_000), 5_000_000, "goes over both crystals");
        equal(test, last.bank().stored(), 5_000_000, "shared");
        equal(test, insert(first.energy(Direction.DOWN), 10), 0, "nothing goes in from below");
        try (Transaction transaction = Transaction.openRoot()) {
            equal(test, last.energy(null).extract(4_500_000, transaction), 4_500_000, "comes out anywhere");
        }
        equal(test, last.bank().stored(), 5_000_000, "undone");
        ItemStack out = first.takeOut();
        equal(test, EnergyCrystalItem.charge(out), 4_000_000, "leaves with its charge");
        equal(test, last.bank().stored(), 1_000_000, "the rest stays");
        // Splitting a row of holders splits the bank.
        first.install(out);
        for (int i = 0; i < 3; i++) {
            test.setBlock(AT.offset(1, 0, i), Blocks.AIR);
        }
        equal(test, first.bank().stored(), 4_000_000, "first half");
        equal(test, last.bank().stored(), 1_000_000, "second half");
        test.succeed();
    }

    private static void breakingAHolder(GameTestHelper test) {
        CrystalHolderBlockEntity holder = holders(test, AT, 3);
        holder.install(EnergyCrystalItem.charged(crystal(3)));
        test.getLevel().destroyBlock(test.absolutePos(AT.offset(2, 0, 1)), false);
        test.assertBlockPresent(Blocks.AIR, AT.offset(2, 0, 1));
        var drops = test.getEntities(EntityType.ITEM, AT, 6);
        equal(test, drops.size(), 1, "one crystal drops");
        equal(test, EnergyCrystalItem.charge(drops.getFirst().getItem()), 1_024_000_000L, "with its charge");
        equal(test, holder.bank().capacity(), 0, "and none is left");
        test.assertFalse(test.getBlockState(AT).getValue(CrystalHolderBlock.FILLED), "the socket is empty");
        test.succeed();
    }

    /** Reactor to holder without a cable, and out underneath into the next bank. */
    private static void powerFlows(GameTestHelper test) {
        StarReactorBlockEntity reactor = reactor(test);
        CrystalHolderBlockEntity beside = holders(test, AT.east(), 1);
        CrystalHolderBlockEntity above = holders(test, AT.above(), 1);
        beside.install(crystal(1));
        above.install(crystal(1));
        fillWater(reactor);
        test.runAfterDelay(60, () -> {
            test.assertTrue(beside.bank().stored() > 1_500, "beside: " + beside.bank().stored());
            test.assertTrue(above.bank().stored() > 1_500, "above: " + above.bank().stored());
            test.succeed();
        });
    }

    /** What is saved comes back the same. */
    private static void saving(GameTestHelper test) {
        StarReactorBlockEntity reactor = reactor(test);
        ServerPlayer player = player(test, GameType.CREATIVE);
        heatToFull(test, reactor, player);
        fillWater(reactor);
        reactor.grow(player);
        CrystalHolderBlockEntity holder = holders(test, AT.offset(5, 0, 0), 2);
        holder.install(EnergyCrystalItem.charged(crystal(2)));
        test.runAfterDelay(80, () -> {
            StarReactorBlockEntity star = (StarReactorBlockEntity) reloaded(test, reactor);
            test.assertTrue(star.isFormed() && star.isLit() && star.storedEnergy() == reactor.storedEnergy() && star.storedEnergy() > 0
                    && star.waterAmount() == reactor.waterAmount(), "the reactor comes back");
            equal(test, star.tier(), 2, "tier");
            CrystalHolderBlockEntity crystal = (CrystalHolderBlockEntity) reloaded(test, holder);
            equal(test, crystal.crystalTier(), 2, "crystal");
            equal(test, crystal.charge(), 64_000_000, "charge");
            test.succeed();
        });
    }

    private static BlockEntity reloaded(GameTestHelper test, BlockEntity entity) {
        var registries = test.getLevel().registryAccess();
        return BlockEntity.loadStatic(entity.getBlockPos(), entity.getBlockState(), entity.saveWithFullMetadata(registries), registries);
    }

    // ---------------------------------------------------------------- recipes

    private static void recipes(GameTestHelper test) {
        equal(test, craft(test, ModItems.STAR_CASING.get(), "ISISRSISI", Items.IRON_INGOT, Items.SMOOTH_STONE, Items.REDSTONE).getCount(), 8, "casing");
        equal(test, craft(test, ModItems.STAR_GLASS.get(), "GGGGLGGGG", Items.GLASS, Items.GLOWSTONE_DUST).getCount(), 8, "glass");
        craft(test, ModItems.STAR_REACTOR.get(), "IGIGBGIGI", Items.IRON_INGOT, Items.GLASS, Items.BLAZE_POWDER);
        craft(test, ModItems.STAR_PORT.get(), "CH       ", ModItems.STAR_CASING.get(), Items.HOPPER);
        craft(test, ModItems.CRYSTAL_HOLDER.get(), "IIISSS   ", Items.IRON_INGOT, Items.SMOOTH_STONE);
        ItemStack crystal = craft(test, ModItems.CRYSTALS.get(0).get(), " R RAR R ", Items.REDSTONE_BLOCK, Items.AMETHYST_SHARD);
        EnergyCrystalItem.withCharge(crystal, 1234);
        Item[] materials = {Items.GOLD_BLOCK, Items.DIAMOND, Items.EMERALD_BLOCK, Items.NETHERITE_INGOT, Items.NETHERITE_BLOCK, Items.NETHER_STAR};
        for (int i = 0; i < materials.length; i++) {
            List<ItemStack> grid = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
            grid.set(4, crystal);
            for (int slot = 1; slot < 9; slot += 2) {
                grid.set(slot, new ItemStack(materials[i]));
            }
            crystal = result(test, grid);
            equal(test, EnergyCrystalItem.tier(crystal), i + 2, "crystal made with " + materials[i]);
            equal(test, EnergyCrystalItem.charge(crystal), 1234, "charge after the upgrade");
        }
        test.succeed();
    }

    /** Crafts a 3x3 pattern. The letters stand for the items in the order they first appear. */
    private static ItemStack craft(GameTestHelper test, Item expected, String pattern, Item... items) {
        String letters = pattern.replace(" ", "").chars().distinct().collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString();
        List<ItemStack> grid = new ArrayList<>();
        for (char c : pattern.toCharArray()) {
            grid.add(c == ' ' ? ItemStack.EMPTY : new ItemStack(items[letters.indexOf(c)]));
        }
        ItemStack made = result(test, grid);
        test.assertTrue(made.is(expected), "made " + made + " instead of " + expected);
        return made;
    }

    private static ItemStack result(GameTestHelper test, List<ItemStack> grid) {
        CraftingInput input = CraftingInput.of(3, 3, grid);
        return test.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, test.getLevel())
                .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    private EnergyGameTests() {}
}
