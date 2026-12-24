package com.captaincody.easystorageexpanded.block;

import net.minecraft.util.StringRepresentable;

/** SCREEN is where the player placed the terminal and keeps its data. HOLDER is the crystal holder to the player's right. */
public enum TerminalPart implements StringRepresentable {
    SCREEN("screen"),
    HOLDER("holder");

    private final String name;

    TerminalPart(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
