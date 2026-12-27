package com.javagrunt.avatar.vision;

/** Produces a moving gradient at 30 fps so the pipeline can run without a webcam. */
public final class SyntheticCameraFrameSource implements CameraFrameSource {

    private static final int WIDTH = 160;
    private static final int HEIGHT = 120;
    private static final long FRAME_NANOS = 1_000_000_000L / 30;

    private int index;
    private long nextFrameAt;

    @Override
    public void open() {
        nextFrameAt = System.nanoTime();
    }

    @Override
    public CameraFrame read() throws InterruptedException {
        long wait = nextFrameAt - System.nanoTime();
        if (wait > 0) {
            Thread.sleep(wait / 1_000_000, (int) (wait % 1_000_000));
        }
        nextFrameAt = Math.max(nextFrameAt + FRAME_NANOS, System.nanoTime());
        byte[] bgr = new byte[WIDTH * HEIGHT * 3];
        for (int y = 0, i = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                bgr[i++] = (byte) (x + index);
                bgr[i++] = (byte) (y + index);
                bgr[i++] = (byte) (x + y);
            }
        }
        index++;
        return new CameraFrame(WIDTH, HEIGHT, bgr, System.nanoTime());
    }

    @Override
    public void close() {
    }
}
