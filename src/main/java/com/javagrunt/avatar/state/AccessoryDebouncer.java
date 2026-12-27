package com.javagrunt.avatar.state;

/**
 * Makes one accessory's AUTO detection steady. The confidence is averaged first, because a single
 * noisy frame would otherwise restart the hold time of the {@link HysteresisGate} over and over.
 *
 * <p>TODO: tune these numbers per accessory once a real detector is plugged in.
 */
public final class AccessoryDebouncer {

    private static final double SCORE_ALPHA = 0.1;
    private static final double ENTER = 0.65;
    private static final double EXIT = 0.35;
    private static final long HOLD_NANOS = 500_000_000L;

    private final EmaFilter score = new EmaFilter(0);
    private final HysteresisGate gate = new HysteresisGate(ENTER, EXIT, HOLD_NANOS);
    private long previousNanos;
    private boolean started;

    public boolean update(double confidence, long nowNanos) {
        double dt = started ? (nowNanos - previousNanos) / 1e9 : 1 / 30.0;
        started = true;
        previousNanos = nowNanos;
        return gate.update(score.update(confidence, SCORE_ALPHA, dt), nowNanos);
    }
}
