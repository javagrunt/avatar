package com.javagrunt.avatar.audio;

/** Conversion of 16-bit signed little-endian PCM. */
final class Pcm {

    private Pcm() {
    }

    /** Averages all channels into {@code out} and returns the number of samples written. */
    static int toMono(byte[] bytes, int length, int channels, float[] out) {
        int frames = Math.min(length / (2 * channels), out.length);
        for (int f = 0; f < frames; f++) {
            int sum = 0;
            for (int c = 0; c < channels; c++) {
                int i = (f * channels + c) * 2;
                sum += (short) ((bytes[i + 1] << 8) | (bytes[i] & 0xFF));
            }
            out[f] = sum / (32768f * channels);
        }
        return frames;
    }
}
