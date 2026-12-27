package com.javagrunt.avatar.vision;

/**
 * One video frame.
 *
 * @param bgr      packed 8-bit BGR rows, top to bottom, {@code width * height * 3} bytes. Treat as read-only.
 * @param nanoTime {@link System#nanoTime()} when the frame arrived
 */
public record CameraFrame(int width, int height, byte[] bgr, long nanoTime) {
}
