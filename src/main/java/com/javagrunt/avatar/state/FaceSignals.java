package com.javagrunt.avatar.state;

/**
 * One reading from a face tracker.
 *
 * @param yaw          head turn in degrees, positive toward screen right
 * @param pitch        head tilt in degrees, positive looking down
 * @param roll         head lean in degrees, positive clockwise on screen
 * @param leftEyeOpen  0 closed to 1 open, for the eye on screen left
 * @param rightEyeOpen 0 closed to 1 open, for the eye on screen right
 * @param leftBrow     -1 lowered to 1 raised, for the brow on screen left
 * @param rightBrow    -1 lowered to 1 raised, for the brow on screen right
 * @param viseme       mouth shape seen by the camera, or null to use the audio fallback
 * @param mouthOpen    0 closed to 1 wide open, used only with a non-null viseme
 */
public record FaceSignals(double yaw, double pitch, double roll,
                          double leftEyeOpen, double rightEyeOpen,
                          double leftBrow, double rightBrow,
                          Viseme viseme, double mouthOpen) {

    public static final FaceSignals NEUTRAL = new FaceSignals(0, 0, 0, 1, 1, 0, 0, null);

    /** A reading without mouth information. */
    public FaceSignals(double yaw, double pitch, double roll, double leftEyeOpen, double rightEyeOpen,
                       double leftBrow, double rightBrow, Viseme viseme) {
        this(yaw, pitch, roll, leftEyeOpen, rightEyeOpen, leftBrow, rightBrow, viseme, 0);
    }

    /** Swaps left and right, so the avatar moves like a mirror image. */
    public FaceSignals mirrored() {
        return new FaceSignals(-yaw, pitch, -roll, rightEyeOpen, leftEyeOpen, rightBrow, leftBrow, viseme, mouthOpen);
    }

    /** Re-expresses this reading relative to the user's own resting face. */
    public FaceSignals relativeTo(FaceSignals neutral) {
        return new FaceSignals(
                yaw - neutral.yaw, pitch - neutral.pitch, roll - neutral.roll,
                eyeRatio(leftEyeOpen, neutral.leftEyeOpen),
                eyeRatio(rightEyeOpen, neutral.rightEyeOpen),
                Math.clamp(leftBrow - neutral.leftBrow, -1.0, 1.0),
                Math.clamp(rightBrow - neutral.rightBrow, -1.0, 1.0),
                viseme, mouthOpen);
    }

    private static double eyeRatio(double open, double neutralOpen) {
        return Math.clamp(open / Math.max(0.1, neutralOpen), 0.0, 1.0);
    }
}
