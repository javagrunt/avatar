package com.javagrunt.avatar.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.javagrunt.avatar.state.Viseme;
import org.junit.jupiter.api.Test;

class AudioAnalyzerTest {

    private static final double RATE = 48_000;
    private static final long BLOCK = 20_000_000L;

    private final AudioAnalyzer analyzer = new AudioAnalyzer();

    private static float[] sine(double hz, double amplitude) {
        float[] samples = new float[960];
        for (int i = 0; i < samples.length; i++) {
            samples[i] = (float) (amplitude * Math.sin(2 * Math.PI * hz * i / RATE));
        }
        return samples;
    }

    private AudioReading analyze(float[] samples, double gain, long at) {
        return analyzer.analyze(samples, samples.length, RATE, gain, -45, at);
    }

    @Test
    void measuresRmsAndPeakInDecibels() {
        AudioReading reading = analyze(sine(500, 0.5), 0, 0);
        assertEquals(-9.03, reading.rmsDb(), 0.05);
        assertEquals(-6.02, reading.peakDb(), 0.05);
        assertEquals(-3.03, analyze(sine(500, 0.5), 6, BLOCK).rmsDb(), 0.05);
    }

    @Test
    void gateClosesTheMouthOnlyAfterTheHold() {
        assertTrue(analyze(sine(500, 0.3), 0, 0).gateOpen());
        assertTrue(analyze(new float[960], 0, 100_000_000L).gateOpen());
        AudioReading closed = analyze(new float[960], 0, 200_000_000L);
        assertFalse(closed.gateOpen());
        assertEquals(Viseme.CLOSED, closed.viseme());
        assertEquals(0, closed.mouthOpen());
    }

    @Test
    void frequencyContentPicksTheViseme() {
        assertEquals(Viseme.A_O, analyze(sine(400, 0.3), 0, 0).viseme());
        assertEquals(Viseme.A_O, analyze(sine(6_000, 0.3), 0, BLOCK).viseme(), "held to avoid flicker");
        assertEquals(Viseme.F_V, analyze(sine(6_000, 0.3), 0, 5 * BLOCK).viseme());
        assertEquals(Viseme.TH, analyze(sine(3_500, 0.3), 0, 10 * BLOCK).viseme());
        assertEquals(Viseme.E_EE, analyze(sine(1_800, 0.3), 0, 15 * BLOCK).viseme());
    }

    @Test
    void decodesSignedLittleEndianStereo() {
        float[] out = new float[1];
        byte[] frame = {0x00, 0x40, 0x00, (byte) 0x80}; // +16384 and -32768
        assertEquals(1, Pcm.toMono(frame, 4, 2, out));
        assertEquals(-0.25f, out[0]);
    }
}
