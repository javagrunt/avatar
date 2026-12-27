package com.javagrunt.avatar.state;

/**
 * Turns a noisy confidence score into a stable boolean. The score must stay at or above
 * {@code enter} (or at or below {@code exit}) for {@code holdNanos} before the output flips.
 */
public final class HysteresisGate {

    private final double enter;
    private final double exit;
    private final long holdNanos;

    private boolean on;
    private boolean pending;
    private long pendingSince;

    public HysteresisGate(double enter, double exit, long holdNanos) {
        if (exit > enter) {
            throw new IllegalArgumentException("exit threshold must not exceed enter threshold");
        }
        this.enter = enter;
        this.exit = exit;
        this.holdNanos = holdNanos;
    }

    public boolean update(double score, long nowNanos) {
        boolean wantsFlip = on ? score <= exit : score >= enter;
        if (!wantsFlip) {
            pending = false;
        } else if (!pending) {
            pending = true;
            pendingSince = nowNanos;
        }
        if (pending && nowNanos - pendingSince >= holdNanos) {
            on = !on;
            pending = false;
        }
        return on;
    }

    public boolean isOn() {
        return on;
    }
}
