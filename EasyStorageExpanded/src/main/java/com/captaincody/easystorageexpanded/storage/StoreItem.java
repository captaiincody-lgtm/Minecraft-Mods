package com.captaincody.easystorageexpanded.storage;

import java.util.UUID;
import java.util.function.Consumer;

import com.captaincody.easystorageexpanded.registry.ModDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.transfer.resource.Resource;

/** A storage crystal, fluid tank or gas tank. Crafting it up a tier keeps its data, and so its contents. */
public class StoreItem extends Item {
    public static final int MAX_NAME = 32;

    private final int kind;
    private final int tier;

    public StoreItem(Properties properties, int kind, int tier) {
        super(properties);
        this.kind = kind;
        this.tier = tier;
    }

    public int kind() {
        return this.kind;
    }

    public int tier() {
        return this.tier;
    }

    public static boolean isKind(ItemStack stack, int kind) {
        return stack.getItem() instanceof StoreItem item && item.kind == kind;
    }

    /** The upgrade a crystal or tank needs next, or null for the top tier and anything else. */
    public static StoreType.Upgrade nextUpgrade(ItemStack stack) {
        return stack.getItem() instanceof StoreItem item ? StoreType.nextUpgrade(item.tier) : null;
    }

    /** Opens the contents of a crystal or tank, giving a new one its own save entry. Null if the stack isn't one. */
    @SuppressWarnings("unchecked")
    public static <T extends Resource> ResourceStore<T> open(MinecraftServer server, ItemStack stack) {
        if (!(stack.getItem() instanceof StoreItem item)) {
            return null;
        }
        StoreType<Resource> type = StoreType.byKind(item.kind);
        if (type == null) {
            return null;
        }
        UUID id = stack.get(ModDataComponents.STORE_ID.get());
        if (id == null) {
            id = UUID.randomUUID();
            stack.set(ModDataComponents.STORE_ID.get(), id);
        }
        ResourceStore<Resource> store = StoreData.get(server, type, id);
        store.setTier(item.tier);
        return (ResourceStore<T>) store;
    }

    /** The name a player gave it, or an empty string. */
    public static String customName(ItemStack stack) {
        Component name = stack.get(DataComponents.CUSTOM_NAME);
        return name == null ? "" : name.getString();
    }

    /** Renames a crystal or tank, as an anvil would. Without a name it goes back to its own. */
    public static void rename(ItemStack stack, String name) {
        String clean = StringUtil.filterText(name).strip();
        if (clean.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_NAME);
        } else {
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(clean.substring(0, Math.min(clean.length(), MAX_NAME))));
        }
    }

    /** Writes how full it is onto the stack, for the tooltip. */
    public static void updateSummary(ItemStack stack, ResourceStore<?> store) {
        if (store != null && stack.getItem() instanceof StoreItem) {
            stack.set(ModDataComponents.SUMMARY.get(), new ModDataComponents.Summary(store.types(), store.total()));
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        String key = "tooltip.easystorageexpanded." + (this.kind == StoreType.ITEM ? "crystal" : this.kind == StoreType.FLUID ? "fluid" : "gas");
        String types = String.format("%,d", StoreType.maxTypes(this.kind, this.tier));
        lines.accept(Component.translatable(key, types,
                String.format("%,d", StoreType.unitsPerType(this.kind, this.tier))).withStyle(ChatFormatting.GRAY));
        ModDataComponents.Summary summary = stack.get(ModDataComponents.SUMMARY.get());
        if (summary != null) {
            long amount = this.kind == StoreType.ITEM ? summary.amount() : summary.amount() / 1000;
            lines.accept(Component.translatable(key + ".used", String.format("%,d", summary.types()), types,
                    String.format("%,d", amount)).withStyle(ChatFormatting.AQUA));
        }
    }
}
