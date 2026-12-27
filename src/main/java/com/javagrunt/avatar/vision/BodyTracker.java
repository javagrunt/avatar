package com.javagrunt.avatar.vision;

import com.javagrunt.avatar.state.BodySignals;

/**
 * Finds the user's place in the frame and what their arms are doing. Runs on the inference thread only.
 * Return raw poses: mirroring and hold times happen in {@link com.javagrunt.avatar.AvatarEngine}.
 */
public interface BodyTracker extends AutoCloseable {

    BodyTracker NONE = (_, _) -> null;

    /**
     * @param face where the face tracker found the face, or null
     * @return null when nobody is in view
     */
    BodySignals track(CameraFrame frame, FaceBox face) throws Exception;

    @Override
    default void close() {
    }
}
