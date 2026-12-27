package com.javagrunt.avatar.audio;

import com.javagrunt.avatar.state.Viseme;

/**
 * One analyzed block of microphone audio.
 *
 * @param rmsDb     loudness after gain, in dBFS
 * @param peakDb    highest sample after gain, in dBFS
 * @param gateOpen  whether the noise gate let the block through
 * @param mouthOpen 0 to 1, how far above the gate the voice is
 * @param viseme    best guess at a mouth shape from audio alone
 * @param nanoTime  {@link System#nanoTime()} when the block was analyzed
 */
public record AudioReading(double rmsDb, double peakDb, boolean gateOpen, double mouthOpen,
                           Viseme viseme, long nanoTime) {

    public static final double SILENCE_DB = -90;

    public static AudioReading silence(long nanoTime) {
        return new AudioReading(SILENCE_DB, SILENCE_DB, false, 0, Viseme.CLOSED, nanoTime);
    }
}
