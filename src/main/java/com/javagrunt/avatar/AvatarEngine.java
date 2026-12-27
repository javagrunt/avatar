package com.javagrunt.avatar;

import java.util.function.DoubleConsumer;

import javafx.animation.AnimationTimer;

import com.javagrunt.avatar.audio.AudioReading;
import com.javagrunt.avatar.audio.MicrophoneCapture;
import com.javagrunt.avatar.state.AccessoryDebouncer;
import com.javagrunt.avatar.state.ArmHold;
import com.javagrunt.avatar.state.ArmPose;
import com.javagrunt.avatar.state.AvatarState;
import com.javagrunt.avatar.state.BodySignals;
import com.javagrunt.avatar.state.EmaFilter;
import com.javagrunt.avatar.state.FaceSignals;
import com.javagrunt.avatar.state.MouthSource;
import com.javagrunt.avatar.state.NeutralCalibrator;
import com.javagrunt.avatar.state.SeatFollower;
import com.javagrunt.avatar.state.Viseme;
import com.javagrunt.avatar.vision.VisionPipeline;
import com.javagrunt.avatar.vision.VisionReading;
import com.javagrunt.avatar.vision.VisionSource;

/**
 * The bridge between background threads and {@link AvatarState}. Once per frame, on the JavaFX
 * Application Thread, it takes the newest audio and vision readings, applies calibration, EMA
 * smoothing and debounce, and writes the result to the state. Workers never queue UI events.
 */
public final class AvatarEngine implements AutoCloseable {

    private static final long STALE_AUDIO_NANOS = 300_000_000L;
    private static final long STALE_VISION_NANOS = 1_000_000_000L;
    private static final double MOUTH_ALPHA = 0.5;

    private final AvatarState state;
    private final MicrophoneCapture microphone = new MicrophoneCapture();
    private final VisionPipeline vision = new VisionPipeline();
    private final NeutralCalibrator calibrator = new NeutralCalibrator(30);

    private final EmaFilter yaw = new EmaFilter(0);
    private final EmaFilter pitch = new EmaFilter(0);
    private final EmaFilter roll = new EmaFilter(0);
    private final EmaFilter leftEye = new EmaFilter(1);
    private final EmaFilter rightEye = new EmaFilter(1);
    private final EmaFilter leftBrow = new EmaFilter(0);
    private final EmaFilter rightBrow = new EmaFilter(0);
    private final EmaFilter gazeX = new EmaFilter(0);
    private final EmaFilter gazeY = new EmaFilter(0);
    private final EmaFilter smile = new EmaFilter(0);
    private final EmaFilter mouth = new EmaFilter(0);
    private final EmaFilter pucker = new EmaFilter(0);

    private final AccessoryDebouncer glasses = new AccessoryDebouncer();

    private final SeatFollower seat = new SeatFollower();
    private final ArmHold leftArm = new ArmHold();
    private final ArmHold rightArm = new ArmHold();

    private DoubleConsumer frameListener = _ -> { };
    private VisionReading lastVision;
    private FaceSignals target = FaceSignals.NEUTRAL;
    private BodySignals body;

    private final AnimationTimer timer = new AnimationTimer() {
        private long previous;

        @Override
        public void handle(long now) {
            double dt = previous == 0 ? 1 / 60.0 : Math.min((now - previous) / 1e9, 0.25);
            previous = now;
            tick(System.nanoTime(), dt);
            frameListener.accept(dt);
        }
    };

    public AvatarEngine(AvatarState state) {
        this.state = state;
        state.microphoneIdProperty().addListener((_, _, id) -> microphone.select(id));
        state.gainDbProperty().addListener(_ -> pushLevels());
        state.gateDbProperty().addListener(_ -> pushLevels());
        state.visionSourceProperty().addListener(_ -> restartVision());
        state.gesturesProperty().addListener((_, _, on) -> vision.setGestures(on));
    }

    /** Called after each state update with the elapsed seconds since the previous frame. */
    public void setFrameListener(DoubleConsumer listener) {
        this.frameListener = listener;
    }

    public void start() {
        vision.setGestures(state.gesturesProperty().get());
        pushLevels();
        restartMicrophone();
        restartVision();
        timer.start();
    }

    public void restartMicrophone() {
        microphone.select(state.microphoneIdProperty().get());
    }

    public void restartVision() {
        VisionSource source = VisionSource.fromId(state.visionSourceProperty().get());
        calibrator.cancel();
        state.calibrationStatusProperty().set("");
        if (source == VisionSource.FFMPEG && state.neutralFaceProperty().get().equals(FaceSignals.NEUTRAL)) {
            calibrateNeutralFace(); // everyone rests differently, so an uncalibrated face looks like a frown
        }
        vision.select(source, state.cameraDeviceProperty().get());
    }

