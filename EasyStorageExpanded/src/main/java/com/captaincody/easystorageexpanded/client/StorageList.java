package com.captaincody.easystorageexpanded.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

import com.captaincody.easystorageexpanded.menu.DriveStats;
import com.captaincody.easystorageexpanded.menu.TerminalMenu;
import com.captaincody.easystorageexpanded.storage.EmcSupport;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;

/** The stored items as the terminal's screen lists them: searched, filtered and in order. */
public final class StorageList {
    record Stored(ItemResource item, ItemStack icon, String name, String mod, long emc) {}

    public enum Sort {
        NAME, AMOUNT, NEWEST, OLDEST, MOD, EMC;

        String key() {
            return "sort." + this.name().toLowerCase(Locale.ROOT);
        }

        /** Newest and oldest are each other's opposite already. */
        boolean canTurn() {
            return this != NEWEST && this != OLDEST;
        }

        boolean isAvailable() {
            return this != EMC || EmcSupport.isLoaded();
        }

        /** Whether the order depends on more than which items there are. */
        private boolean needsAmounts() {
            return this == AMOUNT || this == NEWEST || this == OLDEST;
        }
    }

    enum Show {
        ALL(stack -> true),
        BLOCKS(stack -> stack.getItem() instanceof BlockItem),
        GEAR(stack -> stack.isDamageableItem() || stack.has(DataComponents.TOOL) || stack.has(DataComponents.WEAPON)),
        FOOD(stack -> stack.has(DataComponents.FOOD)),
        ENCHANTED(stack -> stack.isEnchanted() || !stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS,
                net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY).isEmpty()),
        /** At least nine tenths of what fits, so it needs an upgrade or some use. */
        NEARLY_FULL(stack -> true);

        private final Predicate<ItemStack> test;

        Show(Predicate<ItemStack> test) {
            this.test = test;
        }

        String key() {
            return "show." + this.name().toLowerCase(Locale.ROOT);
        }
    }

    // The order is kept between games. What is hidden is not, so nothing seems lost the next day.
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.EnumValue<Sort> SORT = BUILDER.comment("How the terminal lists stored items").defineEnum("sort", Sort.NAME);
    private static final ModConfigSpec.BooleanValue TURNED = BUILDER.comment("List them the other way around").define("reversed", false);
    public static final ModConfigSpec CONFIG = BUILDER.build();

    /** From this many types on, the list is put in order at most twice a second. */
    private static final int LARGE = 4000;

    private final TerminalMenu menu;
    private final Map<Resource, Stored> known = new HashMap<>();
    private List<Stored> visible = List.of();
    private Show show = Show.ALL;
    private String query = "";
    private int builtTick;
    private int builtVersion = -1;

    StorageList(TerminalMenu menu) {
        this.menu = menu;
    }

    static Sort sort() {
        Sort sort = SORT.get();
        return sort.isAvailable() ? sort : Sort.NAME;
    }

    static boolean isTurned() {
        return TURNED.get() && sort().canTurn();
    }

    /** Choosing the same order again turns it around. */
    void setSort(Sort sort) {
        TURNED.set(sort == sort() && sort.canTurn() && !TURNED.get());
        SORT.set(sort);
        CONFIG.save();
        this.changed();
    }

    Show show() {
        return this.show;
    }

    void setShow(Show show) {
        this.show = show;
        this.changed();
    }

    void search(String text) {
        this.query = text.trim().toLowerCase(Locale.ROOT);
        this.changed();
    }

    void changed() {
        this.builtVersion = -1;
    }

    List<Stored> visible() {
        return this.visible;
    }

    long amount(Stored stored) {
        return this.menu.shownItems().getOrDefault(stored.item(), 0L);
    }

    /** The most of one item that fits in the crystals that show. */
    long capacity(Stored stored) {
        long capacity = 0;
        for (DriveStats.Drive drive : this.menu.visibleCrystals()) {
            capacity += StoreType.ITEMS.capacity(stored.item(), drive.tier());
        }
        return capacity;
    }

    /** Makes the list again when something changed that matters to it. */
    void update(int tick) {
        boolean amounts = sort().needsAmounts() || this.show == Show.NEARLY_FULL;
        int version = amounts ? this.menu.shownVersion() : this.menu.kindsVersion();
        boolean asked = this.builtVersion < 0;
        if (this.builtVersion == version || !asked && this.known.size() > LARGE && tick - this.builtTick < 10) {
            return;
        }
        this.builtVersion = version;
        this.builtTick = tick;
        this.known.keySet().retainAll(this.menu.shown(StoreType.ITEM).keySet());
        List<DriveStats.Drive> crystals = this.menu.visibleCrystals();
        List<Stored> list = new ArrayList<>();
        this.menu.shownItems().forEach((resource, amount) -> {
            Stored stored = this.known.computeIfAbsent(resource, StorageList::describe);
            if (this.show.test.test(stored.icon()) && this.isFound(stored) && (this.show != Show.NEARLY_FULL || isNearlyFull(stored, amount, crystals))) {
                list.add(stored);
            }
        });
        list.sort(this.order());
        this.visible = list;
    }

    private static Stored describe(Resource resource) {
        ItemResource item = (ItemResource) resource;
        ItemStack icon = item.toStack();
        return new Stored(item, icon, icon.getHoverName().getString(),
                BuiltInRegistries.ITEM.getKey(item.getItem()).getNamespace(), EmcSupport.value(icon));
    }

    private static boolean isNearlyFull(Stored stored, long amount, List<DriveStats.Drive> crystals) {
        double capacity = 0;
        for (DriveStats.Drive drive : crystals) {
            capacity += StoreType.ITEMS.capacity(stored.item(), drive.tier());
        }
        return amount >= capacity * 0.9;
    }

    /** Plain text looks at names, @ at mods and # at item tags. */
    private boolean isFound(Stored stored) {
        if (this.query.startsWith("@")) {
            return stored.mod().contains(this.query.substring(1));
        }
        if (this.query.startsWith("#")) {
            String tag = this.query.substring(1);
            return BuiltInRegistries.ITEM.wrapAsHolder(stored.item().getItem()).tags().anyMatch(key -> key.location().toString().contains(tag));
        }
        return stored.name().toLowerCase(Locale.ROOT).contains(this.query);
    }

    private Comparator<Stored> order() {
        Comparator<Stored> byName = Comparator.comparing(Stored::name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(stored -> stored.item().hashCode());
        Comparator<Stored> order = switch (sort()) {
            case NAME -> byName;
            case AMOUNT -> Comparator.comparingLong(this::amount).reversed();
            case NEWEST -> Comparator.comparingLong((Stored stored) -> this.menu.addedAt(stored.item())).reversed();
            case OLDEST -> Comparator.comparingLong(stored -> this.menu.addedAt(stored.item()));
            case MOD -> Comparator.comparing(Stored::mod);
            case EMC -> Comparator.comparingLong(Stored::emc).reversed();
        };
        return (isTurned() ? order.reversed() : order).thenComparing(byName);
    }
}
