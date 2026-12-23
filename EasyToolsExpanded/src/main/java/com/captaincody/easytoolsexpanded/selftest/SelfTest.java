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
            for (int l : new int[] {1, 2, 9, 10, 25, 50, 99, 100}) { ItemStack s = lvl(tool(ToolType.PICKAXE, "iron"), l); log("level {} at xp {} reads level {} slots {}", l, Leveling.xpAt(l), Leveling.level(s), Leveling.slots(Leveling.level(s))); }
            Item[] mats = {Items.REDSTONE, Items.LAPIS_LAZULI, Items.DIAMOND, Items.EMERALD, Items.QUARTZ, Items.ENDER_PEARL};
            for (int g = 0; g < 6; g++) for (int tier = 1; tier <= 3; tier++) {
                ItemStack in = tier == 1 ? new ItemStack(mats[g]) : gem(GemType.values()[g], tier - 1); ItemStack x = ItemStack.EMPTY;
                CraftingInput ci = CraftingInput.of(3, 3, List.of(x, in, x, in, x, in, x, in, x));
                log("4x {} -> {}", in.getHoverName().getString(), e.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, ci, level).map(r -> r.value().assemble(ci).getHoverName().getString()).orElse("NOTHING"));
            }
        }
        if (t == 60) {
            hand(tool(ToolType.PICKAXE, "iron")); BlockPos b = p.blockPosition().offset(3, 0, 3);
            for (int i = 0; i < 20; i++) { level.setBlockAndUpdate(b, Blocks.STONE.defaultBlockState()); p.gameMode.destroyBlock(b); }
            log("20 stone: xp {} level {} damage {}", Leveling.xp(p.getMainHandItem()), Leveling.level(p.getMainHandItem()), p.getMainHandItem().getDamageValue());
            for (int i = 0; i < 5; i++) { level.setBlockAndUpdate(b, Blocks.TORCH.defaultBlockState()); p.gameMode.destroyBlock(b); }
            log("5 torches: xp {}", Leveling.xp(p.getMainHandItem()));
            hand(tool(ToolType.DRILL, "iron")); for (int x = -1; x <= 1; x++) for (int y = 0; y < 3; y++) level.setBlockAndUpdate(p.blockPosition().offset(x, y, 3), Blocks.STONE.defaultBlockState());
            p.gameMode.destroyBlock(p.blockPosition().offset(0, 1, 3)); log("drill 3x3: xp {}", Leveling.xp(p.getMainHandItem()));
            // stats
            for (ToolType ty : new ToolType[] {ToolType.PICKAXE, ToolType.DRILL, ToolType.COMBI, ToolType.SWORD, ToolType.BOW}) { ItemStack s = tool(ty, "iron"); s.setDamageValue(100); ItemStack a = s.copy();
                with(s, GemType.SPEED, 3); ItemStack d = with(a.copy(), GemType.DURABILITY, 2);
                log("{}: mine {} -> {}, draw {} -> {}, max {} dmg {} -> max {} dmg {}", ty.id(), a.getDestroySpeed(Blocks.STONE.defaultBlockState()), s.getDestroySpeed(Blocks.STONE.defaultBlockState()), ToolBuilder.drawSpeed(a), ToolBuilder.drawSpeed(s), a.getMaxDamage(), a.getDamageValue(), d.getMaxDamage(), d.getDamageValue());
                Gems.set(d, 0, null, reg); Gems.set(s, 0, null, reg); log("  gem out: same as before {} {}", ItemStack.isSameItemSameComponents(a, d), ItemStack.isSameItemSameComponents(a, s)); }
            ItemStack r = with(lvl(tool(ToolType.PICKAXE, "iron"), 10), GemType.DURABILITY, 1); ItemStack r2 = ToolBuilder.swapRod(r, m("steel"), reg); log("rod swap: level {} gems {} max {} -> {}", Leveling.level(r2), Gems.count(r2), r.getMaxDamage(), r2.getMaxDamage());
            // power and reach
            for (ToolType ty : new ToolType[] {ToolType.SWORD, ToolType.CLAYMORE, ToolType.PICKAXE, ToolType.HOE}) for (String mat : new String[] {"iron", "dragonsteel"}) { double[] v = new double[2]; for (int k = 0; k < 2; k++) { ItemStack s = tool(ty, mat); if (k == 1) with(s, GemType.POWER, 3); v[k] = 1; double[] q = {1}; s.getAttributeModifiers().forEach(EquipmentSlotGroup.MAINHAND, (a, mod) -> { if (a.is(Attributes.ATTACK_DAMAGE)) q[0] += mod.amount(); }); v[k] = q[0]; } log("{} {}: damage {} -> power III {} (x{})", mat, ty.id(), v[0], v[1], v[1] / v[0]); }
            for (ToolType ty : new ToolType[] {ToolType.BOW, ToolType.SLINGSHOT}) { ItemStack s = tool(ty, "iron"); log("{}: arrow x{} pebble {} -> power III {} {}", ty.id(), ToolBuilder.arrowDamageMultiplier(s), ToolBuilder.pebbleDamage(s), ToolBuilder.arrowDamageMultiplier(with(s, GemType.POWER, 3)), ToolBuilder.pebbleDamage(s));
                log("  takes reach {} power {}; pickaxe takes reach {}", Gems.fits(tool(ty, "iron"), 0, new Gem(GemType.REACH, 1)), Gems.fits(tool(ty, "iron"), 0, new Gem(GemType.POWER, 1)), Gems.fits(tool(ToolType.PICKAXE, "iron"), 0, new Gem(GemType.REACH, 1))); }
            // luck
            var ench = reg.lookupOrThrow(Registries.ENCHANTMENT); ItemStack l = with(tool(ToolType.PICKAXE, "diamond"), GemType.LUCK, 3), n = tool(ToolType.PICKAXE, "diamond");
            log("luck III: fortune {} looting {}; plain {}", l.getEnchantmentLevel(ench.getOrThrow(Enchantments.FORTUNE)), l.getEnchantmentLevel(ench.getOrThrow(Enchantments.LOOTING)), n.getEnchantmentLevel(ench.getOrThrow(Enchantments.FORTUNE)));
            for (ItemStack s : new ItemStack[] {n, l}) { int c = 0; for (int i = 0; i < 1000; i++) for (ItemStack q : Block.getDrops(Blocks.DIAMOND_ORE.defaultBlockState(), level, b, null, p, s)) c += q.getCount(); log("1000 diamond ore -> {} diamonds", c); }
            hand(with(tool(ToolType.BOW, "iron"), GemType.LUCK, 2)); log("looting while holding luck II bow: {}", EnchantmentHelper.getEnchantmentLevel(ench.getOrThrow(Enchantments.LOOTING), p));
            z = zombie(0.5, 3.5);
        }
        if (t == 80) { ItemStack pw = with(tool(ToolType.POLEARM, "iron"), GemType.REACH, 3); Gems.set(pw, 1, new Gem(GemType.POWER, 3), reg); hand(pw); }
        if (t == 110) { log("polearm + reach III: hits at {} mines at {} (plain polearm 4.5 / 4.5); damage attribute {}", p.entityInteractionRange(), p.blockInteractionRange(), p.getAttributeValue(Attributes.ATTACK_DAMAGE)); p.attack(z); log("sword hit dealt {} xp {}", 1000 - z.getHealth(), Leveling.xp(p.getMainHandItem()));
            z.setHealth(1000); z.invulnerableTime = 0; ItemStack s = lvl(tool(ToolType.SWORD, "iron"), 10); s.set(ModDataComponents.XP.get(), 310); hand(s); }
        if (t == 140) { p.attack(z); log("level-up hit: level {} slots {}", Leveling.level(p.getMainHandItem()), Leveling.slots(Leveling.level(p.getMainHandItem())));
            z.setHealth(1000); z.invulnerableTime = 0; p.getInventory().setItem(8, new ItemStack(Items.ARROW, 5)); held = with(tool(ToolType.BOW, "iron"), GemType.POWER, 3); hand(held); held.getItem().releaseUsing(held, level, p, held.getUseDuration(p) - 25); }
        if (t == 170) { log("bow dealt {} xp {}", 1000 - z.getHealth(), Leveling.xp(p.getMainHandItem()));
            z.setHealth(1000); z.invulnerableTime = 0; p.getInventory().setItem(8, new ItemStack(Items.COBBLESTONE, 5)); held = tool(ToolType.SLINGSHOT, "iron"); hand(held); held.getItem().releaseUsing(held, level, p, held.getUseDuration(p) - 20); }
        if (t == 200) { log("slingshot dealt {} xp {}", 1000 - z.getHealth(), Leveling.xp(p.getMainHandItem())); z.discard(); p.getInventory().clearContent();
            ItemStack a = with(tool(ToolType.PICKAXE, "iron"), GemType.SELF_REPAIR, 3); a.setDamageValue(50); p.getInventory().setItem(20, a);
            ItemStack b = with(tool(ToolType.PICKAXE, "iron"), GemType.SELF_REPAIR, 3); b.setDamageValue(249); Repairs.onDamage(b, 1, p); p.getInventory().setItem(21, b); }
        if (t == 605) { log("self-repair III after 20 s: damage 50 -> {}; broken one 249 -> {} broken {}", p.getInventory().getItem(20).getDamageValue(), p.getInventory().getItem(21).getDamageValue(), ToolBuilder.isBroken(p.getInventory().getItem(21)));
            p.getInventory().clearContent(); BlockPos at = p.blockPosition().offset(1, 0, 3); level.setBlockAndUpdate(at, ModBlocks.WORKBENCH.get().defaultBlockState()); ModBlocks.WORKBENCH.get().setPlacedBy(level, at, level.getBlockState(at), p, ItemStack.EMPTY);
            // menu, server side
            p.getInventory().setItem(0, lvl(tool(ToolType.PICKAXE, "iron"), 25)); p.getInventory().setItem(1, gem(GemType.SPEED, 1).copyWithCount(8)); p.getInventory().setItem(2, gem(GemType.LUCK, 2)); Item sp = gem(GemType.SPEED, 1).getItem();
            WorkbenchMenu w = open(); w.clickMenuButton(p, WorkbenchMenu.BUTTON_GEMS_TAB);
            w.clicked(42, 0, ContainerInput.QUICK_MOVE, p); log("menu tool in: {} open slots {}", w.getGemTool().getHoverName().getString(), w.openGemSlots());
            for (int i = 0; i < 3; i++) w.clicked(43, 0, ContainerInput.QUICK_MOVE, p); log("3 shift-clicks on 8 speed I: {} left {}", gems(w), count(sp));
            w.clicked(43, 0, ContainerInput.PICKUP, p); w.clicked(WorkbenchMenu.GEM_START + 1, 0, ContainerInput.PICKUP, p); log("click speed I into slot 2: {} carried {}", gems(w), w.getCarried()); w.clicked(43, 0, ContainerInput.PICKUP, p);
            w.clicked(WorkbenchMenu.GEM_START + 1, 1, ContainerInput.SWAP, p); log("hotbar key speed I on slot 2: {}", gems(w));
            p.getInventory().setItem(3, gem(GemType.SPEED, 2)); w.clicked(45, 0, ContainerInput.PICKUP, p); w.clicked(WorkbenchMenu.GEM_START + 1, 0, ContainerInput.PICKUP, p); log("speed II into slot 2: {} carried {}", gems(w), w.getCarried());
            w.clicked(WorkbenchMenu.GEM_START, 0, ContainerInput.PICKUP, p); log("speed II over speed I in slot 1: {} carried {}", gems(w), w.getCarried()); w.clicked(45, 0, ContainerInput.PICKUP, p);
            w.clicked(44, 0, ContainerInput.QUICK_MOVE, p); log("shift-click luck II: {}", gems(w)); w.clicked(WorkbenchMenu.GEM_START, 0, ContainerInput.QUICK_MOVE, p); w.clicked(43, 0, ContainerInput.QUICK_MOVE, p); log("speed II out, speed I in: {}", gems(w));
            { ItemStack two = tool(ToolType.PICKAXE, "iron"); Gems.set(two, 0, new Gem(GemType.SPEED, 2), reg); Gems.set(two, 1, new Gem(GemType.SPEED, 3), reg); log("tool already holding two speed gems mines at {} (one III = 7.8)", two.getDestroySpeed(Blocks.STONE.defaultBlockState())); }
            p.closeContainer(); int tools = count(ModItems.PICKAXE.get()); log("closed: tools {} speed gems loose {}", tools, count(sp));
            for (int i = 0; i < 36; i++) { ItemStack s = p.getInventory().getItem(i); if (!s.isEmpty()) log("  inv {} {} x{} gems {} level {}", i, s.getHoverName().getString(), s.getCount(), Gems.count(s), Leveling.level(s)); }
        }
        if (t == 640) { p.connection.teleport(0.5, -60, 0.5, 0, 0); p.getInventory().clearContent();
            ItemStack a = lvl(tool(ToolType.PICKAXE, "diamond"), 30); a.set(ModDataComponents.XP.get(), Leveling.xpAt(30) + 90); a.setDamageValue(300); p.getInventory().setItem(0, a);
            p.getInventory().setItem(1, gem(GemType.SPEED, 2).copyWithCount(4)); p.getInventory().setItem(2, gem(GemType.LUCK, 1).copyWithCount(4)); p.getInventory().setItem(3, gem(GemType.SELF_REPAIR, 3).copyWithCount(4));
            ItemStack mx = lvl(tool(ToolType.CLAYMORE, "dragonsteel"), 100); GemType[] g = {GemType.SPEED, GemType.LUCK, GemType.DURABILITY, GemType.POWER, GemType.REACH}; for (int i = 0; i < 5; i++) Gems.set(mx, i, new Gem(g[i], 3), reg); p.getInventory().setItem(4, mx);
            p.getInventory().setItem(5, lvl(tool(ToolType.BOW, "diamond"), 50)); int k = 9; for (GemType q : GemType.values()) for (int i = 1; i <= 3; i++) p.getInventory().setItem(k++, gem(q, i)); }
        if (t == 670) open();
        if (t == 690) log("STAGE gui");
        if (t > 690 && t % 20 == 0 && t < 990 && p.containerMenu instanceof WorkbenchMenu w && !w.getGemTool().isEmpty()) log("gui state: {} [{}] carried {}", w.getGemTool().getHoverName().getString(), gems(w), w.getCarried());
        if (t == 1700) { p.closeContainer(); log("STAGE end"); }
    }
}
