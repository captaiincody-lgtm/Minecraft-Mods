package com.captaincody.easytoolsexpanded.move;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.registry.ModAttachments;
import com.captaincody.easytoolsexpanded.tool.ToolBuilder;
import com.captaincody.easytoolsexpanded.tool.ToolType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * How each melee weapon handles. The rapier dashes forward, the dagger dashes back, the polearm leaps up and slams
 * down (all on right-click), and the longsword follows a hit with a quick second one. The claymore's block is a
 * vanilla item component (see {@link com.captaincody.easytoolsexpanded.item.EteMeleeItem}).
 *
 * <p>Every number to tune is at the top. Times are in ticks (20 per second), speeds in blocks per tick.
 */
public final class WeaponMoves {
    // Rapier and dagger. From a standstill a dash covers about 4 blocks, or about twice that in mid-jump.
    public static final double RAPIER_DASH_SPEED = 1.0;
    public static final int RAPIER_DASH_COOLDOWN = 30;
    public static final double DAGGER_DASH_SPEED = 0.9;
    public static final int DAGGER_DASH_COOLDOWN = 30;
    /** The little hop that carries a dash over the ground instead of scraping along it. */
    private static final double DASH_HOP = 0.2;
    /** Hunger, the same as one sprinting jump. */
    private static final float DASH_EXHAUSTION = 0.2F;

    /** A target can be hurt again this soon after a dagger hit (other weapons: 10 ticks). */
    public static final int DAGGER_HIT_GAP = 3;
    /** Share of the normal knockback, so quick stabs don't push the target out of reach. */
    public static final float DAGGER_KNOCKBACK = 0.4F;

    // Longsword.
    /** How long after a full-strength hit the quick second swing stays available. */
    public static final int COMBO_WINDOW = 20;
    /** Swing speed multiplier for the second swing: about 5 ticks instead of 18. */
    public static final double COMBO_SPEED = 3.6;
    public static final int COMBO_HIT_GAP = 3;

    // Claymore block.
    /** Share of the damage from the front that a claymore block stops (a shield stops all of it). */
    public static final float CLAYMORE_BLOCK = 0.6F;
    /** Seconds before the block takes effect (shield: 0.25). */
    public static final float CLAYMORE_BLOCK_DELAY = 0.15F;

    // Polearm.
    /** Lifts the player about 4.5 blocks. */
    public static final double LEAP_SPEED = 0.85;
    public static final double SLAM_SPEED = 1.6;
    public static final int LEAP_COOLDOWN = 80;
    public static final double SLAM_RADIUS = 3.0;
    /** Slam damage compared to a normal full-strength hit. */
    public static final float SLAM_DAMAGE = 1.25F;
    private static final double SLAM_KNOCKBACK = 0.7;
    /** Blocks of falling a slam makes safe: the leap itself and some spare. */
    public static final double SLAM_SAFE_FALL = 10.0;
    private static final int SLAM_WEAR = 2;
    /** Give up on a slam that never took off, or never landed. */
    private static final int SLAM_TAKEOFF_LIMIT = 20;
    private static final int SLAM_LIMIT = 200;

    private static final Identifier COMBO_ID = EasyToolsExpanded.id("longsword_combo");

    private WeaponMoves() {}

    public static MoveState state(Player player) {
        return player.getData(ModAttachments.MOVE);
    }

    /** Whether the player's main hand holds this weapon, not Broken. */
    public static boolean holds(Player player, ToolType type) {
        ItemStack stack = player.getMainHandItem();
        return ToolType.of(stack.getItem()) == type && !ToolBuilder.isBroken(stack);
    }

    // ---------------------------------------------------------------- right-click moves

    /**
     * Start the weapon's right-click move. Runs on the player's client and on the server. PASS (no move, or not now)
     * lets the off hand act instead. A move answers CONSUME: anything more would swing the arm and reset the attack.
     */
    public static InteractionResult use(Player player, ItemStack stack, ToolType type) {
        if (player.isPassenger() || player.getAbilities().flying || player.isFallFlying()) {
            return InteractionResult.PASS;
        }
        return switch (type) {
            case RAPIER -> dash(player, stack, RAPIER_DASH_SPEED, RAPIER_DASH_COOLDOWN);
            case DAGGER -> dash(player, stack, -DAGGER_DASH_SPEED, DAGGER_DASH_COOLDOWN);
            case POLEARM -> leap(player, stack);
            default -> InteractionResult.PASS;
        };
    }

