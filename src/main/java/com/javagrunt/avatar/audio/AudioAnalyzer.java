package com.javagrunt.avatar.audio;

import com.javagrunt.avatar.state.Viseme;

/**
 * Turns PCM blocks into levels and a rough viseme. One instance belongs to one capture thread.
 *
 * <p>The viseme guess uses loudness plus zero-crossing rate: hissy consonants cross zero often, open
 * vowels rarely. It gives believable lip flap, and cannot tell similar sounds apart.
 *
 * <p>TODO: replace {@link #classify} with a spectral or model-based classifier for real visemes.
 */
public final class AudioAnalyzer {

    private static final double GATE_HYSTERESIS_DB = 4;
    private static final long GATE_HOLD_NANOS = 150_000_000L;
    private static final long VISEME_HOLD_NANOS = 70_000_000L;
    private static final double FULL_OPEN_ABOVE_GATE_DB = 30;

    private boolean gateOpen;
    private long lastAboveGate;
    private Viseme viseme = Viseme.CLOSED;
    private long visemeSince;

    /**
     * @param samples mono samples in the range -1 to 1
     * @param count   how many entries of {@code samples} are valid
     */
    public AudioReading analyze(float[] samples, int count, double sampleRate, double gainDb, double gateDb,
                                long nowNanos) {
        if (count == 0) {
            return AudioReading.silence(nowNanos);
        }
        double sumSquares = 0;
        double peak = 0;
        int crossings = 0;
        for (int i = 0; i < count; i++) {
            double s = samples[i];
            sumSquares += s * s;
            peak = Math.max(peak, Math.abs(s));
            if (i > 0 && (samples[i - 1] >= 0) != (s >= 0)) {
                crossings++;
            }
        }
        double rmsDb = toDb(Math.sqrt(sumSquares / count), gainDb);
        double peakDb = toDb(peak, gainDb);

        updateGate(rmsDb, gateDb, nowNanos);
        double mouthOpen = gateOpen ? Math.clamp((rmsDb - gateDb) / FULL_OPEN_ABOVE_GATE_DB, 0.0, 1.0) : 0;
        double crossingsPerSecond = crossings * sampleRate / count;
        updateViseme(gateOpen ? classify(crossingsPerSecond) : Viseme.CLOSED, nowNanos);
        return new AudioReading(rmsDb, peakDb, gateOpen, mouthOpen, viseme, nowNanos);
    }

    private void updateGate(double rmsDb, double gateDb, long now) {
        double threshold = gateOpen ? gateDb - GATE_HYSTERESIS_DB : gateDb;
        if (rmsDb >= threshold) {
            gateOpen = true;
            lastAboveGate = now;
        } else if (now - lastAboveGate > GATE_HOLD_NANOS) {
            gateOpen = false;
        }
    }

    private void updateViseme(Viseme candidate, long now) {
        if (candidate != viseme && (viseme == Viseme.CLOSED || now - visemeSince >= VISEME_HOLD_NANOS)) {
            viseme = candidate;
            visemeSince = now;
        }
    }

    static Viseme classify(double crossingsPerSecond) {
        if (crossingsPerSecond > 9_000) {
            return Viseme.F_V;
        }
        if (crossingsPerSecond > 5_500) {
            return Viseme.TH;
        }
        return crossingsPerSecond > 2_200 ? Viseme.E_EE : Viseme.A_O;
    }

    private static double toDb(double linear, double gainDb) {
        if (linear <= 0) {
            return AudioReading.SILENCE_DB;
        }
        return Math.clamp(20 * Math.log10(linear) + gainDb, AudioReading.SILENCE_DB, 0.0);
    }
}
