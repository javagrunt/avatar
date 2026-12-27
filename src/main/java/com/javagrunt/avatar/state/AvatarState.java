package com.javagrunt.avatar.state;

import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * The single observable model shared by the avatar stage and the settings stage.
 *
 * <p>Threading rule: read and write this only on the JavaFX Application Thread. Capture and
 * inference threads publish immutable records to a mailbox, and
 * {@link com.javagrunt.avatar.AvatarEngine} copies them in here once per frame.
 */
public final class AvatarState {

    // Live, smoothed signals (written by the engine).
    private final DoubleProperty yaw = new SimpleDoubleProperty(0);
    private final DoubleProperty pitch = new SimpleDoubleProperty(0);
    private final DoubleProperty roll = new SimpleDoubleProperty(0);
    private final DoubleProperty leftEyeOpen = new SimpleDoubleProperty(1);
    private final DoubleProperty rightEyeOpen = new SimpleDoubleProperty(1);
    private final DoubleProperty leftBrow = new SimpleDoubleProperty(0);
    private final DoubleProperty rightBrow = new SimpleDoubleProperty(0);
    private final DoubleProperty gazeX = new SimpleDoubleProperty(0);
    private final DoubleProperty gazeY = new SimpleDoubleProperty(0);
    private final DoubleProperty smile = new SimpleDoubleProperty(0);
    private final DoubleProperty pucker = new SimpleDoubleProperty(0);
    /** Where the body sits compared with its usual place, in face heights, and its size (1 is usual). */
    private final DoubleProperty bodyX = new SimpleDoubleProperty(0);
    private final DoubleProperty bodyY = new SimpleDoubleProperty(0);
    private final DoubleProperty bodyScale = new SimpleDoubleProperty(1);
    private final ObjectProperty<ArmPose> leftArm = new SimpleObjectProperty<>(ArmPose.DOWN);
    private final ObjectProperty<ArmPose> rightArm = new SimpleObjectProperty<>(ArmPose.DOWN);
    private final DoubleProperty mouthOpen = new SimpleDoubleProperty(0);
    private final ObjectProperty<Viseme> viseme = new SimpleObjectProperty<>(Viseme.CLOSED);

    // Live status (written by the engine).
    private final DoubleProperty rmsDb = new SimpleDoubleProperty(-90);
    private final DoubleProperty peakDb = new SimpleDoubleProperty(-90);
    private final BooleanProperty gateOpen = new SimpleBooleanProperty(false);
    private final StringProperty audioStatus = new SimpleStringProperty("Starting");
    private final StringProperty visionStatus = new SimpleStringProperty("Starting");
    private final StringProperty calibrationStatus = new SimpleStringProperty("");
    private final BooleanProperty glassesDetected = new SimpleBooleanProperty(false);

    // User settings (persisted). Glasses start on to match the portrait the avatar is drawn from.
    private final ObjectProperty<AccessoryMode> glassesMode = new SimpleObjectProperty<>(AccessoryMode.ON);
    private final StringProperty microphoneId = new SimpleStringProperty("");
    private final DoubleProperty gainDb = new SimpleDoubleProperty(6);
    private final DoubleProperty gateDb = new SimpleDoubleProperty(-45);
    private final DoubleProperty smoothingAlpha = new SimpleDoubleProperty(0.35);
    private final StringProperty visionSource = new SimpleStringProperty("SYNTHETIC");
    private final StringProperty cameraDevice = new SimpleStringProperty("");
    private final BooleanProperty gestures = new SimpleBooleanProperty(true);
    private final BooleanProperty mirror = new SimpleBooleanProperty(true);
    private final ObjectProperty<FaceSignals> neutralFace = new SimpleObjectProperty<>(FaceSignals.NEUTRAL);
    private final ObjectProperty<AvatarStyle> style = new SimpleObjectProperty<>(AvatarStyle.ANIME);
    private final ObjectProperty<Backdrop> backdrop = new SimpleObjectProperty<>(Backdrop.TRANSPARENT);
    private final DoubleProperty stageSize = new SimpleDoubleProperty(640);
    private final DoubleProperty stageX = new SimpleDoubleProperty(Double.NaN);
    private final DoubleProperty stageY = new SimpleDoubleProperty(Double.NaN);

