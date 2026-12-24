package com.captaincody.easyenergyexpanded.client;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.captaincody.easyenergyexpanded.crystal.CrystalHolderBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Draws an energy crystal floating over its socket. The fuller it is, the brighter it gets and the more lightning it throws. */
public class CrystalRenderer implements BlockEntityRenderer<CrystalHolderBlockEntity, CrystalRenderer.State> {
    private static final float[] RADIUS = {0.27F, 0.60F, 0.95F, 1.30F, 1.65F, 2.00F, 2.45F};
    private static final float[] HEIGHT = {1.05F, 2.2F, 3.5F, 5.0F, 6.7F, 8.6F, 11.0F};
    private static final int[] COLOR = {0xFF2FC9F0, 0xFF24E6A4, 0xFFF2D22E, 0xFFFF8A2A, 0xFFFF3F6E, 0xFFB45CFF, 0xFFDDF4FF};
    private static final int SIDES = 6;

    public static class State extends BlockEntityRenderState {
        int tier;
        float fill;
        float time;
        long seed;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CrystalHolderBlockEntity holder, State state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(holder, state, partialTick, camera, crumbling);
        state.tier = holder.crystalTier();
        state.fill = holder.fill();
        state.time = holder.getLevel().getGameTime() % 1_728_000 + partialTick;
        state.seed = holder.getBlockPos().asLong();
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.tier == 0) {
            return;
        }
        float radius = RADIUS[state.tier - 1];
        float height = HEIGHT[state.tier - 1];
        int color = COLOR[state.tier - 1];
        float time = state.time;
        // Even a nearly empty crystal glimmers a little.
        float charge = state.fill <= 0 ? 0 : 0.25F + 0.75F * state.fill;
        float pulse = 1 + 0.08F * Mth.sin(time * 0.12F + state.seed);
        poses.pushPose();
        // The energy belongs to the corner holder, but the crystal stands in the middle of its square.
        poses.translate(state.tier / 2.0F, 0.58F + 0.03F * state.tier * (1 + Mth.sin(time * 0.05F + state.seed)), state.tier / 2.0F);

        poses.pushPose();
        poses.mulPose(new Quaternionf().rotationY(time * 0.012F));
        collector.order(0).submitCustomGeometry(poses, Draw.SOLID, (pose, out) -> body(pose, out, radius, height, color, charge));
        if (charge > 0) {
            collector.order(1).submitCustomGeometry(poses, Draw.GLOW, (pose, out) -> edges(pose, out, radius, height, color, charge * pulse, time));
        }
        if (state.tier >= 3) {
            collector.order(0).submitCustomGeometry(poses, Draw.SOLID, (pose, out) -> shards(pose, out, state.tier, radius, height, color, charge, time));
        }
        poses.popPose();

