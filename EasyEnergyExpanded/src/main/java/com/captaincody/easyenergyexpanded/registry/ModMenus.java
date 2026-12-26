package com.captaincody.easyenergyexpanded.registry;

import com.captaincody.easyenergyexpanded.EasyEnergyExpanded;
import com.captaincody.easyenergyexpanded.reactor.ReactorMenu;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, EasyEnergyExpanded.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<ReactorMenu>> REACTOR = MENUS.register("star_reactor",
            () -> IMenuTypeExtension.create((containerId, inventory, data) -> new ReactorMenu(containerId, inventory, data.readBlockPos())));

    private ModMenus() {}
}
