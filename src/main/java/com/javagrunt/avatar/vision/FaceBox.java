package com.javagrunt.avatar.vision;

/**
 * Where a face is in the frame, in pixels.
 *
 * @param height forehead to chin
 * @param angle  lean in radians, positive clockwise on screen
 */
public record FaceBox(double centerX, double centerY, double height, double angle) {

    /** A frame position relative to the upright face, in face heights: x right, y down. */
    double[] local(double[] point) {
        double dx = (point[0] - centerX) / height;
        double dy = (point[1] - centerY) / height;
        return new double[] {dx * Math.cos(angle) + dy * Math.sin(angle), -dx * Math.sin(angle) + dy * Math.cos(angle)};
    }
}
