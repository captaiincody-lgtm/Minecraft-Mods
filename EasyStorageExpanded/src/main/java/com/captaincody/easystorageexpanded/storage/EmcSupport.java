package com.captaincody.easystorageexpanded.storage;

import java.lang.reflect.Method;

import com.captaincody.easystorageexpanded.EasyStorageExpanded;

import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/**
 * EMC values come from ProjectE. This mod only shows them and sorts by them, so ProjectE's API is looked up by name. If that
 * ever fails, there are simply no values.
 */
public final class EmcSupport {
    private static Object proxy;
    private static Method value;
    private static boolean lookedUp;

    public static boolean isLoaded() {
        return ModList.get().isLoaded("projecte") && lookUp();
    }

    private static synchronized boolean lookUp() {
        if (!lookedUp) {
            lookedUp = true;
            try {
                Class<?> type = Class.forName("moze_intel.projecte.api.proxy.IEMCProxy");
                value = type.getMethod("getValue", ItemStack.class);
                proxy = type.getField("INSTANCE").get(null);
            } catch (ReflectiveOperationException | LinkageError e) {
                EasyStorageExpanded.LOGGER.error("This version of ProjectE isn't supported, so EMC values won't show", e);
            }
        }
        return proxy != null;
    }

    /** The EMC value of one item, or 0 if it has none. */
    public static long value(ItemStack stack) {
        if (!isLoaded()) {
            return 0;
        }
        try {
            return ((Number) value.invoke(proxy, stack)).longValue();
        } catch (ReflectiveOperationException e) {
            return 0;
        }
    }

    private EmcSupport() {}
}
