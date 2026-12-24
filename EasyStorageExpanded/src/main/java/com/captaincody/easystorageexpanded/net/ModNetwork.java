package com.captaincody.easystorageexpanded.net;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.captaincody.easystorageexpanded.menu.DriveStats;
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
        PayloadRegistrar registrar = event.registrar("2");
        registrar.playToClient(Contents.TYPE, Contents.CODEC, (message, context) -> {
            if (context.player().containerMenu instanceof TerminalMenu menu && menu.containerId == message.containerId) {
                menu.receive(message);
            }
        });
        registrar.playToClient(Drives.TYPE, Drives.CODEC, (message, context) -> {
            if (context.player().containerMenu instanceof TerminalMenu menu && menu.containerId == message.containerId) {
                menu.receive(message);
            }
        });
        registrar.playToClient(Detail.TYPE, Detail.CODEC, (message, context) -> {
            if (context.player().containerMenu instanceof TerminalMenu menu && menu.containerId == message.containerId) {
                menu.receive(message);
            }
        });
        registrar.playToServer(Inspect.TYPE, Inspect.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof TerminalMenu menu
                    && menu.containerId == message.containerId && menu.stillValid(player)) {
                menu.inspect(message.drive);
            }
        });
        registrar.playToServer(Choose.TYPE, Choose.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof TerminalMenu menu
                    && menu.containerId == message.containerId && menu.stillValid(player)) {
                menu.choose(message.crystals);
            }
        });
        registrar.playToServer(Rename.TYPE, Rename.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof TerminalMenu menu
                    && menu.containerId == message.containerId && menu.stillValid(player)) {
                menu.rename(message.id, message.name);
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

    /** @param added when some last came in, or 0 where that doesn't matter */
    public record Line(Resource resource, long amount, long added) {
        public Line(Resource resource, long amount) {
            this(resource, amount, 0);
        }
    }

    private static void writeLines(RegistryFriendlyByteBuf buf, int kind, List<Line> lines) {
        buf.writeVarInt(lines.size());
        for (Line line : lines) {
            StoreType.byKind(kind).streamCodec().encode(buf, line.resource);
            buf.writeVarLong(line.amount);
            buf.writeVarLong(line.added);
        }
    }

    private static List<Line> readLines(RegistryFriendlyByteBuf buf, int kind) {
        int size = buf.readVarInt();
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            lines.add(new Line(StoreType.byKind(kind).streamCodec().decode(buf), buf.readVarLong(), buf.readVarLong()));
        }
        return lines;
    }

    /**
     * What is stored, or what changed since the last message. An amount of 0 means it is gone.
     *
     * @param chosen only what is in the crystals from {@link Choose}, instead of everything
     */
    public record Contents(int containerId, int kind, boolean chosen, boolean reset, List<Line> lines) implements CustomPacketPayload {
        public static final Type<Contents> TYPE = new Type<>(EasyStorageExpanded.id("contents"));
        static final StreamCodec<RegistryFriendlyByteBuf, Contents> CODEC = StreamCodec.of((buf, message) -> {
            buf.writeVarInt(message.containerId);
            buf.writeVarInt(message.kind);
            buf.writeBoolean(message.chosen);
            buf.writeBoolean(message.reset);
            writeLines(buf, message.kind, message.lines);
        }, buf -> {
            int containerId = buf.readVarInt();
            int kind = buf.readVarInt();
            boolean chosen = buf.readBoolean();
            boolean reset = buf.readBoolean();
            return new Contents(containerId, kind, chosen, reset, readLines(buf, kind));
        });

        @Override
        public Type<Contents> type() {
            return TYPE;
        }
    }

    /** Every crystal and tank the terminal uses, and how full it is. */
    public record Drives(int containerId, List<DriveStats.Drive> drives) implements CustomPacketPayload {
        public static final Type<Drives> TYPE = new Type<>(EasyStorageExpanded.id("drives"));
        static final StreamCodec<RegistryFriendlyByteBuf, Drives> CODEC = StreamCodec.of((buf, message) -> {
            buf.writeVarInt(message.containerId);
            buf.writeVarInt(message.drives.size());
            for (DriveStats.Drive drive : message.drives) {
                buf.writeUUID(drive.id());
                buf.writeUtf(drive.name());
                buf.writeVarInt(drive.kind());
                buf.writeVarInt(drive.place());
                buf.writeVarInt(drive.tier());
                buf.writeVarInt(drive.types());
                buf.writeVarLong(drive.total());
                buf.writeDouble(drive.fullness());
            }
        }, buf -> {
            int containerId = buf.readVarInt();
            int size = buf.readVarInt();
            List<DriveStats.Drive> drives = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                drives.add(new DriveStats.Drive(buf.readUUID(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                        buf.readVarLong(), buf.readDouble()));
            }
            return new Drives(containerId, drives);
        });

        @Override
        public Type<Drives> type() {
            return TYPE;
        }
    }

    /** The Crystal Drive screen's lists for one crystal or tank, or for all crystals. */
    public record Detail(int containerId, int drive, int kind, List<Line> most, List<Line> fullest, List<DriveStats.ModLine> mods)
            implements CustomPacketPayload {
        public static final Type<Detail> TYPE = new Type<>(EasyStorageExpanded.id("detail"));
        static final StreamCodec<RegistryFriendlyByteBuf, Detail> CODEC = StreamCodec.of((buf, message) -> {
            buf.writeVarInt(message.containerId);
            buf.writeInt(message.drive);
            buf.writeVarInt(message.kind);
            writeLines(buf, message.kind, message.most);
            writeLines(buf, message.kind, message.fullest);
            buf.writeVarInt(message.mods.size());
            for (DriveStats.ModLine line : message.mods) {
                buf.writeUtf(line.mod());
                buf.writeVarInt(line.types());
                buf.writeVarLong(line.total());
            }
        }, buf -> {
            int containerId = buf.readVarInt();
            int drive = buf.readInt();
            int kind = buf.readVarInt();
            List<Line> most = readLines(buf, kind);
            List<Line> fullest = readLines(buf, kind);
            int size = buf.readVarInt();
            List<DriveStats.ModLine> mods = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                mods.add(new DriveStats.ModLine(buf.readUtf(), buf.readVarInt(), buf.readVarLong()));
            }
            return new Detail(containerId, drive, kind, most, fullest, mods);
        });

        @Override
        public Type<Detail> type() {
            return TYPE;
        }
    }

    /** Which crystal or tank the Crystal Drive screen is showing. {@link DriveStats#NONE} when it closes. */
    public record Inspect(int containerId, int drive) implements CustomPacketPayload {
        public static final Type<Inspect> TYPE = new Type<>(EasyStorageExpanded.id("inspect"));
        static final StreamCodec<RegistryFriendlyByteBuf, Inspect> CODEC = StreamCodec.of((buf, message) -> {
            buf.writeVarInt(message.containerId);
            buf.writeInt(message.drive);
        }, buf -> new Inspect(buf.readVarInt(), buf.readInt()));

        @Override
        public Type<Inspect> type() {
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

    /** Show only what is in these crystals. None at all means all of them. */
    public record Choose(int containerId, List<UUID> crystals) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = new Type<>(EasyStorageExpanded.id("choose"));
        /** More than a terminal with an extender on every side can have. */
        private static final int MOST = 128;
        static final StreamCodec<RegistryFriendlyByteBuf, Choose> CODEC = StreamCodec.of((buf, message) -> {
            buf.writeVarInt(message.containerId);
            buf.writeVarInt(message.crystals.size());
            message.crystals.forEach(buf::writeUUID);
        }, buf -> {
            int containerId = buf.readVarInt();
            int size = buf.readVarInt();
            if (size < 0 || size > MOST) {
                throw new io.netty.handler.codec.DecoderException("Too many crystals: " + size);
            }
            List<UUID> crystals = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                crystals.add(buf.readUUID());
            }
            return new Choose(containerId, crystals);
        });

        @Override
        public Type<Choose> type() {
            return TYPE;
        }
    }

    /** Name a crystal or tank. An empty name takes the old one away. */
    public record Rename(int containerId, UUID id, String name) implements CustomPacketPayload {
        public static final Type<Rename> TYPE = new Type<>(EasyStorageExpanded.id("rename"));
        static final StreamCodec<RegistryFriendlyByteBuf, Rename> CODEC = StreamCodec.of((buf, message) -> {
            buf.writeVarInt(message.containerId);
            buf.writeUUID(message.id);
            buf.writeUtf(message.name);
        }, buf -> new Rename(buf.readVarInt(), buf.readUUID(), buf.readUtf()));

        @Override
        public Type<Rename> type() {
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
