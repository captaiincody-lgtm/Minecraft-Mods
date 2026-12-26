package com.captaincody.easystorageexpanded.client.guide;

import java.util.ArrayList;
import java.util.List;

import com.captaincody.easystorageexpanded.storage.StoreType;
import com.google.gson.JsonObject;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The parts of the guide that are made from the mod's own numbers. Each list stays together on a page. */
final class GuideTables {
    private GuideTables() {}

    static List<List<GuideElement>> build(JsonObject block, GuideLayout layout) {
        return switch (block.get("type").getAsString()) {
            case "upgrades" -> upgrades(layout);
            case "tiers" -> List.of(tiers(block.get("of").getAsString().equals("tanks") ? StoreType.FLUID : StoreType.ITEM));
            default -> throw new IllegalArgumentException("Unknown block type");
        };
    }

    /** What makes each tier from the one before. */
    private static List<List<GuideElement>> upgrades(GuideLayout layout) {
        List<List<GuideElement>> lines = new ArrayList<>();
        for (int tier = 1; tier < StoreType.MAX_TIER; tier++) {
            StoreType.Upgrade upgrade = StoreType.nextUpgrade(tier);
            ItemStack icon = new ItemStack(upgrade.example());
            lines.add(List.of(layout.itemLine(icon, GuideValues.tr("upgrade", GuideValues.roman(tier + 1), upgrade.count(), icon.getHoverName())),
                    new GuideElement.Gap(2)));
        }
        return lines;
    }

    private static List<GuideElement> tiers(int kind) {
        List<GuideElement> rows = new ArrayList<>();
        rows.add(row(true, GuideValues.tr("table.tier"), GuideValues.tr("table.types"),
                GuideValues.tr(kind == StoreType.ITEM ? "table.stacks" : "table.buckets")));
        for (int tier = 1; tier <= StoreType.MAX_TIER; tier++) {
            rows.add(row(false, Component.literal(GuideValues.roman(tier)), Component.literal(GuideValues.number(StoreType.maxTypes(kind, tier))),
                    Component.literal(GuideValues.number(StoreType.unitsPerType(kind, tier)))));
        }
        rows.add(new GuideElement.Gap(5));
        return rows;
    }

    private static GuideElement row(boolean header, Component... cells) {
        return new GuideElement.Row(List.of(cells), header);
    }
}
