package com.javagrunt.avatar.vision;

import com.javagrunt.avatar.state.FaceSignals;

/**
 * The result of running inference on one frame.
 *
 * @param face     raw tracker output, or null when no face was found
 * @param nanoTime capture time of the frame
 */
public record VisionReading(FaceSignals face, AccessoryScores accessories, long nanoTime) {
}
