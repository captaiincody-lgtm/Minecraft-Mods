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
    ROD("rod", null),
    /** Not a tool part: goes on armor in the assembly slots. */
    PLATE("plate", null);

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

    public Item item() {
        return switch (this) {
            case PICKAXE_HEAD -> ModItems.PICKAXE_HEAD.get();
            case AXE_HEAD -> ModItems.AXE_HEAD.get();
            case SHOVEL_HEAD -> ModItems.SHOVEL_HEAD.get();
            case SWORD_BLADE -> ModItems.SWORD_BLADE.get();
            case HOE_HEAD -> ModItems.HOE_HEAD.get();
            case DRILL_HEAD -> ModItems.DRILL_HEAD.get();
            case COMBI_HEAD -> ModItems.COMBI_HEAD.get();
            case ROD -> ModItems.ROD.get();
            case PLATE -> ModItems.PLATE.get();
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
