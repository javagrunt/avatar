package com.javagrunt.avatar.vision;

import java.util.Optional;

import com.javagrunt.avatar.state.FaceSignals;

/**
 * Turns a frame into face signals. Runs on the inference thread only.
 *
 * <p>{@link MediaPipeFaceTracker} is the real one. Another implementation can use any landmark model
 * (OpenCV, ONNX Runtime, or a CLI process). Return raw values: smoothing and neutral-face calibration happen
 * in {@link com.javagrunt.avatar.AvatarEngine}. Set {@link FaceSignals#viseme()} to drive the mouth
 * from the camera, or leave it null to keep the audio fallback.
 */
public interface FaceTracker extends AutoCloseable {

    /** Returns empty when no face is found; the avatar then eases back to neutral. */
    Optional<FaceSignals> track(CameraFrame frame) throws Exception;

    /** Where the last tracked face is, or null. The body tracker looks for hands around it. */
    default FaceBox faceBox() {
        return null;
    }

    @Override
    default void close() {
    }
}
