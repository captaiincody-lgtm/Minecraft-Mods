package com.captaincody.easyenergyexpanded.test;
import java.util.*;
import java.util.function.Consumer;
import com.captaincody.easyenergyexpanded.crystal.*;
import com.captaincody.easyenergyexpanded.reactor.*;
import com.captaincody.easyenergyexpanded.registry.ModBlocks;
import com.captaincody.easyenergyexpanded.registry.ModDataComponents;
import com.captaincody.easyenergyexpanded.registry.ModItems;
import com.captaincody.easystorageexpanded.block.*;
import com.captaincody.easytoolsexpanded.tool.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.item.ItemResource;
/** What the three mods do with each other's things. */
public final class TrioTests {
    static final BlockPos AT = new BlockPos(4, 2, 4);
    static void add(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("trio_store_items", () -> TrioTests::store); tests.register("trio_mine", () -> TrioTests::mine);
        tests.register("trio_recipes", () -> TrioTests::recipes); tests.register("trio_boosters_and_costs", () -> TrioTests::boosters);
    }
    static List<ItemStack> things(GameTestHelper t) {
        List<ItemStack> all = new ArrayList<>(); var reg = t.getLevel().registryAccess();
        for (int i = 0; i < 7; i++) { all.add(EnergyCrystalItem.withCharge(new ItemStack(ModItems.CRYSTALS.get(i).get()), 1234567L)); all.add(EnergyCrystalItem.charged(new ItemStack(ModItems.CRYSTALS.get(i).get()))); all.add(new ItemStack(ModItems.CRYSTALS.get(i).get())); }
        for (int i = 1; i <= 7; i++) { ItemStack s = new ItemStack(ModItems.STAR_REACTOR.get()); s.set(ModDataComponents.STAR.get(), new ModDataComponents.Star(5, i)); all.add(s); }
        for (EteMaterial m : EteMaterial.all()) for (ToolType k : ToolType.values()) all.add(ToolBuilder.buildTool(k, m, m, reg));
        for (EteMaterial m : EteMaterial.all()) if (ArmorStats.hasArmor(m)) for (ArmorPiece p : ArmorPiece.values()) all.add(ToolBuilder.buildArmor(p, m, reg));
        for (EteMaterial m : EteMaterial.all()) for (PartType p : PartType.values()) all.add(ToolBuilder.buildPart(p, m, 1));
        all.removeIf(ItemStack::isEmpty); return all;
    }
    static void store(GameTestHelper t) {
        var s = com.captaincody.easystorageexpanded.registry.ModBlocks.TERMINAL.get().defaultBlockState(); t.setBlock(AT, s); t.setBlock(AT.relative(TerminalBlock.directionToOtherHalf(s)), s.setValue(TerminalBlock.PART, TerminalPart.HOLDER));
        var be = t.getBlockEntity(AT, TerminalBlockEntity.class); be.install(new ItemStack(com.captaincody.easystorageexpanded.registry.ModItems.CRYSTALS.get(5).get()));
        List<ItemStack> all = things(t); Set<ItemResource> kinds = new HashSet<>(); all.forEach(x -> kinds.add(ItemResource.of(x)));
        for (ItemResource r : kinds) t.assertTrue(be.items().insertNow(r, 1) == 1, "stores " + r);
        t.assertTrue(be.items().types() == kinds.size(), "each its own type: " + be.items().types() + " of " + kinds.size());
        for (ItemResource r : kinds) t.assertTrue(be.items().amountOf(r) == 1 && be.items().extractNow(r, 1) == 1, "comes back the same " + r);
        CableTests.log("TRIO store: {} different tools, armor, parts, crystals and stars went in and came back", kinds.size()); t.succeed();
    }
    static void mine(GameTestHelper t) {
        List<String> bad = new ArrayList<>(); var reg = t.getLevel().registryAccess(); int n = 0;
        for (Block b : BuiltInRegistries.BLOCK) { String ns = BuiltInRegistries.BLOCK.getKey(b).getNamespace(); if (!ns.equals("easyenergyexpanded") && !ns.equals("easystorageexpanded")) continue; BlockState s = b.defaultBlockState();
            for (EteMaterial m : EteMaterial.all()) { ItemStack pick = ToolBuilder.buildTool(ToolType.PICKAXE, m, m, reg); if (pick.isEmpty()) continue; n++;
                if (!pick.isCorrectToolForDrops(s) && s.requiresCorrectToolForDrops() || pick.getDestroySpeed(s) <= 1) bad.add(m.id() + " pickaxe on " + b); } }
        CableTests.log("TRIO mine: {} pairs, slow or no drops: {}", n, bad); t.assertTrue(n > 0 && bad.isEmpty(), "pickaxes work: " + bad); t.succeed();
    }
    static void recipes(GameTestHelper t) {
        var level = t.getLevel(); var manager = level.getServer().getRecipeManager(); int n = 0; List<String> bad = new ArrayList<>();
        for (RecipeHolder<?> h : manager.getRecipes()) { if (!h.id().identifier().getNamespace().startsWith("easy") || !(h.value() instanceof CraftingRecipe)) continue;
            List<ItemStack> grid = new ArrayList<>(); int w, hh;
            if (h.value() instanceof ShapedRecipe r) { w = r.getWidth(); hh = r.getHeight(); for (Optional<Ingredient> i : r.getIngredients()) grid.add(i.map(TrioTests::first).orElse(ItemStack.EMPTY)); }
            else { var list = h.value().placementInfo().ingredients(); if (list.isEmpty()) continue; w = 3; hh = 3; for (int k = 0; k < 9; k++) grid.add(k < list.size() ? first(list.get(k)) : ItemStack.EMPTY); }
            CraftingInput in = CraftingInput.of(w, hh, grid); n++; List<String> hits = new ArrayList<>();
            for (RecipeHolder<?> o : manager.getRecipes()) if (o.value() instanceof CraftingRecipe c && c.matches(in, level)) hits.add(o.id().identifier().toString());
            if (hits.size() != 1) bad.add(h.id().identifier() + " -> " + hits); }
        CableTests.log("TRIO recipes: {} checked, clashes {}", n, bad); t.assertTrue(n > 0 && bad.isEmpty(), "one result each: " + bad); t.succeed();
    }
    static ItemStack first(Ingredient i) { return new ItemStack(i.items().findFirst().orElseThrow()); }
    /** Water and boosters out of our own storage: its holder half beside a star through a chest-like capability. */
    static void boosters(GameTestHelper t) {
        t.setBlock(AT, ModBlocks.STAR_REACTOR.get()); var items = t.getLevel().getCapability(Capabilities.Item.BLOCK, t.absolutePos(AT), Direction.UP);
        t.assertTrue(items != null, "star takes items"); for (ItemStack s : things(t)) { boolean ok = false; for (int i = 0; i < items.size(); i++) ok |= items.isValid(i, ItemResource.of(s)); t.assertFalse(ok, "a star doesn't burn " + s); } t.succeed();
    }
}