    /** Starts averaging the user's resting face over the next second of tracking. */
    public void calibrateNeutralFace() {
        calibrator.begin();
        state.calibrationStatusProperty().set("Hold a resting face");
    }

    public void resetCalibration() {
        calibrator.cancel();
        state.neutralFaceProperty().set(FaceSignals.NEUTRAL);
        state.calibrationStatusProperty().set("Calibration cleared");
    }

    private void pushLevels() {
        microphone.setLevels(state.gainDbProperty().get(), state.gateDbProperty().get());
    }

    private void tick(long now, double dt) {
        updateVision(now);
        smoothFace(dt);
        updateBody(now, dt);
        updateAudio(now, dt);
    }

    private void updateVision(long now) {
        state.visionStatusProperty().set(vision.status());
        VisionReading reading = vision.latest();
        if (reading == null || now - reading.nanoTime() > STALE_VISION_NANOS) {
            target = FaceSignals.NEUTRAL;
            body = null;
            return;
        }
        if (reading == lastVision) {
            return;
        }
        lastVision = reading;
        body = reading.body() != null && state.mirrorProperty().get() ? reading.body().mirrored() : reading.body();
        if (reading.face() == null) {
            target = FaceSignals.NEUTRAL;
        } else {
            calibrator.offer(reading.face()).ifPresent(neutral -> {
                state.neutralFaceProperty().set(neutral);
                state.calibrationStatusProperty().set("Calibrated");
            });
            FaceSignals face = reading.face().relativeTo(state.neutralFaceProperty().get());
            target = state.mirrorProperty().get() ? face.mirrored() : face;
        }
        long at = reading.nanoTime();
        state.glassesDetectedProperty().set(glasses.update(reading.accessories().glasses(), at));
    }

    private void smoothFace(double dt) {
        double alpha = state.smoothingAlphaProperty().get();
        // A blink lasts about 150 ms, so eyes get two filter steps per frame or heavy smoothing hides it.
        double eyeAlpha = 1 - (1 - alpha) * (1 - alpha);
        state.yawProperty().set(yaw.update(target.yaw(), alpha, dt));
        state.pitchProperty().set(pitch.update(target.pitch(), alpha, dt));
        state.rollProperty().set(roll.update(target.roll(), alpha, dt));
        state.leftBrowProperty().set(leftBrow.update(target.leftBrow(), alpha, dt));
        state.rightBrowProperty().set(rightBrow.update(target.rightBrow(), alpha, dt));
        state.gazeXProperty().set(gazeX.update(target.gazeX(), alpha, dt));
        state.gazeYProperty().set(gazeY.update(target.gazeY(), alpha, dt));
        state.smileProperty().set(smile.update(target.smile(), alpha, dt));
        state.leftEyeOpenProperty().set(leftEye.update(target.leftEyeOpen(), eyeAlpha, dt));
        state.rightEyeOpenProperty().set(rightEye.update(target.rightEyeOpen(), eyeAlpha, dt));
    }

    private void updateBody(long now, double dt) {
        seat.update(body, state.smoothingAlphaProperty().get() * 0.5, dt);
        state.bodyXProperty().set(seat.x());
        state.bodyYProperty().set(seat.y());
        state.bodyScaleProperty().set(seat.scale());

        ArmPose left = leftArm.update(body == null ? ArmPose.DOWN : body.left(), now);
        ArmPose right = rightArm.update(body == null ? ArmPose.DOWN : body.right(), now);
        ArmPose test = state.testGestureProperty().get();
        if (test != null) {
            boolean both = test == ArmPose.ARMS_WIDE || test == ArmPose.HEAD_REST;
            left = both ? test : ArmPose.DOWN;
            right = test;
        }
        state.leftArmProperty().set(left);
        state.rightArmProperty().set(right);
    }

    private void updateAudio(long now, double dt) {
        AudioReading reading = microphone.latest();
        if (now - reading.nanoTime() > STALE_AUDIO_NANOS) {
            reading = AudioReading.silence(now);
        }
        state.audioStatusProperty().set(microphone.status());
        state.rmsDbProperty().set(reading.rmsDb());
        state.peakDbProperty().set(reading.peakDb());
        state.gateOpenProperty().set(reading.gateOpen());

        Viseme test = state.testVisemeProperty().get();
        Viseme seen = target.viseme();
        state.visemeProperty().set(MouthSource.choose(test, seen, target.mouthOpen(), reading.viseme()));
        double open = test != null ? 0.8 : seen != null ? target.mouthOpen() : reading.mouthOpen();
        state.mouthOpenProperty().set(mouth.update(open, MOUTH_ALPHA, dt));
        state.puckerProperty().set(pucker.update(test != null ? 0 : target.pucker(), MOUTH_ALPHA, dt));
    }

    @Override
    public void close() {
        timer.stop();
        microphone.close();
        vision.close();
    }
}