    // Session only: null means live, anything else pins the mouth or arms for testing.
    private final ObjectProperty<Viseme> testViseme = new SimpleObjectProperty<>(null);

    private final ObjectProperty<ArmPose> testGesture = new SimpleObjectProperty<>(null);

    // Derived visibility. Exposed read-only so nothing can bypass the accessory rules.
    private final ReadOnlyBooleanWrapper glassesVisible = new ReadOnlyBooleanWrapper();

    public AvatarState() {
        bindVisibility(glassesVisible, glassesMode, glassesDetected);
    }

    private static void bindVisibility(ReadOnlyBooleanWrapper visible, ObjectProperty<AccessoryMode> mode,
                                       BooleanProperty detected) {
        visible.bind(Bindings.createBooleanBinding(
                () -> AccessoryRules.resolve(mode.get(), detected.get()), mode, detected));
    }

    /** Everything the settings store writes to disk, for change tracking. */
    public Observable[] persistentProperties() {
        return new Observable[] {glassesMode, microphoneId, gainDb,
                gateDb, smoothingAlpha, visionSource, cameraDevice, gestures, mirror, neutralFace, style, backdrop, stageSize, stageX, stageY};
    }

    public DoubleProperty yawProperty() { return yaw; }
    public DoubleProperty pitchProperty() { return pitch; }
    public DoubleProperty rollProperty() { return roll; }
    public DoubleProperty leftEyeOpenProperty() { return leftEyeOpen; }
    public DoubleProperty rightEyeOpenProperty() { return rightEyeOpen; }
    public DoubleProperty leftBrowProperty() { return leftBrow; }
    public DoubleProperty rightBrowProperty() { return rightBrow; }
    public DoubleProperty gazeXProperty() { return gazeX; }
    public DoubleProperty gazeYProperty() { return gazeY; }
    public DoubleProperty smileProperty() { return smile; }
    public DoubleProperty puckerProperty() { return pucker; }
    public DoubleProperty bodyXProperty() { return bodyX; }
    public DoubleProperty bodyYProperty() { return bodyY; }
    public DoubleProperty bodyScaleProperty() { return bodyScale; }
    /** The arm on screen left. */
    public ObjectProperty<ArmPose> leftArmProperty() { return leftArm; }
    /** The arm on screen right. */
    public ObjectProperty<ArmPose> rightArmProperty() { return rightArm; }
    public DoubleProperty mouthOpenProperty() { return mouthOpen; }
    public ObjectProperty<Viseme> visemeProperty() { return viseme; }

    public DoubleProperty rmsDbProperty() { return rmsDb; }
    public DoubleProperty peakDbProperty() { return peakDb; }
    public BooleanProperty gateOpenProperty() { return gateOpen; }
    public StringProperty audioStatusProperty() { return audioStatus; }
    public StringProperty visionStatusProperty() { return visionStatus; }
    public StringProperty calibrationStatusProperty() { return calibrationStatus; }
    public BooleanProperty glassesDetectedProperty() { return glassesDetected; }

    public ObjectProperty<AccessoryMode> glassesModeProperty() { return glassesMode; }
    public StringProperty microphoneIdProperty() { return microphoneId; }
    public DoubleProperty gainDbProperty() { return gainDb; }
    public DoubleProperty gateDbProperty() { return gateDb; }
    public DoubleProperty smoothingAlphaProperty() { return smoothingAlpha; }
    public StringProperty visionSourceProperty() { return visionSource; }
    public StringProperty cameraDeviceProperty() { return cameraDevice; }
    public BooleanProperty gesturesProperty() { return gestures; }
    public BooleanProperty mirrorProperty() { return mirror; }
    public ObjectProperty<FaceSignals> neutralFaceProperty() { return neutralFace; }
    public ObjectProperty<AvatarStyle> styleProperty() { return style; }
    public ObjectProperty<Backdrop> backdropProperty() { return backdrop; }
    public DoubleProperty stageSizeProperty() { return stageSize; }
    public DoubleProperty stageXProperty() { return stageX; }
    public DoubleProperty stageYProperty() { return stageY; }
    public ObjectProperty<Viseme> testVisemeProperty() { return testViseme; }
    public ObjectProperty<ArmPose> testGestureProperty() { return testGesture; }

    public ReadOnlyBooleanProperty glassesVisibleProperty() { return glassesVisible.getReadOnlyProperty(); }
}
