package com.javagrunt.avatar.vision;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.javagrunt.avatar.state.ArmPose;
import org.junit.jupiter.api.Test;

class ArmGesturesTest {

    /** An upright hand with its wrist at the given place. Fingers are straight up or curled in. */
    private static double[][] hand(double x, double y, boolean curled, double thumbRise) {
        double[][] p = new double[21][];
        p[0] = new double[] {x, y};
        for (int i = 1; i <= 4; i++) {
            p[i] = new double[] {x - 0.12, y - 0.1 - thumbRise * (i - 1) / 3};
        }
        for (int finger = 0; finger < 4; finger++) {
            double fx = x - 0.09 + finger * 0.06;
            double[] reach = curled ? new double[] {0.3, 0.36, 0.28, 0.2} : new double[] {0.3, 0.42, 0.5, 0.56};
            for (int joint = 0; joint < 4; joint++) {
                p[5 + finger * 4 + joint] = new double[] {fx, y - reach[joint]};
            }
        }
        return p;
    }

    @Test
    void placeOnTheHeadDecidesWhatATouchMeans() {
        assertEquals(ArmPose.HEAD_SCRATCH, ArmGestures.ofHand(hand(-0.4, -0.1, false, 0.1)));
        assertEquals(ArmPose.ADJUST_GLASSES, ArmGestures.ofHand(hand(0.5, 0.45, false, 0.1)));
        assertEquals(ArmPose.HEAD_REST, ArmGestures.ofHand(hand(-0.3, 0.75, true, 0.05)));
    }

    @Test
    void thumbsUpNeedsCurledFingersAndARaisedThumb() {
        assertEquals(ArmPose.THUMBS_UP, ArmGestures.ofHand(hand(0.9, 1.5, true, 0.4)));
        assertEquals(ArmPose.DOWN, ArmGestures.ofHand(hand(0.9, 1.5, true, 0.05)), "a fist");
        assertEquals(ArmPose.DOWN, ArmGestures.ofHand(hand(0.9, 1.5, false, 0.4)), "an open hand");
    }

    @Test
    void bothUpperArmsMustReachOut() {
        double[][] shoulders = {{-0.8, 1}, {0.8, 1}};
        assertTrue(ArmGestures.armsWide(shoulders, new double[][] {{-1.9, 1.1}, {1.9, 0.8}}));
        assertFalse(ArmGestures.armsWide(shoulders, new double[][] {{-1.9, 1.1}, {1, 2}}), "one arm");
        assertFalse(ArmGestures.armsWide(shoulders, new double[][] {{-1.4, 2}, {1.4, 2}}), "elbows on a desk");
    }

    @Test
    void faceBoxUndoesPositionSizeAndLean() {
        FaceBox face = new FaceBox(100, 50, 40, Math.PI / 2);
        assertArrayEquals(new double[] {0, -1}, face.local(new double[] {140, 50}), 1e-9);
    }

    @Test
    void modelsLoadAndAnEmptyRoomHasNoBody() throws Exception {
        CameraFrame dark = new CameraFrame(640, 360, new byte[640 * 360 * 3], 0);
        try (MediaPipeBodyTracker tracker = new MediaPipeBodyTracker()) {
            assertNull(tracker.track(dark, null));
            for (int i = 0; i < 2; i++) { // one turn for hands, one for pose
                assertEquals(ArmPose.DOWN, tracker.track(dark, new FaceBox(320, 150, 120, 0)).left());
            }
        }
    }
}
