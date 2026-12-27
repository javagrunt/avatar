package com.javagrunt.avatar.vision;

import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.Map;
import java.util.Optional;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;

import com.javagrunt.avatar.state.FaceSignals;

/**
 * Tracks one face with Google's MediaPipe Face Landmarker models on ONNX Runtime, entirely on this
 * machine. The detector only runs to find a face; after that each frame's crop comes from the
 * previous frame's landmarks, which is faster and steadier.
 */
public final class MediaPipeFaceTracker implements FaceTracker {

    private static final int DETECTOR_SIDE = 128;
    private static final int MESH_SIDE = 256;
    private static final int MESH_POINTS = 478;
    private static final double MIN_DETECTION = 0.5;
    private static final double MIN_PRESENCE = 0.5;
    private static final double CROP_MARGIN = 1.5;

    /** The mesh points the expression model reads, from MediaPipe's face_blendshapes_graph.cc. */
    private static final int[] EXPRESSION_POINTS = {
            0, 1, 4, 5, 6, 7, 8, 10, 13, 14, 17, 21, 33, 37, 39, 40, 46, 52, 53, 54, 55, 58, 61, 63, 65, 66, 67, 70,
            78, 80, 81, 82, 84, 87, 88, 91, 93, 95, 103, 105, 107, 109, 127, 132, 133, 136, 144, 145, 146, 148, 149,
            150, 152, 153, 154, 155, 157, 158, 159, 160, 161, 162, 163, 168, 172, 173, 176, 178, 181, 185, 191, 195,
            197, 234, 246, 249, 251, 263, 267, 269, 270, 276, 282, 283, 284, 285, 288, 291, 293, 295, 296, 297, 300,
            308, 310, 311, 312, 314, 317, 318, 321, 323, 324, 332, 334, 336, 338, 356, 361, 362, 365, 373, 374, 375,
            377, 378, 379, 380, 381, 382, 384, 385, 386, 387, 388, 389, 390, 397, 398, 400, 402, 405, 409, 415, 454,
            466, 468, 469, 470, 471, 472, 473, 474, 475, 476, 477};

    private final float[][] anchors = anchors();
    private OrtEnvironment environment;
    private OrtSession detector;
    private OrtSession mesh;
    private OrtSession expressions;
    private FaceCrop crop;

    /** Loading takes a moment, so it happens on the inference thread with the first frame. */
    private void load() throws OrtException, IOException {
        environment = OrtEnvironment.getEnvironment();
        try (OrtSession.SessionOptions options = new OrtSession.SessionOptions()) {
            // Small models: two threads are plenty, and idle spinning would steal CPU from OBS.
            options.setIntraOpNumThreads(2);
            options.addConfigEntry("session.intra_op.allow_spinning", "0");
            detector = session("face_detector.onnx", options);
            mesh = session("face_landmarks_detector.onnx", options);
            expressions = session("face_blendshapes.onnx", options);
        }
    }

    private OrtSession session(String name, OrtSession.SessionOptions options) throws OrtException, IOException {
        try (InputStream in = MediaPipeFaceTracker.class.getResourceAsStream("models/" + name)) {
            if (in == null) {
                throw new IOException("missing model " + name);
            }
            return environment.createSession(in.readAllBytes(), options);
        }
    }

    @Override
    public Optional<FaceSignals> track(CameraFrame frame) throws OrtException, IOException {
        if (expressions == null) {
            load();
        }
        FaceCrop current = crop != null ? crop : detect(frame);
        crop = null;
        if (current == null) {
            return Optional.empty();
        }

        double[][] points = new double[MESH_POINTS][];
        try (OnnxTensor image = tensor(current.sample(frame, MESH_SIDE, 1, 0), 1, MESH_SIDE, MESH_SIDE, 3);
                OrtSession.Result result = run(mesh, image)) {
            if (floats(result, 1).get(0) < MIN_PRESENCE) {
                return Optional.empty(); // face lost: the next frame starts with the detector again
            }
            FloatBuffer raw = floats(result, 0);
            for (int i = 0; i < MESH_POINTS; i++) {
                points[i] = new double[] {raw.get(i * 3), raw.get(i * 3 + 1), raw.get(i * 3 + 2)};
            }
        }

        double[][] inFrame = new double[MESH_POINTS][];
        for (int i = 0; i < MESH_POINTS; i++) {
            inFrame[i] = current.toFrame(points[i][0] / MESH_SIDE, points[i][1] / MESH_SIDE);
        }
        crop = FaceCrop.around(inFrame, angle(inFrame[FaceGeometry.EYE_CORNER_SCREEN_LEFT],
                inFrame[FaceGeometry.EYE_CORNER_SCREEN_RIGHT]), CROP_MARGIN);
        return Optional.of(FaceGeometry.signals(points, current.angle(), scoreExpressions(inFrame)));
    }

