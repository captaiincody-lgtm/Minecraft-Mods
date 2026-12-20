package com.captaincody.easytoolsexpanded.compat.jei;

import com.captaincody.easytoolsexpanded.registry.ModItems;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.network.chat.Component;

/** "Tool Bench: assembly" — head + rod, an arrow, the tool. Rod and tool cycle together through every material. */
public class AssemblyCategory extends AbstractRecipeCategory<AssemblyDisplay> {
    public AssemblyCategory(IGuiHelper gui) {
        super(EteJeiPlugin.ASSEMBLY, Component.translatable("jei.easytoolsexpanded.assembly"),
                gui.createDrawableItemLike(ModItems.PICKAXE.get()), 100, 40);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, AssemblyDisplay recipe, IFocusGroup focuses) {
        builder.addInputSlot(1, 1).setStandardSlotBackground().addItemStack(recipe.head());
        IRecipeSlotBuilder rod = builder.addInputSlot(1, 22).setStandardSlotBackground().addItemStacks(recipe.rods());
        IRecipeSlotBuilder result = builder.addOutputSlot(79, 12).setStandardSlotBackground().addItemStacks(recipe.results());
        builder.createFocusLink(rod, result);
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, AssemblyDisplay recipe, IFocusGroup focuses) {
        builder.addRecipeArrowWidget().setPosition(40, 12);
    }
}
