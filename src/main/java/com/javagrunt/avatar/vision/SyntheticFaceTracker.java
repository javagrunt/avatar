package com.javagrunt.avatar.vision;

import java.util.Optional;
import java.util.random.RandomGenerator;

import com.javagrunt.avatar.state.FaceSignals;

/** Fakes an idling person: slow head sway, blinks, brow movement and a little sensor noise. */
public final class SyntheticFaceTracker implements FaceTracker {

    private static final double BLINK_PERIOD = 3.7;
    private static final double BLINK_LENGTH = 0.16;

    private final RandomGenerator random = RandomGenerator.getDefault();
    private long start = -1;

    @Override
    public Optional<FaceSignals> track(CameraFrame frame) {
        if (start < 0) {
            start = frame.nanoTime();
        }
        double t = (frame.nanoTime() - start) / 1e9;
        double eyes = t % BLINK_PERIOD > BLINK_PERIOD - BLINK_LENGTH ? 0 : 1;
        double brow = Math.max(0, Math.sin(t * 0.55)) * 0.7;
        return Optional.of(new FaceSignals(
                14 * Math.sin(t * 0.6) + noise(0.8),
                6 * Math.sin(t * 0.43 + 1) + noise(0.6),
                5 * Math.sin(t * 0.37 + 2) + noise(0.4),
                eyes, eyes,
                brow + noise(0.05), brow * 0.8 + noise(0.05),
                null, 0,
                0.6 * Math.sin(t * 0.8), 0.3 * Math.sin(t * 0.5), Math.max(0, Math.sin(t * 0.3)),
                Math.max(0, Math.sin(t * 0.3 + Math.PI)) * 0.9)); // smiles and puckers take turns
    }

    private double noise(double amount) {
        return (random.nextDouble() * 2 - 1) * amount;
    }
}
