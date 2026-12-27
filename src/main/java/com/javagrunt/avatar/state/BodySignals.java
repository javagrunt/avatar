package com.javagrunt.avatar.state;

/**
 * One reading from a body tracker.
 *
 * @param x     base of the neck in frame pixels, positive toward screen right
 * @param y     base of the neck in frame pixels, positive down
 * @param size  face height in frame pixels
 * @param left  the arm on screen left
 * @param right the arm on screen right
 */
public record BodySignals(double x, double y, double size, ArmPose left, ArmPose right) {

    /** Swaps left and right around the middle of the frame, so the avatar moves like a mirror image. */
    public BodySignals mirrored() {
        return new BodySignals(-x, y, size, right, left);
    }
}
