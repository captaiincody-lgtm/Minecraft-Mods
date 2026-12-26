package com.captaincody.easyenergyexpanded.client;

import java.util.ArrayList;
import java.util.List;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.captaincody.easyenergyexpanded.reactor.CasingShape;
import com.captaincody.easyenergyexpanded.reactor.StarReactorBlockEntity;
import com.captaincody.easyenergyexpanded.reactor.StarTier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Draws the star, from an ember in a box to a black hole, and the outline of the casing that comes next. */
public class StarRenderer implements BlockEntityRenderer<StarReactorBlockEntity, StarRenderer.State> {
    /** How each star looks. The radius is in blocks. */
    private record Look(float radius, int dark, int middle, int bright, int glow, float glowSize, float spin) {}

    private static final Look[] LOOKS = {
            new Look(0.27F, 0xFF8A1C06, 0xFFE8571A, 0xFFFFC247, 0xFFFF6A1E, 1.7F, 1.0F),
            new Look(0.44F, 0xFF6E0C08, 0xFFD42E14, 0xFFFF8A3C, 0xFFFF3A18, 1.6F, 0.8F),
            new Look(1.05F, 0xFFE07A0C, 0xFFFFC22E, 0xFFFFF6B0, 0xFFFFA820, 1.55F, 0.6F),
            new Look(1.80F, 0xFFC9D4F2, 0xFFF1F4FF, 0xFFFFFFFF, 0xFFDCE6FF, 1.5F, 0.5F),
            new Look(3.10F, 0xFF1846D8, 0xFF4F9BFF, 0xFFD6F1FF, 0xFF3C86FF, 1.45F, 0.35F),
            new Look(1.70F, 0xFF7FB8FF, 0xFFD5F2FF, 0xFFFFFFFF, 0xFF7ACBFF, 2.4F, 9.0F),
            new Look(2.70F, 0xFF000000, 0xFF000000, 0xFF000000, 0xFFFF9A3C, 1.5F, 0.0F),
    };

    private static final int NEEDS_CASING = 0x90FFC060;
    private static final int NEEDS_GLASS = 0x6078D8FF;
    private static final int NEEDS_PORT = 0xA070FF90;
    private static final int IN_THE_WAY = 0xC0FF2020;

    public static class State extends BlockEntityRenderState {
        int tier;
        float time;
        /** 1 while burning, and less without water. */
        float brightness;
        float scale;
        /** How high above the block the middle of the star is. */
        float height;
        boolean boosted;
        List<Mark> outline = List.of();
    }

    /** A block that is missing or in the way, seen from the reactor. */
    private record Mark(BlockPos offset, int color) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(StarReactorBlockEntity reactor, State state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(reactor, state, partialTick, camera, crumbling);
        Level level = reactor.getLevel();
        long now = level.getGameTime();
        state.tier = reactor.isFormed() ? reactor.tier() : 1;
        // Start over now and then, because a float can't count ticks forever.
        state.time = now % 1_728_000 + partialTick;
        state.brightness = reactor.isLit() ? 1.0F : 0.4F;
        state.boosted = reactor.isLit() && reactor.boostTicks() > 0;
        state.height = (StarTier.size(state.tier) - 1) / 2.0F;
        float heat = state.tier > 1 ? 1 : 0.6F + 0.08F * reactor.heat();
        float swell = Mth.clamp((now - reactor.formedAt() + partialTick) / 40.0F, 0, 1);
        state.scale = heat * (state.tier > 1 ? 1 - (1 - swell) * (1 - swell) * (1 - swell) : 1);
        state.outline = reactor.showsOutline() && reactor.nextShape() != null ? outline(reactor, level) : List.of();
    }

