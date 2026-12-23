package com.captaincody.easytoolsexpanded.compat.jei;

import java.util.List;

import net.minecraft.world.item.ItemStack;

/**
 * Head + rod = tool, as JEI shows it. {@code rods} and {@code results} line up: results.get(i) is the tool
 * made with rods.get(i), and JEI cycles them together.
 */
public record AssemblyDisplay(ItemStack head, List<ItemStack> rods, List<ItemStack> results) {}
