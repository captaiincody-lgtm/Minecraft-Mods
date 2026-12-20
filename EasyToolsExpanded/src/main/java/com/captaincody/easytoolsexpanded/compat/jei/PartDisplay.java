package com.captaincody.easytoolsexpanded.compat.jei;

import java.util.List;

import net.minecraft.world.item.ItemStack;

/**
 * One grid recipe as JEI shows it.
 *
 * @param cells  9 cells, row by row; each is the list of items that fit (empty = leave the cell empty)
 * @param output the part or armor piece it makes
 */
public record PartDisplay(List<List<ItemStack>> cells, ItemStack output) {}