        if (charge > 0) {
            collector.order(1).submitCustomGeometry(poses, Draw.GLOW, (pose, out) -> lightning(pose, out, state, radius, height, color, charge));
            poses.pushPose();
            poses.translate(0, height / 2, 0);
            // Turns to the viewer, but stays upright.
            poses.mulPose(new Quaternionf().rotationY(yaw(camera.orientation)));
            collector.order(2).submitCustomGeometry(poses, Draw.GLOW, (pose, out) -> aura(pose, out, radius, height, color, 0.5F * charge * pulse));
            poses.popPose();
        }
        poses.popPose();
    }

    private static float yaw(Quaternionf orientation) {
        Vector3f toViewer = orientation.transform(new Vector3f(0, 0, 1));
        return (float) Mth.atan2(toViewer.x, toViewer.z);
    }

    /** How wide the crystal is at each height, both from 0 to 1. */
    private static final float[][] PROFILE = {{0, 0.05F}, {0.16F, 0.8F}, {0.68F, 1}, {1, 0}};

    private static Vector3f corner(int side, float[] ring, float radius, float height) {
        float angle = Mth.TWO_PI * side / SIDES;
        // Every other corner of the upper ring sits lower, so that it looks grown and not made.
        float y = ring[0] + (ring[0] == 0.68F && side % 2 == 0 ? -0.07F : 0);
        return new Vector3f(Mth.cos(angle) * ring[1] * radius, y * height, Mth.sin(angle) * ring[1] * radius);
    }

    private static void body(PoseStack.Pose pose, VertexConsumer out, float radius, float height, int color, float charge) {
        int lit = Draw.mix(Draw.scale(color, 0.3F), color, charge);
        for (int i = 0; i < SIDES; i++) {
            // Facets catch the light differently.
            float shade = 0.62F + 0.38F * Mth.cos(Mth.TWO_PI * (i + 0.5F) / SIDES - 0.8F);
            for (int ring = 0; ring < PROFILE.length - 1; ring++) {
                int facet = Draw.scale(ring == 2 ? Draw.mix(lit, 0xFFFFFFFF, 0.15F + 0.3F * charge) : lit, shade * (ring == 0 ? 0.75F : 1));
                Draw.quad(pose, out, corner(i, PROFILE[ring], radius, height), corner(i + 1, PROFILE[ring], radius, height),
                        corner(i + 1, PROFILE[ring + 1], radius, height), corner(i, PROFILE[ring + 1], radius, height), facet);
            }
        }
    }

    /** Glowing edges, with charge running up them. */
    private static void edges(PoseStack.Pose pose, VertexConsumer out, float radius, float height, int color, float charge, float time) {
        float width = 0.02F + radius * 0.05F;
        for (int i = 0; i < SIDES; i++) {
            for (int ring = 0; ring < PROFILE.length - 1; ring++) {
                Vector3f from = corner(i, PROFILE[ring], radius * 1.01F, height);
                Vector3f to = corner(i, PROFILE[ring + 1], radius * 1.01F, height);
                int steps = ring == 1 ? 6 : 3;
                for (int s = 0; s < steps; s++) {
                    float t = (float) s / steps;
                    float y = Mth.lerp(t, PROFILE[ring][0], PROFILE[ring + 1][0]);
                    float run = Mth.square(Math.max(0, Mth.sin(y * 7 - time * 0.12F + i * 2.1F)));
                    int glow = Draw.alpha(Draw.mix(color, 0xFFFFFFFF, 0.3F + 0.5F * run), Math.min(1, charge * (0.35F + 0.65F * run)));
                    Draw.ray(pose, out, new Vector3f(from).lerp(to, t), new Vector3f(from).lerp(to, (s + 1.0F) / steps), width, width, glow, glow);
                }
            }
        }
    }

    /** Splinters that circle the big ones. */
    private static void shards(PoseStack.Pose pose, VertexConsumer out, int tier, float radius, float height, int color, float charge, float time) {
        for (int i = 0; i < tier * 3; i++) {
            float angle = Mth.TWO_PI * i / (tier * 3) - time * 0.03F;
            float r = radius * (1.25F + 0.15F * Draw.hash(i, 1, 9));
            float y = height * (0.2F + 0.6F * Draw.hash(i, 2, 9)) + 0.15F * Mth.sin(time * 0.07F + i);
            float size = 0.04F + 0.012F * tier;
            Draw.box(pose, out, Mth.cos(angle) * r, y, Mth.sin(angle) * r, size, size * 2.4F, size,
                    Draw.mix(Draw.scale(color, 0.4F), Draw.mix(color, 0xFFFFFFFF, 0.4F), charge));
        }
    }

    /** Bolts between the rim of the socket and the crystal. */
    private static void lightning(PoseStack.Pose pose, VertexConsumer out, State state, float radius, float height, int color, float charge) {
        int bolts = 2 + state.tier;
        for (int i = 0; i < bolts; i++) {
            long beat = (long) ((state.time + i * 1.7F) / 4);
            if (Draw.hash(state.seed + beat, i, 1) > 0.15F + 0.5F * charge) {
                continue;
            }
            float angle = Mth.TWO_PI * Draw.hash(state.seed + beat, i, 2);
            float rim = state.tier * 0.46F;
            // Where that direction leaves the square socket.
            float edge = rim / Math.max(Math.abs(Mth.cos(angle)), Math.abs(Mth.sin(angle)));
            Vector3f from = new Vector3f(Mth.cos(angle) * edge, -0.1F, Mth.sin(angle) * edge);
            float turned = angle + 0.8F * (Draw.hash(state.seed + beat, i, 3) - 0.5F);
            float up = height * (0.2F + 0.55F * Draw.hash(state.seed + beat, i, 4));
            Vector3f to = new Vector3f(Mth.cos(turned) * radius * 0.9F, up, Mth.sin(turned) * radius * 0.9F);
            Draw.bolt(pose, out, from, to, 0.18F * state.tier + 0.05F, 0.025F + 0.012F * state.tier, Draw.alpha(color, 0.9F), state.seed + beat * 7 + i);
        }
    }

    /** Soft light around the whole crystal. */
    private static void aura(PoseStack.Pose pose, VertexConsumer out, float radius, float height, int color, float strength) {
        int parts = 32;
        Vector3f middle = new Vector3f();
        int in = Draw.alpha(color, strength);
        for (int i = 0; i < parts; i++) {
            float a = Mth.TWO_PI * i / parts;
            float b = Mth.TWO_PI * (i + 1) / parts;
            Draw.glow(pose, out, middle, in, new Vector3f(Mth.cos(a) * radius * 2.4F, Mth.sin(a) * height * 0.72F, 0), color & 0xFFFFFF,
                    new Vector3f(Mth.cos(b) * radius * 2.4F, Mth.sin(b) * height * 0.72F, 0), color & 0xFFFFFF);
        }
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public AABB getRenderBoundingBox(CrystalHolderBlockEntity holder) {
        int tier = holder.crystalTier();
        return new AABB(holder.getBlockPos()).expandTowards(tier, 1 + 2 * tier, tier).inflate(1);
    }
}
