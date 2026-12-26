package com.captaincody.easystorageexpanded.item;

import com.captaincody.easystorageexpanded.client.guide.GuideBookScreen;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** The guide book. Its chapters are JSON files in {@code assets/easystorageexpanded/guide/}. */
public class GuideBookItem extends Item {
    public GuideBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            // Only reached on the client, so a dedicated server never loads the screen class.
            GuideBookScreen.open();
        }
        return InteractionResult.SUCCESS;
    }
}