    @Override
    public FaceBox faceBox() {
        return crop == null ? null
                : new FaceBox(crop.centerX(), crop.centerY(), crop.size() / CROP_MARGIN, crop.angle());
    }

    /** Finds the most confident face in the whole frame, or returns null. */
    private FaceCrop detect(CameraFrame frame) throws OrtException {
        FaceCrop whole = FaceCrop.wholeFrame(frame);
        try (OnnxTensor image = tensor(whole.sample(frame, DETECTOR_SIDE, 2, -1), 1, DETECTOR_SIDE, DETECTOR_SIDE, 3);
                OrtSession.Result result = run(detector, image)) {
            FloatBuffer boxes = floats(result, 0);
            FloatBuffer scores = floats(result, 1);
            int best = 0;
            for (int i = 1; i < anchors.length; i++) {
                if (scores.get(i) > scores.get(best)) {
                    best = i;
                }
            }
            if (1 / (1 + Math.exp(-scores.get(best))) < MIN_DETECTION) {
                return null;
            }
            double[] center = decode(whole, boxes, best, 0);
            double size = Math.max(boxes.get(best * 16 + 2), boxes.get(best * 16 + 3)) / DETECTOR_SIDE * whole.size();
            double angle = angle(decode(whole, boxes, best, 4), decode(whole, boxes, best, 6)); // the two eyes
            return new FaceCrop(center[0], center[1], size * CROP_MARGIN, angle);
        }
    }

    private double[] decode(FaceCrop whole, FloatBuffer boxes, int anchor, int offset) {
        return whole.toFrame(boxes.get(anchor * 16 + offset) / DETECTOR_SIDE + anchors[anchor][0],
                boxes.get(anchor * 16 + offset + 1) / DETECTOR_SIDE + anchors[anchor][1]);
    }

    private float[] scoreExpressions(double[][] inFrame) throws OrtException {
        float[] input = new float[EXPRESSION_POINTS.length * 2];
        for (int i = 0; i < EXPRESSION_POINTS.length; i++) {
            input[i * 2] = (float) inFrame[EXPRESSION_POINTS[i]][0];
            input[i * 2 + 1] = (float) inFrame[EXPRESSION_POINTS[i]][1];
        }
        try (OnnxTensor tensor = tensor(input, 1, EXPRESSION_POINTS.length, 2);
                OrtSession.Result result = run(expressions, tensor)) {
            float[] scores = new float[52];
            floats(result, 0).get(scores);
            return scores;
        }
    }

    /** Box centers of the detector grid: 2 per cell on 16x16, then 6 per cell on 8x8. */
    private static float[][] anchors() {
        float[][] anchors = new float[896][];
        int next = 0;
        for (int[] layer : new int[][] {{16, 2}, {8, 6}}) {
            for (int cell = 0; cell < layer[0] * layer[0]; cell++) {
                for (int i = 0; i < layer[1]; i++) {
                    anchors[next++] = new float[] {
                            (cell % layer[0] + 0.5f) / layer[0], (cell / layer[0] + 0.5f) / layer[0]};
                }
            }
        }
        return anchors;
    }

    private static double angle(double[] from, double[] to) {
        return Math.atan2(to[1] - from[1], to[0] - from[0]);
    }

    private OnnxTensor tensor(float[] values, long... shape) throws OrtException {
        return OnnxTensor.createTensor(environment, FloatBuffer.wrap(values), shape);
    }

    private static OrtSession.Result run(OrtSession session, OnnxTensor input) throws OrtException {
        return session.run(Map.of(session.getInputNames().iterator().next(), input));
    }

    private static FloatBuffer floats(OrtSession.Result result, int index) {
        return ((OnnxTensor) result.get(index)).getFloatBuffer();
    }

    @Override
    public void close() {
        for (OrtSession session : new OrtSession[] {detector, mesh, expressions}) {
            if (session != null) {
                try {
                    session.close();
                } catch (OrtException _) {
                    // Nothing useful can be done while shutting down.
                }
            }
        }
    }
}
