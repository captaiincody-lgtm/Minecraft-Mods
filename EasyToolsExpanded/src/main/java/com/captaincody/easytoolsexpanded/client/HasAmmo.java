package com.captaincody.easytoolsexpanded.client;

import com.mojang.serialization.MapCodec;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Item model condition: whether the player drawing this bow or slingshot has something to fire. A dry-fired weapon
 * shows an empty string. Other players' inventories aren't known on this client, so theirs always look loaded.
 */
public record HasAmmo() implements ConditionalItemModelProperty {
    public static final MapCodec<HasAmmo> MAP_CODEC = MapCodec.unit(new HasAmmo());

    @Override
    public boolean get(ItemStack stack, ClientLevel level, LivingEntity owner, int seed, ItemDisplayContext context) {
        return !(owner instanceof Player player) || !player.isLocalPlayer() || !player.getProjectile(stack).isEmpty();
    }

    @Override
    public MapCodec<HasAmmo> type() {
        return MAP_CODEC;
    }
}
