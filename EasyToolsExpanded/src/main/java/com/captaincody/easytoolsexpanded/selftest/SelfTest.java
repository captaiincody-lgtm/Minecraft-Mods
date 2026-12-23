package com.captaincody.easytoolsexpanded.selftest;

import java.util.*;
import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.block.*;
import com.captaincody.easytoolsexpanded.menu.WorkbenchMenu;
import com.captaincody.easytoolsexpanded.registry.*;
import com.captaincody.easytoolsexpanded.tool.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = EasyToolsExpanded.MODID)
public final class SelfTest {
    static int t = 0; static ServerPlayer p; static Zombie z; static ItemStack held; static int minedStart;
    static void log(String s, Object... a) { EasyToolsExpanded.LOGGER.info("SELFTEST " + s, a); }
    static EteMaterial m(String id) { return EteMaterial.byId(id).orElseThrow(); }
    static ItemStack tool(ToolType type, String mat) { return ToolBuilder.buildTool(type, m(mat), m("wood"), p.level().registryAccess()); }
    static ItemStack gem(GemType g, int tier) { return new ItemStack(ModItems.gem(new Gem(g, tier))); }
    static ItemStack lvl(ItemStack s, int level) { s.set(ModDataComponents.XP.get(), Leveling.xpAt(level)); return s; }
    static ItemStack with(ItemStack s, GemType g, int tier) { Gems.set(s, 0, new Gem(g, tier), p.level().registryAccess()); return s; }
    static void hand(ItemStack s) { p.setItemInHand(InteractionHand.MAIN_HAND, s); }
    static int count(Item i) { int n = 0; for (int k = 0; k < p.getInventory().getContainerSize(); k++) if (p.getInventory().getItem(k).is(i)) n += p.getInventory().getItem(k).getCount(); return n; }
    static Zombie zombie(double x, double zz) {
        Zombie e = new Zombie(EntityType.ZOMBIE, p.level());
        e.setNoAi(true); e.setPos(x, p.getY(), zz); e.setYRot(180); e.setYHeadRot(180); e.setSilent(true); e.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.STONE_BUTTON));
        e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); e.setHealth(1000); p.level().addFreshEntity(e); return e;
    }
    static void select(int slot) { p.getInventory().setSelectedSlot(slot); p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket(slot)); }
    static WorkbenchMenu open() {
        BlockPos at = p.blockPosition().offset(1, 0, 3);
        WorkbenchBlockEntity be = (WorkbenchBlockEntity) p.level().getBlockEntity(at);
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new WorkbenchMenu(id, inv, ContainerLevelAccess.create(p.level(), at), be), Component.translatable("container.easytoolsexpanded.workbench")));
        return (WorkbenchMenu) p.containerMenu;
    }
    static String gems(WorkbenchMenu w) { StringBuilder s = new StringBuilder(); for (int i = 0; i < 5; i++) { ItemStack g = w.getSlot(WorkbenchMenu.GEM_START + i).getItem(); s.append(g.isEmpty() ? "-" : g.getHoverName().getString()).append(" | "); } return s.toString(); }
    static void tower() { BlockPos b = BlockPos.containing(20.5, -60, 20.5);
        for (int y = 0; y < 60; y++) for (int x = -1; x <= 1; x++) for (int q = -1; q <= 1; q++) p.level().setBlockAndUpdate(b.offset(x, y, q), Blocks.STONE.defaultBlockState());
        p.connection.teleport(20.5, 0, 20.5, 0, 90); }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post e) { try { step(e); } catch (Throwable x) { EasyToolsExpanded.LOGGER.error("SELFTEST FAILED at " + t, x); } }
    static void step(ServerTickEvent.Post e) {
        if (p == null) { if (e.getServer().getPlayerList().getPlayers().isEmpty()) return; p = e.getServer().getPlayerList().getPlayers().get(0); log("player joined"); }
        t++;
        ServerLevel level = p.level(); var reg = level.registryAccess();

        if (t == 40) {
            p.setGameMode(GameType.SURVIVAL); p.setInvulnerable(true); p.connection.teleport(0.5, p.getY(), 0.5, 0, 0);
            Item[] in = {Items.OAK_PLANKS, Items.COBBLESTONE, Items.COPPER_INGOT, Items.IRON_INGOT, ModItems.STEEL_INGOT.get(), Items.DIAMOND, Items.NETHERITE_INGOT, ModItems.MITHRIL_INGOT.get(), ModItems.ADAMANT_INGOT.get(), ModItems.DRAGONSTEEL_INGOT.get(), Items.GOLD_INGOT};
            for (Item i : in) { ItemStack a = grid(i, ".X.", "X.X", "..."), b = grid(i, "...", ".X.", "X.X"), c = grid(i, ".X.", ".s.", ".f."); log("{}: {} x{} / {} x{} / {} x{} dmg x{} arrowtag {}", i, a.getHoverName().getString(), a.getCount(), b.getHoverName().getString(), b.getCount(), c.getHoverName().getString(), c.getCount(), ToolBuilder.ammoMultiplier(c), c.is(net.minecraft.tags.ItemTags.ARROWS)); }
            String[][] old = {{"XXX","...","..."},{"XX.","X..","..."},{"...",".X.","..."},{".X.",".X.","..."},{"XX.","...","..."},{".X.","XXX","X.X"},{".X.",".X.",".X."},{"..X",".X.","X.."},{".X.","X..","..."},{"XX.","XX.","XX."},{".X.","XXX","..."},{".X.","X..",".X."},{"X.X",".X.",".X."},{"...",".X.",".X."},{"XX.","XX.","..."},{"XXX","X.X","..."},{"...","X.X","X.X"},{".s.",".X.",".f."},{"X.X","...","..."}};
            StringBuilder o = new StringBuilder(); for (String[] r : old) o.append(grid(Items.IRON_INGOT, r).getHoverName().getString()).append(", "); log("other shapes: {}", o);
        }
        if (t == 60) {
            BlockPos b = p.blockPosition().offset(3, 0, 3);
            Object[][] jobs = {{ToolType.PICKAXE, Blocks.STONE}, {ToolType.PICKAXE, Blocks.DIRT}, {ToolType.PICKAXE, Blocks.OAK_LOG}, {ToolType.AXE, Blocks.OAK_LOG}, {ToolType.AXE, Blocks.STONE}, {ToolType.SHOVEL, Blocks.DIRT}, {ToolType.HOE, Blocks.HAY_BLOCK}, {ToolType.COMBI, Blocks.STONE}, {ToolType.COMBI, Blocks.OAK_LOG}, {ToolType.COMBI, Blocks.DIRT}, {ToolType.SWORD, Blocks.STONE}, {ToolType.PICKAXE, Blocks.TORCH}};
            for (Object[] j : jobs) { ItemStack s = tool((ToolType) j[0], "iron"); hand(s); level.setBlockAndUpdate(b, ((Block) j[1]).defaultBlockState()); p.gameMode.destroyBlock(b); log("mine {} with {}: xp {} wear {}", ((Block) j[1]).getName().getString(), ((ToolType) j[0]).id(), Leveling.xp(p.getMainHandItem()), p.getMainHandItem().getDamageValue()); }
            hand(tool(ToolType.DRILL, "iron")); for (int x = -1; x <= 1; x++) for (int y = 0; y < 3; y++) level.setBlockAndUpdate(p.blockPosition().offset(x, y, 3), Blocks.STONE.defaultBlockState());
            p.gameMode.destroyBlock(p.blockPosition().offset(0, 1, 3)); log("drill 3x3: xp {}", Leveling.xp(p.getMainHandItem()));
            Object[][] uses = {{ToolType.AXE, Blocks.OAK_LOG}, {ToolType.SHOVEL, Blocks.GRASS_BLOCK}, {ToolType.HOE, Blocks.GRASS_BLOCK}, {ToolType.COMBI, Blocks.OAK_LOG}, {ToolType.COMBI, Blocks.GRASS_BLOCK}, {ToolType.AXE, Blocks.STONE}, {ToolType.PICKAXE, Blocks.STONE}, {ToolType.COMBI, Blocks.GRASS_BLOCK, true}};
            for (Object[] j : uses) { hand(tool((ToolType) j[0], "iron")); level.setBlockAndUpdate(b, ((Block) j[1]).defaultBlockState());
                p.setShiftKeyDown(j.length > 2); var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(b).add(0, .5, 0), net.minecraft.core.Direction.UP, b, false);
                p.gameMode.useItemOn(p, level, p.getMainHandItem(), InteractionHand.MAIN_HAND, hit); log("use {} on {}: now {} xp {} wear {}", ((ToolType) j[0]).id(), ((Block) j[1]).getName().getString(), level.getBlockState(b).getBlock().getName().getString(), Leveling.xp(p.getMainHandItem()), p.getMainHandItem().getDamageValue()); }
            level.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
            // bench wall, all four ways round
            for (net.minecraft.core.Direction f : net.minecraft.core.Direction.Plane.HORIZONTAL) { BlockPos at = new BlockPos(30, level.getMinY() + 10, 30);
                var st = ModBlocks.WORKBENCH.get().defaultBlockState().setValue(WorkbenchBlock.FACING, f); level.setBlock(at, st, 2); BlockPos side = at.relative(WorkbenchBlock.directionToOtherHalf(st)); level.setBlock(side, st.setValue(WorkbenchBlock.PART, WorkbenchPart.SIDE), 2);
                for (BlockPos q : new BlockPos[] {at, side}) { String r = ""; for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) { Zombie w = new Zombie(EntityType.ZOMBIE, level); w.setNoGravity(true); double cx = q.getX() + .5 + f.getStepX() * .2, cz = q.getZ() + .5 + f.getStepZ() * .2; w.setPos(cx, q.getY() + .95, cz);
                    w.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(d.getStepX() * 2, 0, d.getStepZ() * 2)); r += d + " " + String.format("%.2f", Math.abs(w.getX() - cx) + Math.abs(w.getZ() - cz)) + (d == f.getOpposite() ? " (wall)" : "") + ", "; }
                    log("bench facing {} {}: walked {}", f, q.equals(at) ? "main" : "side", r); }
                level.setBlock(at, Blocks.AIR.defaultBlockState(), 2); level.setBlock(side, Blocks.AIR.defaultBlockState(), 2); }
            p.setShiftKeyDown(false); z = zombie(0.5, 3.0); z.getAttribute(Attributes.ARMOR).setBaseValue(0); z.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 9999));
        }
        ToolType[] hitters = {ToolType.PICKAXE, ToolType.AXE, ToolType.SHOVEL, ToolType.HOE, ToolType.DRILL, ToolType.COMBI, ToolType.SWORD, ToolType.DAGGER};
        if (t >= 80 && t < 80 + hitters.length * 20) { int k = (t - 80) / 20; if (t % 20 == 0) { z.setHealth(1000); z.invulnerableTime = 0; hand(tool(hitters[k], "iron")); } if (t % 20 == 15) { p.attack(z); log("hit with {}: dealt {} xp {} wear {}", hitters[k].id(), 1000 - z.getHealth(), Leveling.xp(p.getMainHandItem()), p.getMainHandItem().getDamageValue()); } }
        if (t == 250) {
            for (ToolType ty : new ToolType[] {ToolType.BOW, ToolType.SLINGSHOT}) for (Item extra : new Item[] {Items.AIR, Items.COBBLESTONE}) {
                p.getInventory().clearContent(); ItemStack s = tool(ty, "iron"); hand(s); if (extra != Items.AIR) p.getInventory().setItem(8, new ItemStack(extra, 5));
                var r = s.use(level, p, InteractionHand.MAIN_HAND); boolean drawing = p.isUsingItem(); p.stopUsingItem(); boolean fired = s.getItem().releaseUsing(s, level, p, s.getUseDuration(p) - 25); int n = level.getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class, p.getBoundingBox().inflate(8)).size();
                log("dry fire {} with {}: use {} drawing {} released {} projectiles {} wear {} xp {} cobble left {}", ty.id(), extra, r.getClass().getSimpleName(), drawing, fired, n, s.getDamageValue(), Leveling.xp(s), count(Items.COBBLESTONE)); }
            ItemStack br = tool(ToolType.BOW, "iron"); ToolBuilder.applyBrokenStats(br); hand(br); log("broken bow use: {} drawing {}", br.use(level, p, InteractionHand.MAIN_HAND).getClass().getSimpleName(), p.isUsingItem());
        }
        String[] ammo = {"vanilla", "wood", "stone", "iron", "diamond", "dragonsteel"};
        if (t >= 260 && t < 260 + 40 * 12) { int k = (t - 260) / 40; boolean bow = k < 6; String a = ammo[k % 6]; int ph = (t - 260) % 40;
            if (ph == 0) { z.setHealth(1000); z.invulnerableTime = 0; p.getInventory().clearContent(); z.setPos(0.5, z.getY(), bow ? 4 : 2.5);
                p.getInventory().setItem(8, a.equals("vanilla") ? new ItemStack(bow ? Items.ARROW : Items.FLINT, 5) : ToolBuilder.buildPart(bow ? PartType.ARROW : PartType.PEBBLE, m(a), 5));
                p.setXRot(0); p.setYRot(0); held = tool(bow ? ToolType.BOW : ToolType.SLINGSHOT, "iron"); hand(held); held.getItem().releaseUsing(held, level, p, held.getUseDuration(p) - 25);
                var shots = level.getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class, p.getBoundingBox().inflate(6)); StringBuilder o = new StringBuilder(); for (var q : shots) { var v = q.getDeltaMovement(); o.append(String.format("(%.0f,%.0f) ", Math.toDegrees(Math.atan2(-v.x, v.z)), Math.toDegrees(Math.atan2(v.y, v.horizontalDistance())))); if (q instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow ar) ar.setCritArrow(false); if (q instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow ar) o.append("pickup ").append(ar.getPickupItemStackOrigin().getHoverName().getString()); } if (k == 0 || k == 3 || k >= 6 && k < 9) log("in flight {}: {}", shots.size(), o); }
            if (ph == 25) log("{} {} ammo: dealt {} xp {} wear {} ammo left {}", bow ? "bow" : "slingshot", a, 1000 - z.getHealth(), Leveling.xp(held), held.getDamageValue(), p.getInventory().getItem(8).getCount()); }
        if (t == 745) { p.getInventory().clearContent(); ItemStack v = new ItemStack(Items.BOW); p.getInventory().setItem(8, ToolBuilder.buildPart(PartType.ARROW, m("iron"), 5)); log("vanilla bow would fire: {}; vanilla crossbow: {}", p.getProjectile(v).getHoverName().getString(), p.getProjectile(new ItemStack(Items.CROSSBOW)).getHoverName().getString()); }
        if (t == 750) { z.discard(); p.getInventory().clearContent(); BlockPos at = p.blockPosition().offset(1, 0, 3); level.setBlockAndUpdate(at, ModBlocks.WORKBENCH.get().defaultBlockState()); ModBlocks.WORKBENCH.get().setPlacedBy(level, at, level.getBlockState(at), p, ItemStack.EMPTY); }
        if (t == 760) { WorkbenchMenu w = open(); String[] ms = {"wood", "stone", "copper", "iron", "steel", "diamond", "netherite", "mithril", "adamant", "dragonsteel", "gold"}; for (int i = 0; i < 11; i++) { p.getInventory().setItem(9 + i, ToolBuilder.buildPart(PartType.PEBBLE, m(ms[i]), 24)); p.getInventory().setItem(20 + i, ToolBuilder.buildPart(PartType.ARROW, m(ms[i]), 8)); }
            p.getInventory().setItem(0, tool(ToolType.BOW, "diamond")); p.getInventory().setItem(1, tool(ToolType.SLINGSHOT, "diamond")); for (int c : new int[] {1, 3, 5}) w.getSlot(c).set(new ItemStack(Items.IRON_INGOT, 4)); w.broadcastChanges(); log("STAGE pebbles"); }
        if (t == 960) { WorkbenchMenu w = (WorkbenchMenu) p.containerMenu; for (int c = 0; c < 9; c++) w.getSlot(c).set(ItemStack.EMPTY); w.getSlot(1).set(new ItemStack(Items.DIAMOND, 4)); w.getSlot(4).set(new ItemStack(Items.STICK, 4)); w.getSlot(7).set(new ItemStack(Items.FEATHER, 4)); w.broadcastChanges(); log("STAGE arrows"); }
        if (t == 1100) { p.closeContainer(); p.getInventory().clearContent(); p.setItemInHand(InteractionHand.MAIN_HAND, tool(ToolType.BOW, "diamond")); p.connection.teleport(0.5, p.getY(), 0.5, 180, 0); log("STAGE bowempty"); }
        if (t == 1240) { p.getInventory().setItem(8, ToolBuilder.buildPart(PartType.ARROW, m("diamond"), 8)); log("STAGE bowloaded"); }
        if (t == 1380) { p.getInventory().clearContent(); hand(tool(ToolType.SLINGSHOT, "diamond")); log("STAGE slingempty"); }
        if (t == 1520) { log("wear after real dry fires {}", p.getMainHandItem().getDamageValue()); p.getInventory().setItem(8, ToolBuilder.buildPart(PartType.PEBBLE, m("dragonsteel"), 8)); }
        if (t == 1540) { ItemStack s = p.getMainHandItem(); s.getItem().releaseUsing(s, level, p, s.getUseDuration(p) - 25); }
        if (t == 1544) { e.getServer().tickRateManager().setFrozen(true); log("STAGE scatter"); }
        if (t == 1700) { e.getServer().tickRateManager().setFrozen(false); p.connection.teleport(1.5, p.getY(), 0.0, 0, 15); log("STAGE bench"); }
        if (t == 1800) log("STAGE end");
    }
    static ItemStack grid(Item i, String... rows) { SimpleContainer c = new SimpleContainer(9); for (int k = 0; k < 9; k++) { char ch = rows[k / 3].charAt(k % 3); c.setItem(k, ch == 'X' ? new ItemStack(i) : ch == 's' ? new ItemStack(Items.STICK) : ch == 'f' ? new ItemStack(Items.FEATHER) : ItemStack.EMPTY); } return PartRecipes.match(c, p.level().registryAccess()); }
}
