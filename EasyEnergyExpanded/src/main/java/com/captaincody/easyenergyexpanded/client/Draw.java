package com.captaincody.easyenergyexpanded.client;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;

/** Flat coloured shapes for stars and crystals. Solid shapes are quads, and glows are triangles that add light. Colours are ARGB. */
final class Draw {
    /** For {@link #quad}: covers what is behind it. */
    static final RenderType SOLID = RenderTypes.debugQuads();
    /** For everything else: only ever makes things brighter. */
    static final RenderType GLOW = RenderTypes.dragonRays();

    static void quad(PoseStack.Pose pose, VertexConsumer out, Vector3f a, Vector3f b, Vector3f c, Vector3f d, int color) {
        out.addVertex(pose, a).setColor(color);
        out.addVertex(pose, b).setColor(color);
        out.addVertex(pose, c).setColor(color);
        out.addVertex(pose, d).setColor(color);
    }

    /** A box around a middle point. */
    static void box(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float rx, float ry, float rz, int color) {
        Vector3f[] p = new Vector3f[8];
        for (int i = 0; i < 8; i++) {
            p[i] = new Vector3f(x + ((i & 1) == 0 ? -rx : rx), y + ((i & 2) == 0 ? -ry : ry), z + ((i & 4) == 0 ? -rz : rz));
        }
        quad(pose, out, p[2], p[3], p[7], p[6], color);
        quad(pose, out, p[0], p[1], p[5], p[4], scale(color, 0.5F));
        quad(pose, out, p[0], p[1], p[3], p[2], scale(color, 0.8F));
        quad(pose, out, p[4], p[5], p[7], p[6], scale(color, 0.8F));
        quad(pose, out, p[0], p[2], p[6], p[4], scale(color, 0.65F));
        quad(pose, out, p[1], p[3], p[7], p[5], scale(color, 0.65F));
    }

    /** A glowing triangle that shows from both sides. */
    static void glow(PoseStack.Pose pose, VertexConsumer out, Vector3f a, int colorA, Vector3f b, int colorB, Vector3f c, int colorC) {
        out.addVertex(pose, a).setColor(colorA);
        out.addVertex(pose, b).setColor(colorB);
        out.addVertex(pose, c).setColor(colorC);
        out.addVertex(pose, a).setColor(colorA);
        out.addVertex(pose, c).setColor(colorC);
        out.addVertex(pose, b).setColor(colorB);
    }

    /** A glowing strip from one edge to another. */
    static void strip(PoseStack.Pose pose, VertexConsumer out, Vector3f a, Vector3f b, int colorAb, Vector3f c, Vector3f d, int colorCd) {
        glow(pose, out, a, colorAb, b, colorAb, c, colorCd);
        glow(pose, out, b, colorAb, d, colorCd, c, colorCd);
    }

    /** A ray of light between two points, soft at its edges. It is a cross, so it shows from anywhere. */
    static void ray(PoseStack.Pose pose, VertexConsumer out, Vector3f from, Vector3f to, float widthFrom, float widthTo, int colorFrom, int colorTo) {
        Vector3f along = new Vector3f(to).sub(from);
        if (along.lengthSquared() < 1.0E-8F) {
            return;
        }
        Vector3f side = new Vector3f(along).cross(Math.abs(along.y) > 0.9F * along.length() ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0)).normalize();
        Vector3f other = new Vector3f(along).cross(side).normalize();
        for (Vector3f across : new Vector3f[] {side, other}) {
            for (int sign = -1; sign <= 1; sign += 2) {
                Vector3f outerFrom = new Vector3f(across).mul(sign * widthFrom).add(from);
                Vector3f outerTo = new Vector3f(across).mul(sign * widthTo).add(to);
                glow(pose, out, from, colorFrom, to, colorTo, outerFrom, colorFrom & 0xFFFFFF);
                glow(pose, out, to, colorTo, outerTo, colorTo & 0xFFFFFF, outerFrom, colorFrom & 0xFFFFFF);
            }
        }
    }

    /** Lightning between two points. The same seed gives the same bolt. */
    static void bolt(PoseStack.Pose pose, VertexConsumer out, Vector3f from, Vector3f to, float wander, float width, int color, long seed) {
        int steps = 6;
        Vector3f last = from;
        for (int i = 1; i <= steps; i++) {
            Vector3f next = new Vector3f(from).lerp(to, (float) i / steps);
            if (i < steps) {
                next.add((hash(seed, i, 1) - 0.5F) * wander, (hash(seed, i, 2) - 0.5F) * wander, (hash(seed, i, 3) - 0.5F) * wander);
            }
            ray(pose, out, last, next, width, width, color, color);
            ray(pose, out, last, next, width * 0.35F, width * 0.35F, color | 0xFFFFFF, color | 0xFFFFFF);
            last = next;
        }
    }

    // ---------------------------------------------------------------- colours and noise

    static int mix(int a, int b, float t) {
        t = Mth.clamp(t, 0, 1);
        return channel(a, b, t, 24) | channel(a, b, t, 16) | channel(a, b, t, 8) | channel(a, b, t, 0);
    }

    private static int channel(int a, int b, float t, int shift) {
        return Math.round(Mth.lerp(t, a >>> shift & 255, b >>> shift & 255)) << shift;
    }

    /** Makes a colour darker or brighter without touching how solid it is. */
    static int scale(int color, float by) {
        int r = Math.min(255, (int) ((color >> 16 & 255) * by));
        int g = Math.min(255, (int) ((color >> 8 & 255) * by));
        int b = Math.min(255, (int) ((color & 255) * by));
        return color & 0xFF000000 | r << 16 | g << 8 | b;
    }

    static int alpha(int color, float alpha) {
        return color & 0xFFFFFF | (int) (255 * Mth.clamp(alpha, 0, 1)) << 24;
    }

    static float hash(long a, long b, long c) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L;
        h = (h ^ h >>> 31) * 0xBF58476D1CE4E5B9L;
        return ((h ^ h >>> 29) & 0xFFFFFF) / (float) 0x1000000;
    }

    /** Smooth noise from 0 to 1. */
    static float noise(float x, float y, float z) {
        int ix = Mth.floor(x);
        int iy = Mth.floor(y);
        int iz = Mth.floor(z);
        float fx = (float) Mth.smoothstep(x - ix);
        float fy = (float) Mth.smoothstep(y - iy);
        float fz = (float) Mth.smoothstep(z - iz);
        float low = Mth.lerp(fy, Mth.lerp(fx, at(ix, iy, iz), at(ix + 1, iy, iz)), Mth.lerp(fx, at(ix, iy + 1, iz), at(ix + 1, iy + 1, iz)));
        float high = Mth.lerp(fy, Mth.lerp(fx, at(ix, iy, iz + 1), at(ix + 1, iy, iz + 1)),
                Mth.lerp(fx, at(ix, iy + 1, iz + 1), at(ix + 1, iy + 1, iz + 1)));
        return Mth.lerp(fz, low, high);
    }

    private static float at(int x, int y, int z) {
        return hash(x, y, z);
    }

    private Draw() {}
}
