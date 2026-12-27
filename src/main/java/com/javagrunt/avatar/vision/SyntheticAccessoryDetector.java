package com.javagrunt.avatar.vision;

import java.util.random.RandomGenerator;

/** Cycles the glasses on and off with noisy confidence, which exercises the AUTO debounce. */
public final class SyntheticAccessoryDetector implements AccessoryDetector {

    private final RandomGenerator random = RandomGenerator.getDefault();
    private long start = -1;

    @Override
    public AccessoryScores detect(CameraFrame frame) {
        if (start < 0) {
            start = frame.nanoTime();
        }
        double t = (frame.nanoTime() - start) / 1e9;
        return new AccessoryScores(score(t, 16));
    }

    private double score(double t, double period) {
        boolean worn = t % period < period / 2;
        return Math.clamp((worn ? 0.8 : 0.2) + (random.nextDouble() - 0.5) * 0.4, 0.0, 1.0);
    }
}
