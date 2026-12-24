package com.captaincody.magikal;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/** Common entry point for Magikal. */
@Mod(Magikal.MODID)
public class Magikal {
    public static final String MODID = "magikal";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Magikal(IEventBus modEventBus, ModContainer modContainer) {
        LOGGER.info("Magikal initialized");
    }
}
