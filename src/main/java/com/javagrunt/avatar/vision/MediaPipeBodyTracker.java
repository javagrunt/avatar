package com.javagrunt.avatar.vision;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import ai.onnxruntime.OrtException;

import com.javagrunt.avatar.state.ArmPose;
import com.javagrunt.avatar.state.BodySignals;

/**
 * Recognizes arm gestures with Google's MediaPipe hand models, looking around the face. Hands move slowly
 * compared with the frame rate, so every other frame is enough and saves CPU.
 */
public final class MediaPipeBodyTracker implements BodyTracker {

    private static final int PALM_SIDE = 192;
    private static final int HAND_SIDE = 224;
    private static final int PALM_VALUES = 18;
    private static final double MIN_PALM = 0.5;
    private static final double MIN_HAND = 0.7;
    /** A hand over the face can hide it, so gestures outlive the face for a moment. */
    private static final long FACE_MEMORY_NANOS = 2_000_000_000L;
    /** The neck is this many face heights below the middle of the face. */
    private static final double NECK = 0.8;

    private final float[][] anchors = anchors();
    private OnnxModel palms;
    private OnnxModel hands;
    private FaceBox lastFace;
    private long lastFaceAt;
    private boolean skip;
    private ArmPose left = ArmPose.DOWN;
    private ArmPose right = ArmPose.DOWN;

    @Override
    public BodySignals track(CameraFrame frame, FaceBox seen) throws OrtException, IOException {
        if (hands == null) {
            palms = new OnnxModel("palm_detector.onnx", PALM_SIDE);
            hands = new OnnxModel("hand_landmarks_detector.onnx", HAND_SIDE);
        }
        if (seen != null) {
            lastFace = seen;
            lastFaceAt = frame.nanoTime();
        } else if (lastFace == null || frame.nanoTime() - lastFaceAt > FACE_MEMORY_NANOS) {
            lastFace = null;
            left = right = ArmPose.DOWN;
            return null;
        }
        FaceBox face = lastFace;
        if (!skip) {
            findHands(frame, face);
        }
        skip = !skip;
        return new BodySignals(
                face.centerX() - Math.sin(face.angle()) * NECK * face.height(),
                face.centerY() + Math.cos(face.angle()) * NECK * face.height(), face.height(), left, right);
    }

    private void findHands(CameraFrame frame, FaceBox face) throws OrtException {
        left = right = ArmPose.DOWN;
        double size = Math.min(4.5 * face.height(), Math.max(frame.width(), frame.height()));
        FaceCrop area = new FaceCrop(face.centerX(), face.centerY() + 0.5 * face.height(), size, 0);
        for (FaceCrop crop : detectPalms(frame, area)) {
            float[][] out = hands.run(frame, crop);
            if (out[1][0] < MIN_HAND) {
                continue;
            }
            double[][] points = new double[21][];
            double palmX = 0;
            for (int i = 0; i < points.length; i++) {
                double[] p = crop.toFrame(out[0][i * 3] / HAND_SIDE, out[0][i * 3 + 1] / HAND_SIDE);
                points[i] = face.local(p);
                palmX += points[i][0];
            }
            ArmPose found = ArmGestures.ofHand(points);
            if (found != ArmPose.DOWN) {
                if (palmX < 0) {
                    left = found;
                } else {
                    right = found;
                }
            }
        }
    }

    /** Finds up to two palms and returns upright crops around the whole hands. */
    private List<FaceCrop> detectPalms(CameraFrame frame, FaceCrop area) throws OrtException {
        float[][] out = palms.run(frame, area);
        float[] boxes = out[0];
        float[] scores = out[1];
        List<double[]> found = new ArrayList<>();
        List<FaceCrop> crops = new ArrayList<>();
        while (crops.size() < 2) {
            int best = -1;
            for (int i = 0; i < anchors.length; i++) {
                if (1 / (1 + Math.exp(-scores[i])) >= MIN_PALM && (best < 0 || scores[i] > scores[best])
                        && !overlaps(found, palm(boxes, area, i))) {
                    best = i;
                }
            }
            if (best < 0) {
                break;
            }
            double[] palm = palm(boxes, area, best);
            found.add(palm);
            double[] wrist = decode(boxes, area, best, 4);
            double[] middleFinger = decode(boxes, area, best, 8);
            double angle = Math.atan2(middleFinger[1] - wrist[1], middleFinger[0] - wrist[0]) + Math.PI / 2;
            // Shift from the palm toward the fingers, as MediaPipe does.
            crops.add(new FaceCrop(palm[0] + Math.sin(angle) * palm[2] * 0.5, palm[1] - Math.cos(angle) * palm[2] * 0.5,
                    palm[2] * 2.6, angle));
        }
        return crops;
    }

    private double[] palm(float[] boxes, FaceCrop area, int anchor) {
        double[] center = decode(boxes, area, anchor, 0);
        return new double[] {center[0], center[1], boxes[anchor * PALM_VALUES + 2] / PALM_SIDE * area.size()};
    }

    private static boolean overlaps(List<double[]> found, double[] palm) {
        return found.stream().anyMatch(
                other -> Math.hypot(other[0] - palm[0], other[1] - palm[1]) < 0.6 * Math.max(other[2], palm[2]));
    }

    private double[] decode(float[] boxes, FaceCrop area, int anchor, int offset) {
        return area.toFrame(boxes[anchor * PALM_VALUES + offset] / PALM_SIDE + anchors[anchor][0],
                boxes[anchor * PALM_VALUES + offset + 1] / PALM_SIDE + anchors[anchor][1]);
    }

    /** Box centers of the palm detector grid: 2 per cell on 24x24, then 6 per cell on 12x12. */
    private static float[][] anchors() {
        float[][] anchors = new float[2016][];
        int next = 0;
        for (int[] layer : new int[][] {{24, 2}, {12, 6}}) {
            for (int cell = 0; cell < layer[0] * layer[0]; cell++) {
                for (int i = 0; i < layer[1]; i++) {
                    anchors[next++] = new float[] {
                            (cell % layer[0] + 0.5f) / layer[0], (cell / layer[0] + 0.5f) / layer[0]};
                }
            }
        }
        return anchors;
    }

    @Override
    public void close() {
        for (OnnxModel model : new OnnxModel[] {palms, hands}) {
            if (model != null) {
                model.close();
            }
        }
    }
}
