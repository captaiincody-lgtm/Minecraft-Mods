package com.captaincody.easytoolsexpanded.registry;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.entity.PebbleEntity;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, EasyToolsExpanded.MODID);

    /** One pebble of a slingshot's scatter shot. */
    public static final DeferredHolder<EntityType<?>, EntityType<PebbleEntity>> PEBBLE = ENTITY_TYPES.register("pebble",
            () -> EntityType.Builder.<PebbleEntity>of(PebbleEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, EasyToolsExpanded.id("pebble"))));

    private ModEntities() {}
}
