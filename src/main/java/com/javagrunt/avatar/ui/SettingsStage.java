package com.javagrunt.avatar.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.StringProperty;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import com.javagrunt.avatar.AvatarEngine;
import com.javagrunt.avatar.audio.MicrophoneDevice;
import com.javagrunt.avatar.state.AccessoryMode;
import com.javagrunt.avatar.state.ArmPose;
import com.javagrunt.avatar.state.AvatarState;
import com.javagrunt.avatar.state.AvatarStyle;
import com.javagrunt.avatar.state.Backdrop;
import com.javagrunt.avatar.state.Viseme;
import com.javagrunt.avatar.vision.VisionSource;

/** The control window. Every control edits {@link AvatarState}; the avatar stage reacts to that. */
public final class SettingsStage {

    private static final double METER_FLOOR_DB = -60;

    private final AvatarState state;
    private final AvatarEngine engine;
    private final Stage stage = new Stage();
    private final ComboBox<MicrophoneDevice> microphones = new ComboBox<>();
    private boolean refreshingMicrophones;

    public SettingsStage(AvatarState state, AvatarEngine engine) {
        this.state = state;
        this.engine = engine;

        VBox content = new VBox(glasses(), microphone(), mouth(), face(), avatarWindow());
        content.getStyleClass().add("settings");
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);

