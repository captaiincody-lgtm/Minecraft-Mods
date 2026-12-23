package com.captaincody.easytoolsexpanded.tool;

import com.captaincody.easytoolsexpanded.registry.ModDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Tools and weapons gain experience as they are used, and levels unlock gem slots. Only the total experience is
 * stored; the level follows from it.
 *
 * <pre>experience from level L to L + 1 = 10 + 5 * L</pre>
 */
public final class Leveling {
    public static final int MAX_LEVEL = 100;
    /** The level that unlocks each gem slot. A new tool is level 1, so it starts with one. */
    private static final int[] SLOT_LEVELS = {1, 10, 25, 50, 100};
    public static final int MAX_SLOTS = SLOT_LEVELS.length;

    private static final int XP_BASE = 10;
    private static final int XP_PER_LEVEL = 5;

    private Leveling() {}

    /** Total experience at which a level starts. */
    public static int xpAt(int level) {
        return XP_BASE * (level - 1) + XP_PER_LEVEL * level * (level - 1) / 2;
    }

    public static int xp(ItemStack tool) {
        return tool.getOrDefault(ModDataComponents.XP.get(), 0);
    }

    public static int level(ItemStack tool) {
        return levelAt(xp(tool));
    }

    static int levelAt(int xp) {
        int level = 1;
        while (level < MAX_LEVEL && xp >= xpAt(level + 1)) {
            level++;
        }
        return level;
    }

    /** Gem slots open at a level. */
    public static int slots(int level) {
        int slots = 0;
        while (slots < MAX_SLOTS && level >= SLOT_LEVELS[slots]) {
            slots++;
        }
        return slots;
    }

    /** The level that unlocks a slot (0-4). */
    public static int unlockLevel(int slot) {
        return SLOT_LEVELS[slot];
    }

    /** Add experience to a working ETE tool or weapon, and tell the player when it levels up. Server side only. */
    public static void addXp(ItemStack tool, int amount, Player player) {
        if (amount <= 0 || player.level().isClientSide() || !ToolBuilder.isTool(tool) || ToolBuilder.isBroken(tool)) {
            return;
        }
        int before = xp(tool);
        int after = Math.min(xpAt(MAX_LEVEL), before + amount);
        if (after == before) {
            return;
        }
        tool.set(ModDataComponents.XP.get(), after);

        int oldLevel = levelAt(before);
        int newLevel = levelAt(after);
        if (newLevel == oldLevel) {
            return;
        }
        boolean newSlot = slots(newLevel) > slots(oldLevel);
        player.sendOverlayMessage(Component.translatable(
                newSlot ? "message.easytoolsexpanded.new_slot" : "message.easytoolsexpanded.level_up",
                tool.getHoverName(), newLevel).withStyle(newSlot ? ChatFormatting.GOLD : ChatFormatting.GREEN));
        if (newSlot) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.2F);
        }
    }
}
