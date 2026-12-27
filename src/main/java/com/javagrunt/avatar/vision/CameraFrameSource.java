package com.javagrunt.avatar.vision;

import java.io.IOException;

/**
 * Where frames come from. {@link #open} and {@link #read} run on the capture thread; {@link #close}
 * may be called from any thread, more than once, and must unblock a pending read.
 *
 * <p>TODO: plug in other webcam backends here (for example an OpenCV wrapper) and register them in
 * {@link VisionSource}. {@link FfmpegCameraFrameSource} is the working example.
 */
public interface CameraFrameSource extends AutoCloseable {

    void open() throws IOException;

    /** Blocks until the next frame is ready. This call sets the frame rate. */
    CameraFrame read() throws IOException, InterruptedException;

    @Override
    void close();
}
