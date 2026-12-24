package com.captaincody.easytoolsexpanded.item;

import com.captaincody.easytoolsexpanded.tool.Gem;

import net.minecraft.world.item.Item;

/** A gem to slot into a tool, weapon or armor piece at the Tool Bench. */
public class GemItem extends Item {
    private final Gem gem;

    public GemItem(Gem gem, Properties properties) {
        super(properties);
        this.gem = gem;
    }

    public Gem gem() {
        return this.gem;
    }
}
