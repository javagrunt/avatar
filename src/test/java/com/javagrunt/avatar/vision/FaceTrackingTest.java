package com.javagrunt.avatar.vision;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.javagrunt.avatar.state.FaceSignals;
import com.javagrunt.avatar.state.Viseme;
import org.junit.jupiter.api.Test;

class FaceTrackingTest {

    /** A flat face looking straight ahead, turned by the given angles (degrees, FaceSignals signs). */
    private static double[][] face(double yaw, double pitch, double lipGap) {
        double[][] points = new double[478][3];
        points[234] = new double[] {-60, 0, 0};
        points[454] = new double[] {60, 0, 0};
        points[10] = new double[] {0, -80, 0};
        points[152] = new double[] {0, 80, 0};
        points[33] = new double[] {-40, -20, 0};
        points[263] = new double[] {40, -20, 0};
        points[133] = new double[] {-20, -20, 0};
        points[362] = new double[] {20, -20, 0};
        for (int[] lids : new int[][] {{159, 145, -30}, {386, 374, 30}}) {
            points[lids[0]] = new double[] {lids[2], -23.5, 0};
            points[lids[1]] = new double[] {lids[2], -16.5, 0};
        }
        points[468] = new double[] {-30, -20, 0};
        points[473] = new double[] {30, -20, 0};
        points[78] = new double[] {-22, 40, 0};
        points[308] = new double[] {22, 40, 0};
        points[13] = new double[] {0, 40 - lipGap / 2, 0};
        points[14] = new double[] {0, 40 + lipGap / 2, 0};
        double y = Math.toRadians(yaw);
        double p = Math.toRadians(pitch);
        for (double[] v : points) {
            double z = v[0] * Math.sin(y) + v[1] * Math.sin(p);
            v[0] *= Math.cos(y);
            v[1] *= Math.cos(p);
            v[2] = z;
        }
        return points;
    }

    @Test
    void readsHeadAnglesWithTheDocumentedSigns() {
        FaceSignals right = FaceGeometry.signals(face(20, 0, 0), 0, new float[52]);
        assertEquals(20, right.yaw(), 1e-6);
        assertEquals(0, right.pitch(), 1e-6);
        FaceSignals down = FaceGeometry.signals(face(0, 15, 0), Math.toRadians(10), new float[52]);
        assertEquals(15, down.pitch(), 1e-6);
        assertEquals(10, down.roll(), 1e-6);
    }

    @Test
    void thePersonsLeftEyeIsOnScreenRight() {
        double[][] points = face(0, 0, 0);
        points[386] = new double[] {30, -20.5, 0}; // the person's left eye, lids almost touching
        points[374] = new double[] {30, -19.5, 0};
        FaceSignals wink = FaceGeometry.signals(points, 0, new float[52]);
        assertEquals(1, wink.leftEyeOpen());
        assertEquals(0, wink.rightEyeOpen());
    }

    @Test
    void gazeFollowsTheIris() {
        double[][] points = face(0, 0, 0);
        assertEquals(0, FaceGeometry.signals(points, 0, new float[52]).gazeX(), 1e-9);
        points[468][0] += 2;
        points[473][0] += 2;
        points[468][1] += 1;
        points[473][1] += 1;
        FaceSignals looking = FaceGeometry.signals(points, 0, new float[52]);
        assertEquals(0.4, looking.gazeX(), 1e-9);
        assertTrue(looking.gazeY() > 0.3, "down is positive");
    }

    @Test
    void lipsPickTheMouthShape() {
        assertEquals(Viseme.CLOSED, FaceGeometry.signals(face(0, 0, 1), 0, new float[52]).viseme());
        FaceSignals open = FaceGeometry.signals(face(0, 0, 30), 0, new float[52]);
        assertEquals(Viseme.A_O, open.viseme());
        assertTrue(open.mouthOpen() > 0.9);
        assertEquals(Viseme.E_EE, FaceGeometry.viseme(0.2, 0.7));
    }

    @Test
    void puckerFollowsTheLipScoresAndSurvivesMirroringAndCalibration() {
        float[] scores = new float[52];
        scores[38] = 0.02f;
        assertEquals(0, FaceGeometry.signals(face(0, 0, 0), 0, scores).pucker(), "resting lips");
        scores[38] = 0.3f;
        double half = FaceGeometry.signals(face(0, 0, 0), 0, scores).pucker();
        assertTrue(half > 0.3 && half < 0.7);
        scores[38] = 0;
        scores[32] = 0.9f;
        FaceSignals funnel = FaceGeometry.signals(face(0, 0, 20), 0, scores);
        assertEquals(1, funnel.pucker());
        assertEquals(1, funnel.relativeTo(FaceSignals.NEUTRAL).mirrored().pucker());
    }

    @Test
    void cropRoundTripsThroughRotation() {
        FaceCrop crop = new FaceCrop(100, 50, 40, Math.PI / 2);
        assertArrayEquals(new double[] {100, 50}, crop.toFrame(0.5, 0.5), 1e-9);
        assertArrayEquals(new double[] {100, 70}, crop.toFrame(1, 0.5), 1e-9);
        double[][] corners = {crop.toFrame(0, 0), crop.toFrame(1, 1)};
        FaceCrop again = FaceCrop.around(corners, Math.PI / 2, 1);
        assertEquals(40, again.size(), 1e-9);
        assertEquals(100, again.centerX(), 1e-9);
    }

    @Test
    void cropSamplesRgbAndPadsWithBlack() {
        byte[] bgr = new byte[4 * 2 * 3];
        for (int i = 0; i < bgr.length; i += 3) {
            bgr[i + 2] = (byte) 255; // red
        }
        float[] rgb = FaceCrop.wholeFrame(new CameraFrame(4, 2, bgr, 0)).sample(new CameraFrame(4, 2, bgr, 0), 4, 2, -1);
        assertArrayEquals(new float[] {-1, -1, -1}, java.util.Arrays.copyOfRange(rgb, 0, 3), 1e-6f);
        assertArrayEquals(new float[] {1, -1, -1}, java.util.Arrays.copyOfRange(rgb, 15, 18), 1e-6f);
    }

    @Test
    void modelsLoadAndAnEmptyRoomHasNoFace() throws Exception {
        try (MediaPipeFaceTracker tracker = new MediaPipeFaceTracker()) {
            assertTrue(tracker.track(new CameraFrame(640, 360, new byte[640 * 360 * 3], 0)).isEmpty());
        }
    }
}
