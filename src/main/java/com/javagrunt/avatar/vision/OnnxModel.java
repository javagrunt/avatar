package com.javagrunt.avatar.vision;

import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.Map;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;

/** A bundled model with one image input. */
final class OnnxModel implements AutoCloseable {

    private final OrtEnvironment environment = OrtEnvironment.getEnvironment();
    private final OrtSession session;
    private final String input;
    private final int side;

    /** @param side width and height of the input image */
    OnnxModel(String name, int side) throws OrtException, IOException {
        this.side = side;
        try (InputStream in = OnnxModel.class.getResourceAsStream("models/" + name);
                OrtSession.SessionOptions options = new OrtSession.SessionOptions()) {
            if (in == null) {
                throw new IOException("missing model " + name);
            }
            // Idle spinning would steal CPU from OBS.
            options.setIntraOpNumThreads(2);
            options.addConfigEntry("session.intra_op.allow_spinning", "0");
            session = environment.createSession(in.readAllBytes(), options);
        }
        input = session.getInputNames().iterator().next();
    }

    /** Runs the model on a crop with pixel values from 0 to 1 and copies the first two outputs. */
    float[][] run(CameraFrame frame, FaceCrop crop) throws OrtException {
        try (OnnxTensor image = OnnxTensor.createTensor(environment, FloatBuffer.wrap(crop.sample(frame, side, 1, 0)),
                new long[] {1, side, side, 3});
                OrtSession.Result result = session.run(Map.of(input, image))) {
            return new float[][] {values(result, 0), values(result, 1)};
        }
    }

    private static float[] values(OrtSession.Result result, int index) {
        FloatBuffer buffer = ((OnnxTensor) result.get(index)).getFloatBuffer();
        float[] values = new float[buffer.remaining()];
        buffer.get(values);
        return values;
    }

    @Override
    public void close() {
        try {
            session.close();
        } catch (OrtException _) {
            // Nothing useful can be done while shutting down.
        }
    }
}
