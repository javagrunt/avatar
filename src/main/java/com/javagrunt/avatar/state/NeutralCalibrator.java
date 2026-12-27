package com.javagrunt.avatar.state;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.ToDoubleFunction;

/**
 * Collects raw tracker readings while the user holds a resting face, then reports the median of each
 * signal. The median keeps one blink during calibration from skewing the result.
 */
public final class NeutralCalibrator {

    private final int samplesNeeded;
    private final List<FaceSignals> samples = new ArrayList<>();
    private boolean active;

    public NeutralCalibrator(int samplesNeeded) {
        this.samplesNeeded = samplesNeeded;
    }

    public void begin() {
        samples.clear();
        active = true;
    }

    public void cancel() {
        samples.clear();
        active = false;
    }

    public boolean isActive() {
        return active;
    }

    /** Adds a raw reading; returns the neutral face once enough readings have arrived. */
    public Optional<FaceSignals> offer(FaceSignals raw) {
        if (!active) {
            return Optional.empty();
        }
        samples.add(raw);
        if (samples.size() < samplesNeeded) {
            return Optional.empty();
        }
        FaceSignals neutral = new FaceSignals(
                median(FaceSignals::yaw), median(FaceSignals::pitch), median(FaceSignals::roll),
                median(FaceSignals::leftEyeOpen), median(FaceSignals::rightEyeOpen),
                median(FaceSignals::leftBrow), median(FaceSignals::rightBrow), null, 0,
                median(FaceSignals::gazeX), median(FaceSignals::gazeY), median(FaceSignals::smile), 0);
        cancel();
        return Optional.of(neutral);
    }

    private double median(ToDoubleFunction<FaceSignals> signal) {
        double[] sorted = samples.stream().mapToDouble(signal).sorted().toArray();
        return sorted[sorted.length / 2];
    }
}
