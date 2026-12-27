package com.javagrunt.avatar.vision;

import java.io.IOException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Runs camera capture and inference on two separate threads. A slow model only ever sees the newest
 * frame, so latency does not build up. The UI polls {@link #latest()}.
 */
public final class VisionPipeline implements AutoCloseable {

    // Single threads serialize sessions: the old camera is released before the new one opens.
    private final ExecutorService captureExecutor = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().name("avatar-camera").daemon().factory());
    private final ExecutorService inferenceExecutor = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().name("avatar-inference").daemon().factory());

    private volatile VisionReading latest;
    private volatile String status = "Camera off";
    private Session session;

    /** The newest reading, or null before the first one. */
    public VisionReading latest() {
        return latest;
    }

    public String status() {
        return status;
    }

    /** Switches source. Returns immediately; the camera opens on the capture thread. */
    public synchronized void select(VisionSource source, String device) {
        select(source.createCamera(device), source.createFaceTracker(), source.createAccessoryDetector(),
                source.note());
    }

    synchronized void select(CameraFrameSource camera, FaceTracker tracker, AccessoryDetector detector, String note) {
        if (session != null) {
            session.cancel();
        }
        session = new Session(camera, tracker, detector, note);
        captureExecutor.execute(session::capture);
        inferenceExecutor.execute(session::infer);
    }

    @Override
    public synchronized void close() {
        if (session != null) {
            session.cancel();
        }
        captureExecutor.shutdownNow();
        inferenceExecutor.shutdownNow();
    }

    private final class Session {

        private final CameraFrameSource camera;
        private final FaceTracker tracker;
        private final AccessoryDetector detector;
        private final String note;
        private final BlockingQueue<CameraFrame> newest = new ArrayBlockingQueue<>(1);
        private volatile boolean running = true;

        Session(CameraFrameSource camera, FaceTracker tracker, AccessoryDetector detector, String note) {
            this.camera = camera;
            this.tracker = tracker;
            this.detector = detector;
            this.note = note;
        }

        void cancel() {
            running = false;
            camera.close();
        }

        private void fail(String message) {
            if (running) {
                status = message;
                cancel();
            }
        }

        void capture() {
            if (!running) {
                return;
            }
            status = "Opening camera";
            try (camera) {
                camera.open();
                while (running) {
                    CameraFrame frame = camera.read();
                    while (!newest.offer(frame)) {
                        newest.poll();
                    }
                }
            } catch (InterruptedException _) {
                Thread.currentThread().interrupt();
            } catch (IOException | RuntimeException e) {
                fail("Camera error: " + e.getMessage());
            }
        }

        void infer() {
            int frames = 0;
            long windowStart = System.nanoTime();
            try (tracker; detector) {
                while (running) {
                    CameraFrame frame = newest.poll(100, TimeUnit.MILLISECONDS);
                    if (frame == null) {
                        continue;
                    }
                    VisionReading reading = new VisionReading(
                            tracker.track(frame).orElse(null), detector.detect(frame), frame.nanoTime());
                    if (!running) {
                        return;
                    }
                    latest = reading;
                    frames++;
                    long elapsed = System.nanoTime() - windowStart;
                    if (elapsed >= 1_000_000_000L) {
                        status = "%dx%d at %.0f fps, %s".formatted(
                                frame.width(), frame.height(), frames * 1e9 / elapsed,
                                reading.face() == null ? "no face in view" : note);
                        frames = 0;
                        windowStart = System.nanoTime();
                    }
                }
            } catch (InterruptedException _) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                fail("Tracking error: " + e.getMessage());
            }
        }
    }
}
