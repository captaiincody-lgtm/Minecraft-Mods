package com.captaincody.easytoolsexpanded.tool;

import com.captaincody.easytoolsexpanded.registry.ModItems;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Tool parts crafted in the Workbench grid. Heads decide the tool type; the rod is shared by all tools. */
public enum PartType {
    PICKAXE_HEAD("pickaxe_head", ToolType.PICKAXE),
    AXE_HEAD("axe_head", ToolType.AXE),
    SHOVEL_HEAD("shovel_head", ToolType.SHOVEL),
    SWORD_BLADE("sword_blade", ToolType.SWORD),
    HOE_HEAD("hoe_head", ToolType.HOE),
    DRILL_HEAD("drill_head", ToolType.DRILL),
    COMBI_HEAD("combi_head", ToolType.COMBI),
    LONGSWORD_BLADE("longsword_blade", ToolType.LONGSWORD),
    RAPIER_BLADE("rapier_blade", ToolType.RAPIER),
    DAGGER_BLADE("dagger_blade", ToolType.DAGGER),
    CLAYMORE_BLADE("claymore_blade", ToolType.CLAYMORE),
    POLEARM_HEAD("polearm_head", ToolType.POLEARM),
    /** Goes together with plain string instead of a rod. */
    BOW_HANDLE("bow_handle", ToolType.BOW),
    /** Goes together with plain string instead of a rod. */
    SLINGSHOT_FRAME("slingshot_frame", ToolType.SLINGSHOT),
    ROD("rod", null),
    /** Not a tool part: goes on armor in the assembly slots. */
    PLATE("plate", null),
    /** Slingshot ammo. */
    PEBBLE("pebble", null),
    /** Bow ammo: a material head on a stick and feather. */
    ARROW("arrow", null);

    private final String id;
    private final ToolType tool;

    PartType(String id, ToolType tool) {
        this.id = id;
        this.tool = tool;
    }

    public String id() {
        return this.id;
    }

    /** The tool this head makes, or null for the rod. */
    public ToolType tool() {
        return this.tool;
    }

    public boolean isHead() {
        return this.tool != null;
    }

    /** Whether this head is finished with string rather than a rod (bows and slingshots). */
    public boolean takesString() {
        return this.tool != null && this.tool.isRanged();
    }

    public boolean isAmmo() {
        return this == PEBBLE || this == ARROW;
    }

    /** How many one craft makes. (Rods depend on what they're made from: see {@link EteMaterial#rodYield}.) */
    public int craftCount() {
        return switch (this) {
            case PEBBLE -> 24;
            case ARROW -> 8;
            default -> 1;
        };
    }

    public Item item() {
        return switch (this) {
            case PICKAXE_HEAD -> ModItems.PICKAXE_HEAD.get();
            case AXE_HEAD -> ModItems.AXE_HEAD.get();
            case SHOVEL_HEAD -> ModItems.SHOVEL_HEAD.get();
            case SWORD_BLADE -> ModItems.SWORD_BLADE.get();
            case HOE_HEAD -> ModItems.HOE_HEAD.get();
            case DRILL_HEAD -> ModItems.DRILL_HEAD.get();
            case COMBI_HEAD -> ModItems.COMBI_HEAD.get();
            case LONGSWORD_BLADE -> ModItems.LONGSWORD_BLADE.get();
            case RAPIER_BLADE -> ModItems.RAPIER_BLADE.get();
            case DAGGER_BLADE -> ModItems.DAGGER_BLADE.get();
            case CLAYMORE_BLADE -> ModItems.CLAYMORE_BLADE.get();
            case POLEARM_HEAD -> ModItems.POLEARM_HEAD.get();
            case BOW_HANDLE -> ModItems.BOW_HANDLE.get();
            case SLINGSHOT_FRAME -> ModItems.SLINGSHOT_FRAME.get();
            case ROD -> ModItems.ROD.get();
            case PLATE -> ModItems.PLATE.get();
            case PEBBLE -> ModItems.PEBBLE.get();
            case ARROW -> ModItems.ARROW.get();
        };
    }

    public static PartType of(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (PartType type : values()) {
            if (stack.is(type.item())) {
                return type;
            }
        }
        return null;
    }
}
