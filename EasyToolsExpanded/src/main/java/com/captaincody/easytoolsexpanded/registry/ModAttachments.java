package com.captaincody.easytoolsexpanded.registry;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.move.MoveState;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EasyToolsExpanded.MODID);

    /** The weapon move a player is in the middle of. Not saved and not sent. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<MoveState>> MOVE =
            ATTACHMENTS.register("move", () -> AttachmentType.builder(() -> new MoveState()).build());

    private ModAttachments() {}
}
