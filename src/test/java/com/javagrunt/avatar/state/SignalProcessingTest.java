package com.javagrunt.avatar.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SignalProcessingTest {

    private static final long MS = 1_000_000L;

    @Test
    void emaMovesTheSameAtAnyFrameRate() {
        EmaFilter at60 = new EmaFilter(0);
        EmaFilter at120 = new EmaFilter(0);
        for (int i = 0; i < 6; i++) {
            at60.update(1, 0.3, 1 / 60.0);
            at120.update(1, 0.3, 1 / 120.0);
            at120.update(1, 0.3, 1 / 120.0);
        }
        assertEquals(at60.value(), at120.value(), 1e-9);
        assertEquals(1 - Math.pow(0.7, 6), at60.value(), 1e-9);
    }

    @Test
    void emaIgnoresBrokenTrackerValues() {
        EmaFilter filter = new EmaFilter(0.5);
        assertEquals(0.5, filter.update(Double.NaN, 1, 1 / 60.0));
    }

    @Test
    void gateNeedsASustainedScoreToFlip() {
        HysteresisGate gate = new HysteresisGate(0.65, 0.35, 500 * MS);
        assertFalse(gate.update(0.9, 0));
        assertFalse(gate.update(0.5, 300 * MS), "dropping below enter restarts the hold");
        assertFalse(gate.update(0.9, 400 * MS));
        assertFalse(gate.update(0.9, 800 * MS));
        assertTrue(gate.update(0.9, 900 * MS));
        assertTrue(gate.update(0.5, 5_000 * MS), "between the thresholds nothing changes");
        assertTrue(gate.update(0.1, 5_100 * MS));
        assertFalse(gate.update(0.1, 5_600 * MS));
    }

    @Test
    void noisyDetectorStillSwitchesOnceEachWay() {
        AccessoryDebouncer debouncer = new AccessoryDebouncer();
        boolean previous = false;
        int flips = 0;
        for (int frame = 0; frame < 300; frame++) {
            double base = frame < 150 ? 0.8 : 0.2;
            double confidence = base + (frame % 3 == 0 ? -0.2 : 0.1); // dips to 0.6, below the enter threshold
            boolean on = debouncer.update(confidence, frame * 33 * MS);
            flips += on != previous ? 1 : 0;
            previous = on;
            if (frame == 60) {
                assertTrue(on, "detected within two seconds");
            }
        }
        assertFalse(previous);
        assertEquals(2, flips);
    }

    @Test
    void calibrationUsesTheMedianSoOneBlinkDoesNotMatter() {
        NeutralCalibrator calibrator = new NeutralCalibrator(3);
        FaceSignals resting = new FaceSignals(4, -2, 1, 0.8, 0.8, 0.2, 0.2, null);
        assertTrue(calibrator.offer(resting).isEmpty(), "inactive until begin()");
        calibrator.begin();
        calibrator.offer(resting);
        calibrator.offer(new FaceSignals(4, -2, 1, 0, 0, 0.2, 0.2, null));
        FaceSignals neutral = calibrator.offer(resting).orElseThrow();
        assertEquals(resting, neutral);
        assertFalse(calibrator.isActive());
        assertEquals(FaceSignals.NEUTRAL, resting.relativeTo(neutral));
    }
}
