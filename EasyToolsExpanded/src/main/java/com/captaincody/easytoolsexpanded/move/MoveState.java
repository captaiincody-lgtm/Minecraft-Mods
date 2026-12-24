package com.captaincody.easytoolsexpanded.move;

/**
 * What a player's weapon move is in the middle of. The player's own client and the server each keep one and run the
 * same steps, so moves feel instant; damage is only ever decided by the server. Never saved.
 */
public final class MoveState {
    /** Set when a longsword hit lands, and acted on at the end of the tick, once the hit's damage is worked out. */
    boolean opening;
    boolean closing;
    /** Ticks left to use the quick second longsword swing. */
    int comboTicks;
    /** Ticks left of drawing the second swing, which comes from the other side. */
    int backhandTicks;

    Slam slam = Slam.NONE;
    int slamTicks;
    boolean leftGround;

    /** The steps of the polearm's leap. */
    public enum Slam { NONE, RISING, FALLING }

    /** Whether the hit being dealt right now is the first of a longsword combo. */
    public boolean isOpeningCombo() {
        return this.opening;
    }

    public boolean isBackhand() {
        return this.backhandTicks > 0;
    }

    public Slam slam() {
        return this.slam;
    }

    void endSlam() {
        this.slam = Slam.NONE;
        this.slamTicks = 0;
        this.leftGround = false;
    }
}
