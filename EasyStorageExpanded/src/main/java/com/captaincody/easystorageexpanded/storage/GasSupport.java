package com.captaincody.easystorageexpanded.storage;

import java.lang.reflect.Method;

import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.mojang.serialization.Codec;

import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.resource.Resource;

/**
 * Gases come from Mekanism, which calls them chemicals. This mod has none of its own and doesn't need Mekanism to run.
 *
 * <p>Mekanism moves chemicals with the same NeoForge transfer system as items and fluids, so only its resource class has to
 * be looked up by name. If that ever fails, gas tanks do nothing and everything else keeps working.
 */
public final class GasSupport {
    private static final Identifier CAPABILITY = Identifier.fromNamespaceAndPath("mekanism", "chemical_handler");
    public static final BlockCapability<ResourceHandler<Resource>, Direction> BLOCK =
            BlockCapability.createSided(CAPABILITY, ResourceHandler.asClass());
    public static final ItemCapability<ResourceHandler<Resource>, ItemAccess> ITEM =
            ItemCapability.create(CAPABILITY, ResourceHandler.asClass(), ItemAccess.class);

    private static StoreType<Resource> type;
    private static Method name;
    private static Method tint;
    private static boolean lookedUp;

    public static boolean isLoaded() {
        return ModList.get().isLoaded("mekanism");
    }

    /** Null when Mekanism isn't installed. */
    @SuppressWarnings("unchecked")
    public static synchronized StoreType<Resource> type() {
        if (!lookedUp) {
            lookedUp = true;
            if (isLoaded()) {
                try {
                    Class<?> chemical = Class.forName("mekanism.api.chemical.ChemicalResource");
                    name = chemical.getMethod("getTextComponent");
                    tint = chemical.getMethod("getChemicalColorRepresentation");
                    type = new StoreType<>(StoreType.GAS, "gas", (Resource) chemical.getField("EMPTY").get(null),
                            (Codec<Resource>) chemical.getField("CODEC").get(null),
                            (StreamCodec<RegistryFriendlyByteBuf, Resource>) chemical.getField("STREAM_CODEC").get(null));
                } catch (ReflectiveOperationException | LinkageError e) {
                    EasyStorageExpanded.LOGGER.error("This version of Mekanism isn't supported, so gas tanks won't work", e);
                }
            }
        }
        return type;
    }

    public static Component name(Resource gas) {
        try {
            return (Component) name.invoke(gas);
        } catch (ReflectiveOperationException e) {
            return Component.literal(gas.toString());
        }
    }

    public static int color(Resource gas) {
        try {
            return 0xFF000000 | (int) tint.invoke(gas);
        } catch (ReflectiveOperationException e) {
            return 0xFFFFFFFF;
        }
    }

    private GasSupport() {}
}
