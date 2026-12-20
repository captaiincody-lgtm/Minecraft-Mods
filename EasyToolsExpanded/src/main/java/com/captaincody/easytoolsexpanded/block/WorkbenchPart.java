package com.captaincody.easytoolsexpanded.block;

import net.minecraft.util.StringRepresentable;

/**
 * Which half of the 2-block-wide Workbench a block is.
 * MAIN is where the player placed it (and the only half that drops the item);
 * SIDE is the half placed automatically to the player's right.
 */
public enum WorkbenchPart implements StringRepresentable {
    MAIN("main"),
    SIDE("side");

    private final String name;

    WorkbenchPart(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
