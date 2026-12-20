package com.captaincody.easytoolsexpanded.compat.jei;

import java.util.List;

import com.captaincody.easytoolsexpanded.registry.ModItems;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** "Tool Bench: parts & armor" — a 3x3 grid, an arrow, the result. */
public class PartsCategory extends AbstractRecipeCategory<PartDisplay> {
    public PartsCategory(IGuiHelper gui) {
        super(EteJeiPlugin.PARTS, Component.translatable("jei.easytoolsexpanded.parts"),
                gui.createDrawableItemLike(ModItems.WORKBENCH.get()), 116, 54);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, PartDisplay recipe, IFocusGroup focuses) {
        for (int i = 0; i < 9; i++) {
            List<ItemStack> cell = recipe.cells().get(i);
            var slot = builder.addInputSlot(1 + (i % 3) * 18, 1 + (i / 3) * 18).setStandardSlotBackground();
            if (!cell.isEmpty()) {
                slot.addItemStacks(cell);
            }
        }
        builder.addOutputSlot(95, 19).setStandardSlotBackground().addItemStack(recipe.output());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, PartDisplay recipe, IFocusGroup focuses) {
        builder.addRecipeArrowWidget().setPosition(62, 19);
    }
}
