package com.javagrunt.avatar.state;

/**
 * Exponential moving average. Alpha is defined per 60 Hz frame and corrected for the real elapsed
 * time, so motion looks the same on a 60 Hz and a 120 Hz display. Alpha 1 means no smoothing.
 */
public final class EmaFilter {

    private static final double REFERENCE_HZ = 60.0;

    private double value;

    public EmaFilter(double initial) {
        this.value = initial;
    }

    public double update(double target, double alpha, double dtSeconds) {
        if (Double.isFinite(target)) {
            value += (target - value) * timeCorrected(alpha, dtSeconds);
        }
        return value;
    }

    public double value() {
        return value;
    }

    public static double timeCorrected(double alpha, double dtSeconds) {
        double a = Math.clamp(alpha, 0.0, 1.0);
        return 1.0 - Math.pow(1.0 - a, Math.max(0.0, dtSeconds) * REFERENCE_HZ);
    }
}
