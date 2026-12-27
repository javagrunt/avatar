package com.javagrunt.avatar.vision;

/**
 * The registry of camera, tracker and detector combinations offered in the settings window.
 *
 * <p>To add another tracker or detector, return it from the matching constant or add a constant.
 */
public enum VisionSource {

    SYNTHETIC("Synthetic (no camera)", "synthetic tracking") {
        @Override
        CameraFrameSource createCamera(String device) {
            return new SyntheticCameraFrameSource();
        }
    },

    /** A real camera read through ffmpeg, tracked with the MediaPipe models. */
    FFMPEG("Webcam face tracking", "tracking your face") {
        @Override
        CameraFrameSource createCamera(String device) {
            return FfmpegCameraFrameSource.webcam(device);
        }

        @Override
        FaceTracker createFaceTracker() {
            return new MediaPipeFaceTracker();
        }

        @Override
        BodyTracker createBodyTracker() {
            return new MediaPipeBodyTracker();
        }

        @Override
        AccessoryDetector createAccessoryDetector() {
            return _ -> AccessoryScores.NONE; // TODO: glasses classifier. Until then AUTO hides them.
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
        return new SyntheticFaceTracker();
    }

    BodyTracker createBodyTracker() {
        return BodyTracker.NONE;
    }

    AccessoryDetector createAccessoryDetector() {
        return new SyntheticAccessoryDetector();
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
