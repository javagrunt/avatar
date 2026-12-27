package com.javagrunt.avatar.vision;

import com.javagrunt.avatar.state.BodySignals;
import com.javagrunt.avatar.state.FaceSignals;

/**
 * The result of running inference on one frame.
 *
 * @param face     raw tracker output, or null when no face was found
 * @param body     raw body tracker output, or null when nobody is in view
 * @param nanoTime capture time of the frame
 */
public record VisionReading(FaceSignals face, BodySignals body, AccessoryScores accessories, long nanoTime) {
}