    private static List<Mark> outline(StarReactorBlockEntity reactor, Level level) {
        List<Mark> marks = new ArrayList<>();
        CasingShape shape = reactor.nextShape();
        BlockPos pos = reactor.getBlockPos();
        boolean moving = shape != reactor.shape();
        for (BlockPos at : StarReactorBlockEntity.obstacles(level, pos, shape, moving ? reactor.shape() : null, moving)) {
            marks.add(new Mark(at.subtract(pos), IN_THE_WAY));
        }
        for (CasingShape.Spot spot : shape.spots()) {
            if (level.getBlockState(pos.offset(spot.offset())).canBeReplaced()) {
                marks.add(new Mark(spot.offset(), switch (spot.part()) {
                    case CASING -> NEEDS_CASING;
                    case GLASS -> NEEDS_GLASS;
                    case PORT -> NEEDS_PORT;
                }));
            }
        }
        return marks;
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.outline.isEmpty()) {
            List<Mark> marks = state.outline;
            collector.order(3).submitCustomGeometry(poses, Draw.SOLID, (pose, out) -> {
                for (Mark mark : marks) {
                    float r = mark.color == IN_THE_WAY ? 0.52F : 0.2F;
                    Draw.box(pose, out, mark.offset.getX() + 0.5F, mark.offset.getY() + 0.5F, mark.offset.getZ() + 0.5F, r, r, r, mark.color);
                }
            });
        }
        if (state.scale <= 0) {
            return;
        }
        Look look = LOOKS[state.tier - 1];
        float radius = look.radius * state.scale * (1 + 0.015F * Mth.sin(state.time * 0.08F));
        poses.pushPose();
        poses.translate(0.5F, 0.5F + state.height, 0.5F);
        if (state.tier == StarTier.MAX_TIER) {
            blackHole(state, radius, poses, collector, camera);
        } else {
            star(state, look, radius, poses, collector, camera);
        }
        if (state.tier > 1) {
            // The base feeds the star.
            int color = Draw.alpha(look.glow, 0.5F * state.brightness);
            Vector3f from = new Vector3f(0, -state.height, 0);
            Vector3f to = new Vector3f(0, -radius * 0.9F, 0);
            float width = 0.06F * StarTier.size(state.tier) * (0.8F + 0.2F * Mth.sin(state.time * 0.3F));
            collector.order(1).submitCustomGeometry(poses, Draw.GLOW, (pose, out) -> Draw.ray(pose, out, from, to, width, width * 0.5F, color, color));
        }
        poses.popPose();
    }

    // ---------------------------------------------------------------- ordinary stars

    private static void star(State state, Look look, float radius, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        float time = state.time;
        poses.pushPose();
        poses.mulPose(new Quaternionf().rotationXYZ(0.2F, time * 0.01F * look.spin, 0.1F));
        int detail = 8 + 4 * state.tier;
        collector.order(0).submitCustomGeometry(poses, Draw.SOLID, (pose, out) -> surface(pose, out, look, radius, detail, time, state.brightness));
        if (state.tier >= 3 && state.tier <= 5) {
            collector.order(1).submitCustomGeometry(poses, Draw.GLOW, (pose, out) -> flares(pose, out, look, radius, time, state.brightness));
        }
        if (state.tier == 6) {
            collector.order(1).submitCustomGeometry(poses, Draw.GLOW, (pose, out) -> pulsar(pose, out, look, radius, time, state.brightness));
        }
        poses.popPose();
        poses.pushPose();
        poses.mulPose(camera.orientation);
        float strength = state.brightness * (state.boosted ? 1.0F : 0.75F);
        collector.order(2).submitCustomGeometry(poses, Draw.GLOW, (pose, out) -> {
            halo(pose, out, radius * 0.9F, radius * look.glowSize, Draw.alpha(look.glow, strength), 0.35F, time * 0.03F);
            halo(pose, out, radius * 0.9F, radius * (1 + (look.glowSize - 1) * 0.45F), Draw.alpha(look.bright, strength * 0.7F), 0.2F, -time * 0.02F);
        });
        poses.popPose();
    }

    /** A ball of flat coloured patches that boil slowly. */
    private static void surface(PoseStack.Pose pose, VertexConsumer out, Look look, float radius, int detail, float time, float brightness) {
        int around = detail * 2;
        float grain = 1.6F + detail * 0.09F;
        Vector3f[][] points = new Vector3f[detail + 1][around + 1];
        for (int i = 0; i <= detail; i++) {
            for (int j = 0; j <= around; j++) {
                points[i][j] = onSphere(Mth.PI * i / detail, Mth.TWO_PI * j / around, radius);
            }
        }
        for (int i = 0; i < detail; i++) {
            for (int j = 0; j < around; j++) {
                Vector3f middle = onSphere(Mth.PI * (i + 0.5F) / detail, Mth.TWO_PI * (j + 0.5F) / around, grain);
                float n = 0.65F * Draw.noise(middle.x + 40, middle.y + 40 + time * 0.012F, middle.z + 40)
                        + 0.35F * Draw.noise(middle.x * 2.7F + 90, middle.y * 2.7F + 90, middle.z * 2.7F + 90 - time * 0.02F);
                n = Mth.clamp((n - 0.25F) * 2, 0, 1);
                int color = n < 0.5F ? Draw.mix(look.dark, look.middle, n * 2) : Draw.mix(look.middle, look.bright, n * 2 - 1);
                Draw.quad(pose, out, points[i][j], points[i + 1][j], points[i + 1][j + 1], points[i][j + 1], Draw.scale(color, brightness));
            }
        }
    }

    private static Vector3f onSphere(float down, float around, float radius) {
        return new Vector3f(Mth.sin(down) * Mth.cos(around), Mth.cos(down), Mth.sin(down) * Mth.sin(around)).mul(radius);
    }

    /** Light around a star, facing the camera. Its edge flickers. */
    private static void halo(PoseStack.Pose pose, VertexConsumer out, float inner, float outer, int color, float flicker, float time) {
        int parts = 48;
        for (int i = 0; i < parts; i++) {
            float a = Mth.TWO_PI * i / parts;
            float b = Mth.TWO_PI * (i + 1) / parts;
            Draw.strip(pose, out, flat(a, inner), flat(b, inner), color, flat(a, reach(inner, outer, flicker, a, time)),
                    flat(b, reach(inner, outer, flicker, b, time)), color & 0xFFFFFF);
        }
    }

    private static float reach(float inner, float outer, float flicker, float angle, float time) {
        float n = Draw.noise(Mth.cos(angle) * 2.5F + 20, Mth.sin(angle) * 2.5F + 20, time + 20);
        return inner + (outer - inner) * (1 - flicker + 2 * flicker * n);
    }

    private static Vector3f flat(float angle, float radius) {
        return new Vector3f(Mth.cos(angle) * radius, Mth.sin(angle) * radius, 0);
    }

    /** Loops of fire that rise from the surface and fall back. */
    private static void flares(PoseStack.Pose pose, VertexConsumer out, Look look, float radius, float time, float brightness) {
        for (int k = 0; k < 6; k++) {
            float life = 160 + 30 * k;
            float age = (time + 47 * k) % life / life;
            long seed = (long) ((time + 47 * k) / life) * 31 + k;
            float strength = Mth.sin(age * Mth.PI);
            Vector3f middle = onSphere(Mth.PI * (0.2F + 0.6F * Draw.hash(seed, 1, 7)), Mth.TWO_PI * Draw.hash(seed, 2, 7), 1);
            Vector3f side = new Vector3f(middle).cross(0.3F, 1, 0.2F).normalize();
            float width = 0.25F + 0.2F * Draw.hash(seed, 3, 7);
            int color = Draw.alpha(look.glow, 0.9F * strength * brightness);
            Vector3f last = null;
            for (int i = 0; i <= 12; i++) {
                float t = i / 12.0F;
                float across = (t - 0.5F) * 2 * width;
                Vector3f next = new Vector3f(middle).add(new Vector3f(side).mul(across)).normalize()
                        .mul(radius * (0.98F + 0.28F * strength * Mth.sin(t * Mth.PI)));
                if (last != null) {
                    Draw.ray(pose, out, last, next, radius * 0.05F, radius * 0.05F, color, color);
                }
                last = next;
            }
        }
    }

    /** Two sweeping beams, and the magnetic field between them. */
    private static void pulsar(PoseStack.Pose pose, VertexConsumer out, Look look, float radius, float time, float brightness) {
        Vector3f axis = new Vector3f(0.42F, 1, 0).normalize();
        for (int sign = -1; sign <= 1; sign += 2) {
            Vector3f from = new Vector3f(axis).mul(sign * radius * 0.8F);
            Vector3f to = new Vector3f(axis).mul(sign * radius * 11);
            Draw.ray(pose, out, from, to, radius * 0.3F, radius * 1.1F, Draw.alpha(look.glow, 0.85F * brightness), look.glow & 0xFFFFFF);
            Draw.ray(pose, out, from, to, radius * 0.12F, radius * 0.4F, Draw.alpha(0xFFFFFF, 0.9F * brightness), 0xFFFFFF);
        }
        Vector3f across = new Vector3f(axis).cross(0, 0, 1).normalize();
        for (int k = 0; k < 8; k++) {
            Vector3f out1 = new Vector3f(across).rotateAxis(Mth.TWO_PI * k / 8, axis.x, axis.y, axis.z);
            for (float reach = 2.0F; reach <= 3.3F; reach += 1.2F) {
                Vector3f last = null;
                for (int i = 1; i <= 15; i++) {
                    float a = Mth.PI * i / 16;
                    float r = radius * reach * Mth.sin(a) * Mth.sin(a);
                    Vector3f next = new Vector3f(axis).mul(r * Mth.cos(a)).add(new Vector3f(out1).mul(r * Mth.sin(a)));
                    if (last != null) {
                        float pulse = 0.25F + 0.35F * Mth.square(Mth.sin(a * 3 - time * 0.15F + k));
                        int color = Draw.alpha(look.glow, pulse * brightness);
                        Draw.ray(pose, out, last, next, 0.05F, 0.05F, color, color);
                    }
                    last = next;
                }
            }
        }
    }

    // ---------------------------------------------------------------- the finale

    private static void blackHole(State state, float radius, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        float time = state.time;
        float light = state.brightness;
        // Nothing gets out of the middle.
        collector.order(0).submitCustomGeometry(poses, Draw.SOLID, (pose, out) -> surface(pose, out, LOOKS[6], radius, 24, 0, 1));

        // The disk, leaning a little.
        poses.pushPose();
        poses.mulPose(new Quaternionf().rotationXYZ(0.24F, 0, 0.14F));
        collector.order(1).submitCustomGeometry(poses, Draw.GLOW, (pose, out) -> disk(pose, out, radius, time, light, state.boosted));
        collector.order(1).submitCustomGeometry(poses, Draw.GLOW, (pose, out) -> jets(pose, out, radius, time, light));
        collector.order(0).submitCustomGeometry(poses, Draw.SOLID, (pose, out) -> debris(pose, out, radius, time, light));
        poses.popPose();

        // Rings of machinery that turn around it.
        for (int k = 0; k < 3; k++) {
            int ring = k;
            poses.pushPose();
            poses.mulPose(new Quaternionf().rotationXYZ(time * 0.006F * (k + 1) + k, time * 0.004F * (3 - k), k * 1.1F));
            collector.order(0).submitCustomGeometry(poses, Draw.SOLID, (pose, out) -> machineRing(pose, out, state.scale * (8.2F + 0.42F * ring), light));
            poses.popPose();
        }

        // Light bent around it, which always faces the viewer.
        poses.pushPose();
        poses.mulPose(camera.orientation);
        collector.order(2).submitCustomGeometry(poses, Draw.GLOW, (pose, out) -> {
            halo(pose, out, radius * 1.0F, radius * 1.16F, Draw.alpha(0xFFF2D0, light), 0.05F, time * 0.02F);
            halo(pose, out, radius * 1.02F, radius * 1.75F, Draw.alpha(0xFF8A2A, 0.8F * light), 0.18F, time * 0.03F);
            halo(pose, out, radius * 1.2F, radius * 2.9F, Draw.alpha(0x7A3CFF, 0.35F * light), 0.3F, -time * 0.015F);
        });
        poses.popPose();
    }

    private static void disk(PoseStack.Pose pose, VertexConsumer out, float radius, float time, float light, boolean boosted) {
        int bands = 7;
        int parts = 72;
        float inner = radius * 1.18F;
        float width = radius * 1.65F / bands;
        for (int band = 0; band < bands; band++) {
            float r1 = inner + band * width;
            float r2 = r1 + width;
            float far = (float) band / (bands - 1);
            // The closer in, the faster it goes round.
            float turn = time * 0.05F / (1 + band * 0.45F);
            int hot = far < 0.35F ? Draw.mix(0xFFFFFBEA, 0xFFFFB347, far / 0.35F) : Draw.mix(0xFFFFB347, 0xFFB02A6E, (far - 0.35F) / 0.65F);
            for (int i = 0; i < parts; i++) {
                float a = Mth.TWO_PI * i / parts + turn;
                float b = a + Mth.TWO_PI / parts;
                float angle = Mth.TWO_PI * i / parts;
                float n = Draw.noise(Mth.cos(angle) * 5 + 30, Mth.sin(angle) * 5 + 30, band * 1.7F + 30);
                float strength = Mth.clamp(0.25F + 1.1F * n, 0, 1) * (1 - 0.55F * far) * light * (boosted ? 1.2F : 1);
                int color = Draw.alpha(hot, strength);
                int edge = band == bands - 1 ? hot & 0xFFFFFF : Draw.alpha(hot, strength * 0.7F);
                Draw.strip(pose, out, level(a, r1), level(b, r1), color, level(a, r2), level(b, r2), edge);
            }
        }
    }

    private static Vector3f level(float angle, float radius) {
        return new Vector3f(Mth.cos(angle) * radius, 0, Mth.sin(angle) * radius);
    }

    /** Beams from both poles. The upper one leaves through the top of the casing and climbs into the sky. */
    private static void jets(PoseStack.Pose pose, VertexConsumer out, float radius, float time, float light) {
        for (int sign = -1; sign <= 1; sign += 2) {
            Vector3f from = new Vector3f(0, sign * radius * 0.95F, 0);
            Vector3f to = new Vector3f(0, sign * (sign > 0 ? 70 : 9), 0);
            float width = radius * (0.32F + 0.05F * Mth.sin(time * 0.4F));
            Draw.ray(pose, out, from, to, width, width * 2.4F, Draw.alpha(0x8A5CFF, 0.75F * light), 0x8A5CFF);
            Draw.ray(pose, out, from, to, width * 0.35F, width * 0.7F, Draw.alpha(0xF0E8FF, 0.95F * light), 0xF0E8FF);
        }
    }

    private static void debris(PoseStack.Pose pose, VertexConsumer out, float radius, float time, float light) {
        for (int i = 0; i < 60; i++) {
            float r = radius * (1.7F + 1.15F * Draw.hash(i, 1, 5));
            float angle = Mth.TWO_PI * Draw.hash(i, 2, 5) + time * 0.05F * radius / r;
            float y = (Draw.hash(i, 3, 5) - 0.5F) * 0.5F;
            float size = 0.03F + 0.07F * Draw.hash(i, 4, 5);
            int color = Draw.mix(0xFFFFD890, 0xFF7A3450, Draw.hash(i, 5, 5));
            Draw.box(pose, out, Mth.cos(angle) * r, y, Mth.sin(angle) * r, size, size, size, Draw.scale(color, light));
        }
    }

    private static void machineRing(PoseStack.Pose pose, VertexConsumer out, float radius, float light) {
        int parts = 48;
        for (int i = 0; i < parts; i++) {
            if (i % 12 == 11) {
                continue;
            }
            boolean lamp = i % 6 == 2;
            float a = Mth.TWO_PI * i / parts;
            float b = Mth.TWO_PI * (i + 0.92F) / parts;
            int color = lamp ? Draw.scale(0xFFB48CFF, 0.4F + 0.6F * light) : 0xFF3A3D4C;
            float half = lamp ? 0.17F : 0.13F;
            Vector3f[] p = new Vector3f[8];
            for (int c = 0; c < 8; c++) {
                p[c] = level((c & 1) == 0 ? a : b, radius + ((c & 2) == 0 ? -half : half)).add(0, (c & 4) == 0 ? -half : half, 0);
            }
            Draw.quad(pose, out, p[4], p[5], p[7], p[6], color);
            Draw.quad(pose, out, p[0], p[1], p[3], p[2], Draw.scale(color, 0.6F));
            Draw.quad(pose, out, p[2], p[3], p[7], p[6], Draw.scale(color, 0.8F));
            Draw.quad(pose, out, p[0], p[1], p[5], p[4], Draw.scale(color, 1.2F));
            Draw.quad(pose, out, p[0], p[2], p[6], p[4], Draw.scale(color, 0.7F));
            Draw.quad(pose, out, p[1], p[3], p[7], p[5], Draw.scale(color, 0.7F));
        }
    }

    // ---------------------------------------------------------------- when to draw

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public AABB getRenderBoundingBox(StarReactorBlockEntity reactor) {
        CasingShape next = reactor.showsOutline() ? reactor.nextShape() : null;
        int size = Math.max(reactor.shape().size(), next == null ? 1 : next.size());
        AABB box = new AABB(reactor.getBlockPos()).inflate(size, 1, size).expandTowards(0, size, 0);
        return reactor.isFormed() && reactor.tier() == StarTier.MAX_TIER ? box.expandTowards(0, 70, 0).inflate(16, 0, 16) : box;
    }
}
