package com.javagrunt.avatar.vision;

import com.javagrunt.avatar.state.FaceSignals;
import com.javagrunt.avatar.state.Viseme;

/**
 * Turns MediaPipe face mesh points and expression scores into {@link FaceSignals}. Mesh indices and
 * score order are fixed by the MediaPipe models. "Left" in a MediaPipe name is the person's own left,
 * which is on the right side of an unmirrored picture.
 */
final class FaceGeometry {

    static final int EYE_CORNER_SCREEN_LEFT = 33;
    static final int EYE_CORNER_SCREEN_RIGHT = 263;
    private static final int EDGE_SCREEN_LEFT = 234;
    private static final int EDGE_SCREEN_RIGHT = 454;
    private static final int FOREHEAD = 10;
    private static final int CHIN = 152;
    private static final int UPPER_LIP = 13;
    private static final int LOWER_LIP = 14;
    private static final int MOUTH_SCREEN_LEFT = 78;
    private static final int MOUTH_SCREEN_RIGHT = 308;
    /** Outer corner, inner corner, upper lid, lower lid. */
    private static final int[] LIDS_SCREEN_LEFT = {33, 133, 159, 145};
    private static final int[] LIDS_SCREEN_RIGHT = {263, 362, 386, 374};

    private static final int IRIS_SCREEN_LEFT = 468;
    private static final int IRIS_SCREEN_RIGHT = 473;

    private static final int MOUTH_FUNNEL = 32;
    private static final int MOUTH_PUCKER = 38;
    private static final int MOUTH_SMILE_LEFT = 44;
    private static final int MOUTH_SMILE_RIGHT = 45;
    private static final int BROW_DOWN_LEFT = 1;
    private static final int BROW_DOWN_RIGHT = 2;
    private static final int BROW_INNER_UP = 3;
    private static final int BROW_OUTER_UP_LEFT = 4;
    private static final int BROW_OUTER_UP_RIGHT = 5;

    private static final double LIPS_CLOSED_RATIO = 0.08;
    private static final double LIPS_FULLY_OPEN_RATIO = 0.7;
    private static final double WIDE_MOUTH_RATIO = 0.62;
    /** Iris travel, as a share of eye width, that counts as looking all the way over. */
    private static final double GAZE_FULL_X = 0.25;
    private static final double GAZE_FULL_Y = 0.12;
    /** On the user's camera the score rests below 0.02 and passes 0.2 when the lips narrow by a fifth. */
    private static final double PUCKER_STARTS = 0.08;
    private static final double PUCKER_FULL = 0.55;
    private static final double LIDS_SHUT_RATIO = 0.12;
    private static final double LIDS_OPEN_RATIO = 0.28;

    private FaceGeometry() {
    }

    /**
     * @param points mesh points in the upright crop, x right, y down, z away from the camera, one scale
     * @param crop   rotation of that crop inside the frame, in radians
     * @param scores the 52 MediaPipe expression scores
     */
    static FaceSignals signals(double[][] points, double crop, float[] scores) {
        double[] across = minus(points[EDGE_SCREEN_RIGHT], points[EDGE_SCREEN_LEFT]);
        double[] down = minus(points[CHIN], points[FOREHEAD]);
        double[] eyes = minus(points[EYE_CORNER_SCREEN_RIGHT], points[EYE_CORNER_SCREEN_LEFT]);

        double lipGap = length(minus(points[LOWER_LIP], points[UPPER_LIP]));
        double mouthWidth = Math.max(1e-6, length(minus(points[MOUTH_SCREEN_RIGHT], points[MOUTH_SCREEN_LEFT])));
        double openRatio = lipGap / mouthWidth;
        double open = Math.clamp((openRatio - LIPS_CLOSED_RATIO) / (LIPS_FULLY_OPEN_RATIO - LIPS_CLOSED_RATIO), 0.0, 1.0);

        double[] gaze = gaze(points);

        return new FaceSignals(
                Math.toDegrees(Math.atan2(across[2], Math.hypot(across[0], across[1]))),
                Math.toDegrees(Math.atan2(down[2], Math.hypot(down[0], down[1]))),
                Math.toDegrees(crop + Math.atan2(eyes[1], eyes[0])),
                eyeOpen(points, LIDS_SCREEN_LEFT), eyeOpen(points, LIDS_SCREEN_RIGHT),
                brow(scores[BROW_INNER_UP], scores[BROW_OUTER_UP_RIGHT], scores[BROW_DOWN_RIGHT]),
                brow(scores[BROW_INNER_UP], scores[BROW_OUTER_UP_LEFT], scores[BROW_DOWN_LEFT]),
                viseme(openRatio, mouthWidth / Math.max(1e-6, length(eyes))), open,
                gaze[0], gaze[1], (scores[MOUTH_SMILE_LEFT] + scores[MOUTH_SMILE_RIGHT]) / 2,
                pucker(Math.max(scores[MOUTH_PUCKER], scores[MOUTH_FUNNEL])));
    }

    static double pucker(double score) {
        return Math.clamp((score - PUCKER_STARTS) / (PUCKER_FULL - PUCKER_STARTS), 0.0, 1.0);
    }

    /** Average iris offset from the middle of each eye, along and across the line between its corners. */
    private static double[] gaze(double[][] points) {
        double along = 0;
        double across = 0;
        // Corners in screen order, left to right.
        for (int[] eye : new int[][] {{33, 133, IRIS_SCREEN_LEFT}, {362, 263, IRIS_SCREEN_RIGHT}}) {
            double[] line = minus(points[eye[1]], points[eye[0]]);
            double width = Math.max(1e-6, Math.hypot(line[0], line[1]));
            double x = points[eye[2]][0] - (points[eye[0]][0] + points[eye[1]][0]) / 2;
            double y = points[eye[2]][1] - (points[eye[0]][1] + points[eye[1]][1]) / 2;
            along += (x * line[0] + y * line[1]) / (width * width) / 2;
            across += (y * line[0] - x * line[1]) / (width * width) / 2;
        }
        return new double[] {Math.clamp(along / GAZE_FULL_X, -1.0, 1.0), Math.clamp(across / GAZE_FULL_Y, -1.0, 1.0)};
    }

    static Viseme viseme(double openRatio, double widthRatio) {
        if (openRatio < LIPS_CLOSED_RATIO) {
            return Viseme.CLOSED;
        }
        return widthRatio > WIDE_MOUTH_RATIO && openRatio < 0.35 ? Viseme.E_EE : Viseme.A_O;
    }

    /**
     * Lid distance over eye width. On real camera footage this told blinks (about 0.1) from squints
     * (about 0.17) and open eyes (about 0.35) far better than the model's own blink scores.
     */
    private static double eyeOpen(double[][] points, int[] lids) {
        double width = distance(points[lids[0]], points[lids[1]]);
        double ratio = distance(points[lids[2]], points[lids[3]]) / Math.max(1e-6, width);
        return Math.clamp((ratio - LIDS_SHUT_RATIO) / (LIDS_OPEN_RATIO - LIDS_SHUT_RATIO), 0.0, 1.0);
    }

    private static double distance(double[] a, double[] b) {
        return Math.hypot(a[0] - b[0], a[1] - b[1]);
    }

    private static double brow(double innerUp, double outerUp, double lowered) {
        return Math.clamp(1.4 * Math.max(innerUp, outerUp) - 1.4 * lowered, -1.0, 1.0);
    }

    private static double[] minus(double[] a, double[] b) {
        return new double[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double length(double[] v) {
        return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
    }
}
