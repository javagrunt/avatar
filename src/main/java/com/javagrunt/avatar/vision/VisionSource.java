package com.javagrunt.avatar.vision;

/**
 * The registry of camera, tracker and detector combinations offered in the settings window.
 *
 * <p>TODO: when a real {@link FaceTracker} or {@link AccessoryDetector} exists, return it from the
 * matching constant, or add a new constant for it.
 */
public enum VisionSource {

    SYNTHETIC("Synthetic (no camera)", "synthetic tracking") {
        @Override
        CameraFrameSource createCamera(String device) {
            return new SyntheticCameraFrameSource();
        }
    },

    /** Real frames, still with synthetic tracking until a landmark model is plugged in. */
    FFMPEG("Webcam via ffmpeg", "tracking is still synthetic") {
        @Override
        CameraFrameSource createCamera(String device) {
            return FfmpegCameraFrameSource.webcam(device);
        }
    };

    private final String label;
    private final String note;

    VisionSource(String label, String note) {
        this.label = label;
        this.note = note;
    }

    abstract CameraFrameSource createCamera(String device);

    FaceTracker createFaceTracker() {
        return new SyntheticFaceTracker(); // TODO: landmark model
    }

    AccessoryDetector createAccessoryDetector() {
        return new SyntheticAccessoryDetector(); // TODO: accessory classifier
    }

    String note() {
        return note;
    }

    public static VisionSource fromId(String id) {
        for (VisionSource source : values()) {
            if (source.name().equals(id)) {
                return source;
            }
        }
        return SYNTHETIC;
    }

    @Override
    public String toString() {
        return label;
    }
}
