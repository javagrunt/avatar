package com.javagrunt.avatar.vision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;

import com.javagrunt.avatar.state.FaceSignals;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(20)
class VisionPipelineTest {

    private static final AccessoryDetector NO_ACCESSORIES = _ -> AccessoryScores.NONE;

    private static void waitFor(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(8).toNanos();
        while (!condition.getAsBoolean() && System.nanoTime() < deadline) {
            Thread.sleep(10);
        }
        assertTrue(condition.getAsBoolean(), "timed out");
    }

    private static FfmpegCameraFrameSource testPattern(String input) {
        return new FfmpegCameraFrameSource(List.of("-f", "lavfi", "-i", input), 64, 48);
    }

    private static boolean ffmpegInstalled() {
        try {
            return new ProcessBuilder("ffmpeg", "-version").redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD).start().waitFor() == 0;
        } catch (IOException | InterruptedException _) {
            return false;
        }
    }

    @Test
    void syntheticSourceProducesFaces() throws InterruptedException {
        try (VisionPipeline pipeline = new VisionPipeline()) {
            pipeline.select(VisionSource.SYNTHETIC, "");
            waitFor(() -> pipeline.latest() != null);
            assertNotNull(pipeline.latest().face());
        }
    }

    @Test
    void trackerFailureIsReportedAndASourceSwitchRecovers() throws InterruptedException {
        try (VisionPipeline pipeline = new VisionPipeline()) {
            pipeline.select(new SyntheticCameraFrameSource(), _ -> {
                throw new IllegalStateException("model exploded");
            }, BodyTracker.NONE, NO_ACCESSORIES, "");
            waitFor(() -> pipeline.status().equals("Tracking error: model exploded"));
            pipeline.select(VisionSource.SYNTHETIC, "");
            waitFor(() -> pipeline.latest() != null);
        }
    }

    @Test
    void ffmpegDeliversPixelsInBgrOrder() throws Exception {
        assumeTrue(ffmpegInstalled(), "ffmpeg is not installed");
        try (FfmpegCameraFrameSource source = testPattern("color=c=blue:s=64x48:r=30")) {
            source.open();
            CameraFrame frame = source.read();
            assertEquals(64 * 48 * 3, frame.bgr().length);
            assertTrue((frame.bgr()[0] & 0xFF) > 240, "blue comes first");
            assertTrue((frame.bgr()[2] & 0xFF) < 15, "red comes last");
        }
    }

    @Test
    void ffmpegErrorsReachTheStatusLine() throws Exception {
        assumeTrue(ffmpegInstalled(), "ffmpeg is not installed");
        try (VisionPipeline pipeline = new VisionPipeline()) {
            pipeline.select(testPattern("no_such_filter"), _ -> Optional.of(FaceSignals.NEUTRAL),
                    BodyTracker.NONE, NO_ACCESSORIES, "");
            waitFor(() -> pipeline.status().startsWith("Camera error: ffmpeg stopped: "));
        }
    }
}