        Scene scene = new Scene(scroll, 460, 780);
        scene.getStylesheets().add(SettingsStage.class.getResource("settings.css").toExternalForm());
        stage.setTitle("JavaGrunt Avatar Settings");
        stage.setMinWidth(420);
        stage.setMinHeight(320);
        stage.setScene(scene);
        refreshMicrophones();
    }

    /** First show: placed next to the avatar when the screen has room. */
    public void showBeside(Stage avatar) {
        List<Screen> screens = Screen.getScreensForRectangle(
                avatar.getX(), avatar.getY(), avatar.getWidth(), avatar.getHeight());
        Rectangle2D area = (screens.isEmpty() ? Screen.getPrimary() : screens.getFirst()).getVisualBounds();
        stage.setHeight(Math.min(810, area.getHeight()));
        stage.show();
        double right = avatar.getX() + avatar.getWidth() + 12;
        double left = avatar.getX() - stage.getWidth() - 12;
        double x = right + stage.getWidth() <= area.getMaxX() ? right : Math.max(area.getMinX(), left);
        stage.setX(x);
        stage.setY(Math.clamp(avatar.getY(), area.getMinY(), area.getMaxY() - stage.getHeight()));
    }

    public void reveal() {
        stage.show();
        stage.setIconified(false);
        stage.toFront();
    }

    // ---- sections

    private Node glasses() {
        return section("Glasses",
                row("Show", accessory(state.glassesModeProperty(), state.glassesDetectedProperty())));
    }

    private Node microphone() {
        microphones.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(microphones, Priority.ALWAYS);
        microphones.valueProperty().addListener((_, _, device) -> {
            if (!refreshingMicrophones && device != null) {
                state.microphoneIdProperty().set(device.id());
            }
        });
        Button refresh = new Button("Refresh");
        refresh.setOnAction(_ -> {
            refreshMicrophones();
            engine.restartMicrophone();
        });
        Label gate = new Label();
        gate.textProperty().bind(Bindings.when(state.gateOpenProperty()).then("Open").otherwise("Closed"));
        gate.setMinWidth(56);
        return section("Microphone",
                row("Input", line(microphones, refresh)),
                row("RMS", meter(state.rmsDbProperty())),
                row("Peak", meter(state.peakDbProperty())),
                row("Gain", slider(state.gainDbProperty(), -20, 40, "%.0f dB"::formatted)),
                row("Noise gate", slider(state.gateDbProperty(), -80, 0, "%.0f dB"::formatted)),
                row("Gate", gate),
                status(state.audioStatusProperty()));
    }

    private Node mouth() {
        return section("Test mouth",
                visemeButtons(),
                hint("Live follows your voice. The others hold one shape for testing."));
    }

    private Node face() {
        ComboBox<VisionSource> source = new ComboBox<>();
        source.getItems().setAll(VisionSource.values());
        source.setValue(VisionSource.fromId(state.visionSourceProperty().get()));
        source.valueProperty().addListener((_, _, chosen) -> state.visionSourceProperty().set(chosen.name()));

        TextField device = new TextField();
        device.setPromptText("Default camera");
        device.textProperty().bindBidirectional(state.cameraDeviceProperty());
        device.setOnAction(_ -> engine.restartVision());
        device.disableProperty().bind(source.valueProperty().isEqualTo(VisionSource.SYNTHETIC));
        HBox.setHgrow(device, Priority.ALWAYS);
        Button restart = new Button("Restart camera");
        restart.setOnAction(_ -> engine.restartVision());

        CheckBox mirror = new CheckBox("Move like a mirror image");
        mirror.selectedProperty().bindBidirectional(state.mirrorProperty());

        CheckBox gestures = new CheckBox("Recognize hands and seat movement");
        gestures.selectedProperty().bindBidirectional(state.gesturesProperty());
        ComboBox<ArmPose> gesture = new ComboBox<>();
        gesture.getItems().add(null);
        gesture.getItems().addAll(ArmPose.values());
        gesture.setConverter(new StringConverter<>() {
            @Override
            public String toString(ArmPose pose) {
                return pose == null ? "Live" : pose.name();
            }

            @Override
            public ArmPose fromString(String text) {
                return null; // the box is not editable
            }
        });
        gesture.valueProperty().bindBidirectional(state.testGestureProperty());

        Button calibrate = new Button("Calibrate neutral face");
        calibrate.setOnAction(_ -> engine.calibrateNeutralFace());
        Button reset = new Button("Reset");
        reset.setOnAction(_ -> engine.resetCalibration());
        Label calibration = hint("");
        calibration.textProperty().bind(state.calibrationStatusProperty());

        return section("Face tracking",
                row("Source", source),
                row("Camera", line(device, restart)),
                status(state.visionStatusProperty()),
                row("Mirror", mirror),
                row("Gestures", gestures),
                row("Test gesture", gesture),
                row("Smoothing", slider(state.smoothingAlphaProperty(), 0.02, 1, "%.2f"::formatted)),
                hint("Lower alpha is steadier. Higher alpha reacts faster."),
                row("Neutral", line(calibrate, reset)),
                calibration);
    }

    private Node avatarWindow() {
        ComboBox<AvatarStyle> style = new ComboBox<>();
        style.getItems().setAll(AvatarStyle.values());
        style.valueProperty().bindBidirectional(state.styleProperty());
        ComboBox<Backdrop> backdrop = new ComboBox<>();
        backdrop.getItems().setAll(Backdrop.values());
        backdrop.valueProperty().bindBidirectional(state.backdropProperty());
        return section("Avatar window",
                row("Style", style),
                row("Size", slider(state.stageSizeProperty(), 240, 1200, "%.0f px"::formatted)),
                row("Background", backdrop),
                hint("Use green or magenta with a chroma key filter if OBS shows black behind the avatar."));
    }

    // ---- building blocks

    private static VBox section(String title, Node... children) {
        Label heading = new Label(title);
        heading.getStyleClass().add("heading");
        VBox box = new VBox(heading);
        box.getChildren().addAll(children);
        box.getStyleClass().add("section");
        return box;
    }

    private static HBox row(String name, Node control) {
        Label label = new Label(name);
        label.getStyleClass().add("row-label");
        label.setLabelFor(control);
        HBox.setHgrow(control, Priority.ALWAYS);
        return line(label, control);
    }

    private static HBox line(Node... children) {
        HBox box = new HBox(children);
        box.getStyleClass().add("line");
        return box;
    }

    private static Label hint(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("hint");
        label.setWrapText(true);
        return label;
    }

    private static Label status(StringProperty text) {
        Label label = hint("");
        label.textProperty().bind(text);
        return label;
    }

    private static Node accessory(ObjectProperty<AccessoryMode> mode, ReadOnlyBooleanProperty detected) {
        List<ToggleButton> buttons = new ArrayList<>();
        for (AccessoryMode option : AccessoryMode.values()) {
            buttons.add(option(option.name(), option, mode));
        }
        Label detection = hint("");
        detection.textProperty().bind(Bindings.when(detected).then("Detected").otherwise("Not detected"));
        detection.visibleProperty().bind(mode.isEqualTo(AccessoryMode.AUTO));
        return line(segmented(buttons), detection);
    }

    private Node visemeButtons() {
        List<ToggleButton> buttons = new ArrayList<>();
        buttons.add(option("Live", null, state.testVisemeProperty()));
        for (Viseme viseme : Viseme.values()) {
            buttons.add(option(viseme.name(), viseme, state.testVisemeProperty()));
        }
        return segmented(buttons);
    }

    private static <T> ToggleButton option(String text, T value, ObjectProperty<T> target) {
        ToggleButton button = new ToggleButton(text);
        button.setMnemonicParsing(false); // keep the underscore in names like A_O
        button.setSelected(target.get() == value);
        button.setMinWidth(Region.USE_PREF_SIZE);
        // Always re-select on click: a segmented control has no "nothing chosen" state.
        button.setOnAction(_ -> {
            target.set(value);
            button.setSelected(true);
        });
        target.addListener((_, _, now) -> {
            if (now == value) {
                button.setSelected(true);
            }
        });
        return button;
    }

    private static HBox segmented(List<ToggleButton> buttons) {
        ToggleGroup group = new ToggleGroup();
        group.getToggles().addAll(buttons);
        buttons.getFirst().getStyleClass().add("left-pill");
        buttons.subList(1, buttons.size() - 1).forEach(b -> b.getStyleClass().add("center-pill"));
        buttons.getLast().getStyleClass().add("right-pill");
        HBox box = new HBox();
        box.getChildren().addAll(buttons);
        return box;
    }

    private static Node slider(DoubleProperty value, double min, double max, DoubleFunction<String> format) {
        Slider slider = new Slider(min, max, value.get());
        slider.valueProperty().bindBidirectional(value);
        HBox.setHgrow(slider, Priority.ALWAYS);
        Label readout = new Label();
        readout.getStyleClass().add("readout");
        readout.textProperty().bind(Bindings.createStringBinding(() -> format.apply(value.get()), value));
        return line(slider, readout);
    }

    private static Node meter(ReadOnlyDoubleProperty db) {
        ProgressBar bar = new ProgressBar(0);
        bar.progressProperty().bind(Bindings.createDoubleBinding(
                () -> Math.clamp(1 - db.get() / METER_FLOOR_DB, 0.0, 1.0), db));
        bar.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(bar, Priority.ALWAYS);
        Label readout = new Label();
        readout.getStyleClass().add("readout");
        readout.textProperty().bind(Bindings.createStringBinding(() -> "%.0f dB".formatted(db.get()), db));
        return line(bar, readout);
    }

    /** Asks the OS for inputs on a virtual thread, then fills the list on the UI thread. */
    private void refreshMicrophones() {
        Thread.ofVirtual().name("avatar-mic-list").start(() -> {
            List<MicrophoneDevice> found = MicrophoneDevice.list();
            Platform.runLater(() -> showMicrophones(found));
        });
    }

    private void showMicrophones(List<MicrophoneDevice> found) {
        String wanted = state.microphoneIdProperty().get();
        List<MicrophoneDevice> items = new ArrayList<>(found);
        MicrophoneDevice selected = items.stream().filter(d -> d.id().equals(wanted)).findFirst().orElse(null);
        if (selected == null) {
            // Keep an unplugged microphone selected so it works again after reconnecting.
            selected = new MicrophoneDevice(wanted, wanted + " (not connected)");
            items.add(selected);
        }
        refreshingMicrophones = true;
        microphones.getItems().setAll(items);
        microphones.setValue(selected);
        refreshingMicrophones = false;
    }
}
