package com.javagrunt.avatar.vision;

import com.javagrunt.avatar.state.ArmPose;

/**
 * The rules that turn hand and body points into arm poses. Points are relative to the face, in face
 * heights: the origin is the middle of the face, x points right and y down. The eyes are near y = -0.15
 * and the chin near y = 0.5.
 */
final class ArmGestures {

    /** MediaPipe hand points: tip and middle joint of each finger, index to little. */
    private static final int[][] FINGERS = {{8, 6}, {12, 10}, {16, 14}, {20, 18}};
    private static final int THUMB_TIP = 4;
    private static final int THUMB_BASE = 2;
    private static final int INDEX_TIP = 8;
    /** In hand lengths. On test photos raised thumbs measured 0.58 or more, and a plain fist 0.43. */
    private static final double MIN_THUMB_RISE = 0.5;

    private ArmGestures() {
    }

    static ArmPose ofHand(double[][] p) {
        double[] tips = average(p, 8, 12, 16, 20);
        double[] palm = average(p, 0, 5, 17);
        // Touching the head is judged by place alone: fingers there are bent, hidden or blurred.
        if (tips[1] < -0.45 && tips[1] > -1.15 && Math.abs(tips[0]) < 0.6) {
            return ArmPose.HEAD_SCRATCH;
        }
        if (nearGlasses(p[INDEX_TIP]) || nearGlasses(p[THUMB_TIP])) {
            return ArmPose.ADJUST_GLASSES;
        }
        if (thumbUp(p)) {
            return ArmPose.THUMBS_UP;
        }
        if (Math.abs(palm[0]) < 0.6 && palm[1] > 0.12 && palm[1] < 0.8 && tips[1] < 0.7) {
            return ArmPose.HEAD_REST;
        }
        return ArmPose.DOWN;
    }

    private static boolean nearGlasses(double[] tip) {
        return tip[1] > -0.36 && tip[1] < 0.06 && Math.abs(tip[0]) < 0.56;
    }

    /** The thumb points up, well above a hand whose other fingers are curled in. */
    static boolean thumbUp(double[][] p) {
        double[] wrist = p[0];
        double hand = distance(wrist, p[9]);
        double rise = p[THUMB_BASE][1] - p[THUMB_TIP][1];
        double drift = Math.abs(p[THUMB_TIP][0] - p[THUMB_BASE][0]);
        if (rise < MIN_THUMB_RISE * hand || drift > rise) {
            return false;
        }
        int curled = 0;
        for (int[] finger : FINGERS) {
            if (distance(p[finger[0]], wrist) < distance(p[finger[1]], wrist) * 1.1) {
                curled++;
            }
            if (p[finger[0]][1] < p[THUMB_TIP][1] + 0.2 * hand) {
                return false;
            }
        }
        return curled >= 3;
    }

    /**
     * Both upper arms reach out sideways. Hands are ignored because they usually leave the picture.
     *
     * @param shoulders shoulder points, screen left then right
     * @param elbows    elbow points, screen left then right
     */
    static boolean armsWide(double[][] shoulders, double[][] elbows) {
        for (int i = 0; i < 2; i++) {
            double out = (elbows[i][0] - shoulders[i][0]) * (i == 0 ? -1 : 1);
            double down = elbows[i][1] - shoulders[i][1];
            if (out < 0.55 || down > out * 0.7) {
                return false;
            }
        }
        return true;
    }

    private static double[] average(double[][] p, int... which) {
        double x = 0;
        double y = 0;
        for (int i : which) {
            x += p[i][0] / which.length;
            y += p[i][1] / which.length;
        }
        return new double[] {x, y};
    }

    private static double distance(double[] a, double[] b) {
        return Math.hypot(a[0] - b[0], a[1] - b[1]);
    }
}
