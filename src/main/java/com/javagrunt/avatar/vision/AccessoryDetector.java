package com.javagrunt.avatar.vision;

/**
 * Scores which accessories the person is wearing. Runs on the inference thread only.
 *
 * <p>TODO: implement with an image classifier. Return raw confidence: debounce and hysteresis happen
 * in {@link com.javagrunt.avatar.AvatarEngine}. A slow model may cache its last answer and run on
 * every Nth frame.
 */
public interface AccessoryDetector extends AutoCloseable {

    AccessoryScores detect(CameraFrame frame) throws Exception;

    @Override
    default void close() {
    }
}
