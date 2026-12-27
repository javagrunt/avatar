package com.javagrunt.avatar.vision;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Optional webcam adapter that runs the {@code ffmpeg} command and reads raw frames from its output.
 * ffmpeg must be on the PATH, or set {@code -Davatar.ffmpeg=/path/to/ffmpeg}.
 */
public final class FfmpegCameraFrameSource implements CameraFrameSource {

    private final List<String> inputArguments;
    private final int width;
    private final int height;

    private volatile boolean closed;
    private volatile Process process;
    private volatile String lastError = "";

    /** @param inputArguments ffmpeg options up to and including {@code -i <input>} */
    public FfmpegCameraFrameSource(List<String> inputArguments, int width, int height) {
        this.inputArguments = List.copyOf(inputArguments);
        this.width = width;
        this.height = height;
    }

    /**
     * Webcam input for this operating system.
     *
     * @param device macOS: avfoundation index or name (default 0). Linux: device path (default
     *               /dev/video0). Windows: DirectShow camera name (required).
     */
    public static FfmpegCameraFrameSource webcam(String device) {
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        String name = device == null ? "" : device.strip();
        List<String> input;
        if (os.contains("mac")) {
            input = List.of("-f", "avfoundation", "-framerate", "30", "-video_size", "1280x720",
                    "-i", (name.isEmpty() ? "0" : name) + ":none");
        } else if (os.contains("win")) {
            input = List.of("-f", "dshow", "-i", "video=" + name);
        } else {
            input = List.of("-f", "v4l2", "-i", name.isEmpty() ? "/dev/video0" : name);
        }
        return new FfmpegCameraFrameSource(input, 640, 360);
    }

    @Override
    public void open() throws IOException {
        List<String> command = new ArrayList<>(List.of(
                System.getProperty("avatar.ffmpeg", "ffmpeg"), "-hide_banner", "-loglevel", "error", "-nostdin"));
        command.addAll(inputArguments);
        // Without passthrough ffmpeg drops up to half the frames to keep a fixed output rate.
        command.addAll(List.of("-an", "-vf", fit(),
                "-fps_mode", "passthrough", "-pix_fmt", "bgr24", "-f", "rawvideo", "-"));
        Process started = new ProcessBuilder(command).start();
        process = started;
        // An unread error stream would eventually fill its pipe and stall ffmpeg.
        Thread.ofVirtual().name("avatar-ffmpeg-errors").start(() -> drainErrors(started));
        if (closed) {
            started.destroy();
        }
    }

    /** Scales without distortion, padding cameras that are not 16:9. */
    private String fit() {
        return "scale=%1$d:%2$d:force_original_aspect_ratio=decrease,pad=%1$d:%2$d:-1:-1".formatted(width, height);
    }

    private void drainErrors(Process started) {
        try (BufferedReader errors = new BufferedReader(
                new InputStreamReader(started.getErrorStream(), StandardCharsets.UTF_8))) {
            for (String line; (line = errors.readLine()) != null; ) {
                if (!line.isBlank()) {
                    lastError = line.strip();
                }
            }
        } catch (IOException _) {
            // The process ended and took its stream with it.
        }
    }

    @Override
    public CameraFrame read() throws IOException, InterruptedException {
        InputStream frames = process.getInputStream();
        byte[] bgr = new byte[width * height * 3];
        if (frames.readNBytes(bgr, 0, bgr.length) < bgr.length) {
            Thread.sleep(50); // let the error reader catch the reason
            throw new IOException("ffmpeg stopped" + (lastError.isEmpty() ? "" : ": " + lastError));
        }
        return new CameraFrame(width, height, bgr, System.nanoTime());
    }

    @Override
    public void close() {
        closed = true;
        Process running = process;
        if (running != null) {
            running.destroy();
        }
    }
}
