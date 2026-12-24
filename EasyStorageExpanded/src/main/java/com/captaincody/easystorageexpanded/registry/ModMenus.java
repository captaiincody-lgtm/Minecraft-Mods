package com.captaincody.easystorageexpanded.registry;

import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.captaincody.easystorageexpanded.menu.ExtenderMenu;
import com.captaincody.easystorageexpanded.menu.TerminalMenu;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, EasyStorageExpanded.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<TerminalMenu>> TERMINAL = MENUS.register("storage_terminal",
            () -> IMenuTypeExtension.create((containerId, inventory, data) -> new TerminalMenu(containerId, inventory, null)));

    public static final DeferredHolder<MenuType<?>, MenuType<ExtenderMenu>> EXTENDER = MENUS.register("crystal_extender",
            () -> IMenuTypeExtension.create((containerId, inventory, data) -> new ExtenderMenu(containerId, inventory, null)));

    private ModMenus() {}
}
