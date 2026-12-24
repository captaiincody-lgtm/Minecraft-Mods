package com.captaincody.easyenergyexpanded.reactor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.captaincody.easyenergyexpanded.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Where each tier's casing blocks go, seen from the reactor at the middle of the bottom. Tier 2 is a small cube. The rest are glass
 * spheres in a frame that leaves a big window on each side.
 */
public final class CasingShape {
    public enum Part {
        CASING, GLASS, PORT;

        public Block block() {
            return switch (this) {
                case CASING -> ModBlocks.STAR_CASING.get();
                case GLASS -> ModBlocks.STAR_GLASS.get();
                case PORT -> ModBlocks.STAR_PORT.get();
            };
        }

        /** Casing and ports can stand in for each other, so that players choose where their ports are. */
        public boolean accepts(BlockState state) {
            return this == GLASS ? state.is(ModBlocks.STAR_GLASS.get())
                    : state.is(ModBlocks.STAR_CASING.get()) || state.is(ModBlocks.STAR_PORT.get());
        }
    }

    public record Spot(BlockPos offset, Part part) {}

    private static final CasingShape[] SHAPES = new CasingShape[StarTier.MAX_TIER];

    private final int size;
    private final List<Spot> spots = new ArrayList<>();
    private final List<BlockPos> inside = new ArrayList<>();
    private final Map<BlockPos, Part> parts = new HashMap<>();
    private final int[] counts = new int[Part.values().length];

    public static synchronized CasingShape of(int tier) {
        CasingShape shape = SHAPES[tier - 1];
        return shape != null ? shape : (SHAPES[tier - 1] = new CasingShape(tier));
    }

    private CasingShape(int tier) {
        this.size = StarTier.size(tier);
        int r = this.size / 2;
        if (r > 0) {
            for (int x = -r; x <= r; x++) {
                for (int y = -r; y <= r; y++) {
                    for (int z = -r; z <= r; z++) {
                        this.add(tier, r, x, y, z);
                    }
                }
            }
            this.addPorts(tier, r);
        }
        // Bottom up, and around each layer, so that a casing visibly rises.
        this.parts.forEach((offset, part) -> this.spots.add(new Spot(offset, part)));
        this.spots.sort(Comparator.<Spot>comparingInt(s -> s.offset().getY())
                .thenComparingDouble(s -> Math.atan2(s.offset().getZ(), s.offset().getX()))
                .thenComparingInt(s -> s.offset().getX() * 64 + s.offset().getZ()));
        this.spots.forEach(spot -> this.counts[spot.part().ordinal()]++);
    }

    private void add(int tier, int r, int x, int y, int z) {
        BlockPos offset = new BlockPos(x, y + r, z);
        if (!this.within(x, y, z) || offset.equals(BlockPos.ZERO)) {
            return;
        }
        boolean shell = !this.within(x + 1, y, z) || !this.within(x - 1, y, z) || !this.within(x, y + 1, z)
                || !this.within(x, y - 1, z) || !this.within(x, y, z + 1) || !this.within(x, y, z - 1);
        if (!shell) {
            this.inside.add(offset);
            return;
        }
        int a = Math.abs(x);
        int b = Math.abs(y);
        int c = Math.abs(z);
        boolean frame;
        if (tier == 2) {
            frame = a + b + c > 1;
        } else {
            // Caps, a ring above and below the middle, and ribs on the diagonals. Everything is thicker on the bigger ones.
            int ring = Math.round(r * 0.55F);
            frame = b == r || b == ring || tier >= 6 && b == ring + 1 || Math.abs(a - c) <= (tier >= 5 ? 1 : 0);
        }
        this.parts.put(offset, frame ? Part.CASING : Part.GLASS);
    }

    private boolean within(int x, int y, int z) {
        if (this.size == 3) {
            return Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z))) <= 1;
        }
        return 4 * (x * x + y * y + z * z) <= this.size * this.size;
    }

    private void addPorts(int tier, int r) {
        // At the foot, where cables are easy to lay. The bigger ones have more on their rings, and the last one on its top.
        int ring = Math.round(r * 0.55F);
        this.portsAround(0, r);
        if (tier >= 5) {
            this.portsAround(r - ring, r);
        }
        if (tier >= 7) {
            this.portsAround(r + ring, r);
            this.parts.put(new BlockPos(0, 2 * r, 0), Part.PORT);
        }
    }

    /** One port on each of the four sides, on the outermost block at a height. */
    private void portsAround(int y, int r) {
        int out = r;
        while (!this.parts.containsKey(new BlockPos(out, y, 0))) {
            out--;
        }
        for (BlockPos offset : List.of(new BlockPos(out, y, 0), new BlockPos(-out, y, 0), new BlockPos(0, y, out), new BlockPos(0, y, -out))) {
            this.parts.put(offset, Part.PORT);
        }
    }

    public int size() {
        return this.size;
    }

    public List<Spot> spots() {
        return this.spots;
    }

    /** The room the star needs. */
    public List<BlockPos> inside() {
        return this.inside;
    }

    /** What belongs at an offset, or null. */
    public Part partAt(BlockPos offset) {
        return this.parts.get(offset);
    }

    public int count(Part part) {
        return this.counts[part.ordinal()];
    }
}
