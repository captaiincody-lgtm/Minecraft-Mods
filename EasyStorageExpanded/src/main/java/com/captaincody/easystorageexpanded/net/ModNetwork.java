package com.captaincody.easystorageexpanded.net;

import java.util.ArrayList;
import java.util.List;

import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.captaincody.easystorageexpanded.menu.TerminalMenu;
import com.captaincody.easystorageexpanded.storage.StoreType;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.transfer.resource.Resource;

/** The messages between the terminal screen and the server. The server checks and does everything itself. */
public final class ModNetwork {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(Contents.TYPE, Contents.CODEC, (message, context) -> {
            if (context.player().containerMenu instanceof TerminalMenu menu && menu.containerId == message.containerId) {
                menu.receive(message);
            }
        });
        registrar.playToServer(Click.TYPE, Click.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof TerminalMenu menu
                    && menu.containerId == message.containerId && menu.stillValid(player)) {
                menu.click(player, message);
            }
        });
        registrar.playToServer(FillGrid.TYPE, FillGrid.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof TerminalMenu menu
                    && menu.containerId == message.containerId && menu.stillValid(player)) {
                menu.fillGrid(player, message.recipe);
            }
        });
    }

    public record Line(Resource resource, long amount) {}

    /** What is stored, or what changed since the last message. An amount of 0 means it is gone. */
    public record Contents(int containerId, int kind, boolean reset, List<Line> lines) implements CustomPacketPayload {
        public static final Type<Contents> TYPE = new Type<>(EasyStorageExpanded.id("contents"));
        static final StreamCodec<RegistryFriendlyByteBuf, Contents> CODEC = StreamCodec.of((buf, message) -> {
            buf.writeVarInt(message.containerId);
            buf.writeVarInt(message.kind);
            buf.writeBoolean(message.reset);
            buf.writeVarInt(message.lines.size());
            for (Line line : message.lines) {
                StoreType.byKind(message.kind).streamCodec().encode(buf, line.resource);
                buf.writeVarLong(line.amount);
            }
        }, buf -> {
            int containerId = buf.readVarInt();
            int kind = buf.readVarInt();
            boolean reset = buf.readBoolean();
            int size = buf.readVarInt();
            List<Line> lines = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                lines.add(new Line(StoreType.byKind(kind).streamCodec().decode(buf), buf.readVarLong()));
            }
            return new Contents(containerId, kind, reset, lines);
        });

        @Override
        public Type<Contents> type() {
            return TYPE;
        }
    }

    public enum Action { TAKE_STACK, TAKE_HALF, QUICK_MOVE, PUT_ALL, PUT_ONE }

    /** A click on the storage list. The resource is empty when an empty place was clicked. */
    public record Click(int containerId, int kind, Action action, Resource resource) implements CustomPacketPayload {
        public static final Type<Click> TYPE = new Type<>(EasyStorageExpanded.id("click"));
        static final StreamCodec<RegistryFriendlyByteBuf, Click> CODEC = StreamCodec.of((buf, message) -> {
            buf.writeVarInt(message.containerId);
            buf.writeVarInt(message.kind);
            buf.writeEnum(message.action);
            buf.writeBoolean(!message.resource.isEmpty());
            if (!message.resource.isEmpty()) {
                StoreType.byKind(message.kind).streamCodec().encode(buf, message.resource);
            }
        }, buf -> {
            int containerId = buf.readVarInt();
            int kind = buf.readVarInt();
            Action action = buf.readEnum(Action.class);
            StoreType<Resource> type = StoreType.byKind(kind);
            if (type == null) {
                throw new io.netty.handler.codec.DecoderException("No such storage kind: " + kind);
            }
            return new Click(containerId, kind, action, buf.readBoolean() ? type.streamCodec().decode(buf) : type.empty());
        });

        @Override
        public Type<Click> type() {
            return TYPE;
        }
    }

    /** Lay out a recipe in the crafting grid (JEI's + button). */
    public record FillGrid(int containerId, Identifier recipe) implements CustomPacketPayload {
        public static final Type<FillGrid> TYPE = new Type<>(EasyStorageExpanded.id("fill_grid"));
        static final StreamCodec<RegistryFriendlyByteBuf, FillGrid> CODEC = StreamCodec.of((buf, message) -> {
            buf.writeVarInt(message.containerId);
            buf.writeIdentifier(message.recipe);
        }, buf -> new FillGrid(buf.readVarInt(), buf.readIdentifier()));

        @Override
        public Type<FillGrid> type() {
            return TYPE;
        }
    }

    private ModNetwork() {}
}