    /** A burst of speed along the ground where the player faces (backwards if negative), keeping any jump. */
    private static InteractionResult dash(Player player, ItemStack stack, double speed, int cooldown) {
        Vec3 facing = Vec3.directionFromRotation(0.0F, player.getYRot());
        double up = player.onGround() ? DASH_HOP : player.getDeltaMovement().y;
        player.setDeltaMovement(facing.x * speed, up, facing.z * speed);
        player.getCooldowns().addCooldown(stack, cooldown);
        if (player.level() instanceof ServerLevel level) {
            player.causeFoodExhaustion(DASH_EXHAUSTION);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.5F, 1.7F);
            level.sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 0.1, player.getZ(), 6, 0.2, 0.05, 0.2, 0.02);
        }
        return InteractionResult.CONSUME;
    }

    private static InteractionResult leap(Player player, ItemStack stack) {
        MoveState state = state(player);
        if (!player.onGround() || player.isInWater() || state.slam != MoveState.Slam.NONE) {
            return InteractionResult.PASS;
        }
        state.endSlam();
        state.slam = MoveState.Slam.RISING;
        player.setDeltaMovement(0.0, LEAP_SPEED, 0.0);
        player.getCooldowns().addCooldown(stack, LEAP_COOLDOWN);
        if (player.level() instanceof ServerLevel level) {
            player.causeFoodExhaustion(DASH_EXHAUSTION);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6F, 0.8F);
        }
        return InteractionResult.CONSUME;
    }

    // ---------------------------------------------------------------- longsword

    /** A longsword swing is about to hit: a full-strength hit opens the combo, the next one ends it. */
    public static void onAttack(Player player) {
        if (!holds(player, ToolType.LONGSWORD) || player.getAttackStrengthScale(0.5F) <= 0.9F) {
            return;
        }
        MoveState state = state(player);
        if (state.comboTicks > 0) {
            state.closing = true;
        } else {
            state.opening = true;
        }
    }

    // ---------------------------------------------------------------- every tick

    public static void tick(Player player) {
        MoveState state = state(player);
        tickCombo(player, state);
        if (state.slam != MoveState.Slam.NONE) {
            tickSlam(player, state);
        }
    }

    private static void tickCombo(Player player, MoveState state) {
        if (state.backhandTicks > 0) {
            state.backhandTicks--;
        }
        if (state.opening) {
            state.opening = false;
            state.comboTicks = COMBO_WINDOW;
            setComboSpeed(player, true);
        } else if (state.closing) {
            state.closing = false;
            state.comboTicks = 0;
            state.backhandTicks = 8;
            setComboSpeed(player, false);
        } else if (state.comboTicks > 0 && (--state.comboTicks == 0 || !holds(player, ToolType.LONGSWORD))) {
            state.comboTicks = 0;
            setComboSpeed(player, false);
        }
    }

    private static void setComboSpeed(Player player, boolean quick) {
        AttributeInstance speed = player.getAttribute(Attributes.ATTACK_SPEED);
        if (speed == null) {
            return;
        }
        speed.removeModifier(COMBO_ID);
        if (quick) {
            speed.addTransientModifier(new AttributeModifier(COMBO_ID, COMBO_SPEED - 1.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void tickSlam(Player player, MoveState state) {
        state.slamTicks++;
        boolean grounded = player.onGround();
        state.leftGround |= !grounded;
        if (!player.isAlive() || player.isInWater() || player.isPassenger() || player.getAbilities().flying || player.isFallFlying()
                || state.slamTicks > SLAM_LIMIT || (!state.leftGround && state.slamTicks > SLAM_TAKEOFF_LIMIT)) {
            state.endSlam();
            return;
        }
        if (state.leftGround && grounded) {
            state.endSlam();
            if (player.level() instanceof ServerLevel level && holds(player, ToolType.POLEARM)) {
                slam(level, player);
            }
            return;
        }
        // The player's own client moves the player; the server hears about it.
        if (player.isLocalPlayer() && state.slam == MoveState.Slam.RISING && state.leftGround && player.getDeltaMovement().y <= 0.0) {
            state.slam = MoveState.Slam.FALLING;
            player.setDeltaMovement(0.0, -SLAM_SPEED, 0.0);
        }
    }

    /** The landing: hurts and throws back everything close by. */
    private static void slam(ServerLevel level, Player player) {
        ItemStack weapon = player.getMainHandItem();
        DamageSource source = level.damageSources().playerAttack(player);
        float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) * SLAM_DAMAGE;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(SLAM_RADIUS, 1.0, SLAM_RADIUS))) {
            if (target == player || player.isAlliedTo(target) || (target instanceof ArmorStand stand && stand.isMarker())
                    || !player.hasLineOfSight(target)) {
                continue;
            }
            double dx = target.getX() - player.getX();
            double dz = target.getZ() - player.getZ();
            double reach = SLAM_RADIUS + target.getBbWidth() / 2.0;
            if (dx * dx + dz * dz > reach * reach) {
                continue;
            }
            if (target.hurtServer(level, source, EnchantmentHelper.modifyDamage(level, weapon, target, source, damage))) {
                target.knockback(SLAM_KNOCKBACK, -dx, -dz);
                EnchantmentHelper.doPostAttackEffects(level, target, source);
            }
        }
        weapon.hurtAndBreak(SLAM_WEAR, player, EquipmentSlot.MAINHAND);
        player.resetAttackStrengthTicker();
        player.swing(InteractionHand.MAIN_HAND, true);

        BlockPos ground = player.getOnPos();
        BlockState block = level.getBlockState(ground);
        if (!block.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block), player.getX(), player.getY() + 0.1, player.getZ(),
                    80, SLAM_RADIUS / 2.0, 0.1, SLAM_RADIUS / 2.0, 0.2);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
