package com.captaincody.easyenergyexpanded.client.guide;

import java.util.ArrayList;
import java.util.List;

import com.captaincody.easyenergyexpanded.crystal.EnergyCrystalItem;
import com.captaincody.easyenergyexpanded.crystal.Fe;
import com.captaincody.easyenergyexpanded.reactor.CasingShape;
import com.captaincody.easyenergyexpanded.reactor.StarTier;
import com.captaincody.easyenergyexpanded.registry.ModItems;
import com.google.gson.JsonObject;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The parts of the guide that are made from the mod's own numbers. Each list stays together on a page. */
final class GuideTables {
    /** How much of its material every bigger crystal takes. The recipe files say the same. */
    private static final int CRYSTAL_MATERIALS = 4;

    private GuideTables() {}

    static List<List<GuideElement>> build(JsonObject block, GuideLayout layout) {
        return switch (block.get("type").getAsString()) {
            case "heats" -> heats(layout);
            case "stars" -> stars(layout);
            case "boosters" -> boosters(layout);
            case "crystals" -> crystals(block.getAsJsonObject("from"), layout);
            default -> throw new IllegalArgumentException("Unknown block type");
        };
    }

    /** The single block at each heat, and what it costs to get there. */
    private static List<List<GuideElement>> heats(GuideLayout layout) {
        List<List<GuideElement>> lines = new ArrayList<>();
        for (int heat = 1; heat <= StarTier.MAX_HEAT; heat++) {
            String power = Fe.amount(StarTier.power(heat, 1));
            if (heat == 1) {
                lines.add(line(layout, new ItemStack(ModItems.STAR_REACTOR.get()), GuideValues.tr("heat.first", power)));
            } else {
                StarTier.Cost cost = StarTier.next(heat - 1, 1);
                ItemStack icon = new ItemStack(cost.example());
                lines.add(line(layout, icon, GuideValues.tr("heat", heat, power, cost.count(), icon.getHoverName())));
            }
        }
        return lines;
    }

    /** Every star with a casing. */
    private static List<List<GuideElement>> stars(GuideLayout layout) {
        List<List<GuideElement>> stars = new ArrayList<>();
        for (int tier = 2; tier <= StarTier.MAX_TIER; tier++) {
            StarTier.Cost cost = StarTier.next(StarTier.MAX_HEAT, tier - 1);
            ItemStack icon = new ItemStack(cost.example());
            CasingShape shape = CasingShape.of(tier);
            List<GuideElement> star = new ArrayList<>();
            star.add(new GuideElement.Gap(3));
            star.add(new GuideElement.Heading(GuideValues.tr("tier", Component.translatable("star.easyenergyexpanded." + tier), tier), ItemStack.EMPTY));
            star.add(layout.itemLine(icon, GuideValues.tr("cost", cost.count(), icon.getHoverName())));
            star.addAll(layout.bullet(GuideValues.tr("star.power", Fe.amount(StarTier.power(StarTier.MAX_HEAT, tier)))));
            star.addAll(layout.bullet(GuideValues.tr("star.size", shape.size())));
            star.addAll(layout.bullet(GuideValues.tr("star.blocks", GuideValues.number(shape.count(CasingShape.Part.CASING)),
                    GuideValues.number(shape.count(CasingShape.Part.GLASS)), GuideValues.number(shape.count(CasingShape.Part.PORT)))));
            star.add(new GuideElement.Gap(4));
            stars.add(star);
        }
        return stars;
    }

    private static List<List<GuideElement>> boosters(GuideLayout layout) {
        List<List<GuideElement>> lines = new ArrayList<>();
        for (StarTier.Boost boost : StarTier.boosts()) {
            ItemStack icon = layout.items().fromTag(boost.item());
            lines.add(line(layout, icon, GuideValues.tr("booster", icon.getHoverName(), GuideValues.number(boost.percent() / 100.0),
                    GuideValues.number(boost.ticks() / 1200.0))));
        }
        return lines;
    }

    /** Every crystal. "from" says what turns the one before into it. */
    private static List<List<GuideElement>> crystals(JsonObject from, GuideLayout layout) {
        List<List<GuideElement>> crystals = new ArrayList<>();
        for (int tier = 1; tier <= EnergyCrystalItem.MAX_TIER; tier++) {
            ItemStack crystal = new ItemStack(ModItems.CRYSTALS.get(tier - 1).get());
            List<GuideElement> lines = new ArrayList<>();
            lines.add(new GuideElement.Gap(3));
            lines.add(new GuideElement.Heading(GuideValues.tr("crystal.title", tier), crystal));
            lines.addAll(layout.wrap(crystal.getHoverName(), 0));
            lines.addAll(layout.bullet(GuideValues.tr("crystal.holds", Fe.amount(EnergyCrystalItem.capacity(tier)))));
            lines.addAll(layout.bullet(GuideValues.tr("crystal.holders", tier, tier)));
            if (from.has(String.valueOf(tier))) {
                ItemStack material = layout.items().get(from.get(String.valueOf(tier)).getAsString());
                lines.addAll(layout.bullet(GuideValues.tr("crystal.from", CRYSTAL_MATERIALS, material.getHoverName())));
            }
            lines.add(new GuideElement.Gap(4));
            crystals.add(lines);
        }
        return crystals;
    }

    private static List<GuideElement> line(GuideLayout layout, ItemStack icon, Component text) {
        return List.of(layout.itemLine(icon, text), new GuideElement.Gap(4));
    }
}
