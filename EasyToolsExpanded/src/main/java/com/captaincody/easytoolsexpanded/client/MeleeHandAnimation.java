package com.captaincody.easytoolsexpanded.client;

import com.captaincody.easytoolsexpanded.move.MoveState;
import com.captaincody.easytoolsexpanded.move.WeaponMoves;
import com.captaincody.easytoolsexpanded.tool.ToolType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * First-person swings: the longsword slashes from one side and then the other, the rapier and dagger stab, the
 * claymore chops down from overhead, and the polearm thrusts. At rest and while blocking, vanilla's pose is used.
 */
public final class MeleeHandAnimation implements IClientItemExtensions {
    private final ToolType type;

    public MeleeHandAnimation(ToolType type) {
        this.type = type;
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
            float partialTick, float equip, float swing) {
        MoveState state = WeaponMoves.state(player);
        boolean slamming = this.type == ToolType.POLEARM && state.slam() != MoveState.Slam.NONE && arm == player.getMainArm();
        if (player.isUsingItem() || (swing <= 0.0F && !slamming)) {
            return false;
        }
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        // Out fast, back slowly.
        float out = Mth.sin(Mth.sqrt(swing) * Mth.PI);

        if (slamming) {
            boolean falling = state.slam() == MoveState.Slam.FALLING;
            hold(pose, side, equip, -0.15F, falling ? 0.1F : 0.35F, falling ? -0.3F : 0.0F);
            pose.mulPose(Axis.XP.rotationDegrees(falling ? -135.0F : 25.0F));
            return true;
        }
        // Vanilla drops the hand while an attack recharges. Ease into that, so the swing itself stays in view.
        equip *= swing * swing;
        switch (this.type) {
            case LONGSWORD -> {
                // The blade lies over and crosses the view; the second swing crosses back.
                float across = state.isBackhand() ? 1.0F - swing : swing;
                hold(pose, side, equip, (0.35F - 1.1F * across) * out, 0.3F * out, -0.25F * out);
                pose.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(across, -50.0F, 80.0F) * out));
                pose.mulPose(Axis.XP.rotationDegrees(-50.0F * out));
            }
            case RAPIER -> {
                hold(pose, side, equip, -0.38F * out, 0.3F * out, -0.7F * out);
                pose.mulPose(Axis.XP.rotationDegrees(-62.0F * out));
            }
            case DAGGER -> {
                hold(pose, side, equip, -0.3F * out, 0.28F * out, -0.45F * out);
                pose.mulPose(Axis.YP.rotationDegrees(side * 15.0F * out));
                pose.mulPose(Axis.XP.rotationDegrees(-60.0F * out));
            }
            case CLAYMORE -> {
                // Lift for the first quarter, then bring it down hard.
                float lift = swing < 0.25F ? Mth.sin(swing / 0.25F * Mth.HALF_PI) : Math.max(0.0F, 1.0F - (swing - 0.25F) / 0.15F);
                float chop = swing < 0.25F ? 0.0F : Mth.sin(Mth.sqrt((swing - 0.25F) / 0.75F) * Mth.PI);
                hold(pose, side, equip, -0.35F * Math.max(lift, chop), 0.35F * lift + 0.25F * chop, -0.5F * chop);
                pose.mulPose(Axis.XP.rotationDegrees(30.0F * lift - 80.0F * chop));
                pose.mulPose(Axis.ZP.rotationDegrees(side * 12.0F * chop));
            }
            case POLEARM -> {
                hold(pose, side, equip, -0.3F * out, 0.2F * out, -0.95F * out);
                pose.mulPose(Axis.XP.rotationDegrees(-58.0F * out));
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Vanilla's resting place for a held item, moved by an offset (x is towards the outside of the screen). */
    private static void hold(PoseStack pose, int side, float equip, float x, float y, float z) {
        pose.translate(side * (0.56F + x), -0.52F - 0.6F * equip + y, -0.72F + z);
    }
}
