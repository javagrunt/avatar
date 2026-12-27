package com.javagrunt.avatar.state;

/** Chooses the mouth shape: test selector first, then the camera, then the microphone. */
public final class MouthSource {

    private static final double NEARLY_CLOSED = 0.35;

    private MouthSource() {
    }

    /**
     * @param test     pinned shape, or null
     * @param seen     shape from the camera, or null when there is no face
     * @param seenOpen how open the camera sees the mouth, 0 to 1
     * @param heard    shape guessed from audio
     */
    public static Viseme choose(Viseme test, Viseme seen, double seenOpen, Viseme heard) {
        if (test != null) {
            return test;
        }
        if (seen == null) {
            return heard;
        }
        // Teeth and tongue are hard to see but easy to hear, so sound decides for a nearly closed mouth.
        boolean hiss = heard == Viseme.F_V || heard == Viseme.TH;
        return hiss && seen != Viseme.CLOSED && seenOpen < NEARLY_CLOSED ? heard : seen;
    }
}
