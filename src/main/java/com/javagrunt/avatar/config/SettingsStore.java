package com.javagrunt.avatar.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.System.Logger.Level;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;

import com.javagrunt.avatar.state.AvatarState;
import com.javagrunt.avatar.state.FaceSignals;

/**
 * Saves settings as a properties file. The default is {@code ~/.javagrunt-avatar/settings.properties};
 * {@code -Davatar.config=<file>} selects another one. Bad values are ignored one by one, so a damaged
 * file never stops the app from starting.
 */
public final class SettingsStore {

    private static final System.Logger LOG = System.getLogger(SettingsStore.class.getName());

    private final Path file;

    public SettingsStore(Path file) {
        this.file = file.toAbsolutePath();
    }

    public static SettingsStore standard() {
        String override = System.getProperty("avatar.config");
        return new SettingsStore(override != null ? Path.of(override)
                : Path.of(System.getProperty("user.home"), ".javagrunt-avatar", "settings.properties"));
    }

    public void load(AvatarState s) {
        Properties p = new Properties();
        if (Files.exists(file)) {
            try (Reader in = Files.newBufferedReader(file)) {
                p.load(in);
            } catch (IOException | IllegalArgumentException e) {
                LOG.log(Level.WARNING, "Could not read " + file + ", using defaults", e);
                return;
            }
        }
        readEnum(p, "accessory.glasses", s.glassesModeProperty());
        s.microphoneIdProperty().set(p.getProperty("audio.microphone", ""));
        readDouble(p, "audio.gainDb", s.gainDbProperty(), -20, 40);
        readDouble(p, "audio.gateDb", s.gateDbProperty(), -80, 0);
        readDouble(p, "face.smoothingAlpha", s.smoothingAlphaProperty(), 0.02, 1);
        s.visionSourceProperty().set(p.getProperty("vision.source", "SYNTHETIC"));
        s.cameraDeviceProperty().set(p.getProperty("vision.device", ""));
        s.mirrorProperty().set(Boolean.parseBoolean(p.getProperty("vision.mirror", "true")));
        s.gesturesProperty().set(Boolean.parseBoolean(p.getProperty("vision.gestures", "true")));
        readEnum(p, "avatar.style", s.styleProperty());
        readEnum(p, "stage.backdrop", s.backdropProperty());
        readDouble(p, "stage.size", s.stageSizeProperty(), 240, 1600);
        readDouble(p, "stage.x", s.stageXProperty(), -100_000, 100_000);
        readDouble(p, "stage.y", s.stageYProperty(), -100_000, 100_000);
        readNeutral(p, s.neutralFaceProperty());
    }

    public void save(AvatarState s) {
        Properties p = new Properties();
        p.setProperty("accessory.glasses", s.glassesModeProperty().get().name());
        p.setProperty("audio.microphone", s.microphoneIdProperty().get());
        p.setProperty("audio.gainDb", String.valueOf(s.gainDbProperty().get()));
        p.setProperty("audio.gateDb", String.valueOf(s.gateDbProperty().get()));
        p.setProperty("face.smoothingAlpha", String.valueOf(s.smoothingAlphaProperty().get()));
        p.setProperty("vision.source", s.visionSourceProperty().get());
        p.setProperty("vision.device", s.cameraDeviceProperty().get());
        p.setProperty("vision.mirror", String.valueOf(s.mirrorProperty().get()));
        p.setProperty("vision.gestures", String.valueOf(s.gesturesProperty().get()));
        p.setProperty("avatar.style", s.styleProperty().get().name());
        p.setProperty("stage.backdrop", s.backdropProperty().get().name());
        p.setProperty("stage.size", String.valueOf(s.stageSizeProperty().get()));
        p.setProperty("stage.x", String.valueOf(s.stageXProperty().get()));
        p.setProperty("stage.y", String.valueOf(s.stageYProperty().get()));
        FaceSignals n = s.neutralFaceProperty().get();
        p.setProperty("face.neutral", "%s,%s,%s,%s,%s,%s,%s,%s,%s,%s".formatted(n.yaw(), n.pitch(), n.roll(),
                n.leftEyeOpen(), n.rightEyeOpen(), n.leftBrow(), n.rightBrow(), n.gazeX(), n.gazeY(), n.smile()));

        // Write beside the target and move, so a crash cannot leave a half-written file.
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            try (Writer out = Files.newBufferedWriter(temporary)) {
                p.store(out, "JavaGrunt Avatar settings");
            }
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Could not save " + file, e);
        }
    }

    private static <E extends Enum<E>> void readEnum(Properties p, String key, ObjectProperty<E> target) {
        String text = p.getProperty(key);
        if (text != null) {
            try {
                target.set(Enum.valueOf(target.get().getDeclaringClass(), text.strip()));
            } catch (IllegalArgumentException _) {
                LOG.log(Level.WARNING, "Ignoring {0}={1}", key, text);
            }
        }
    }

    private static void readDouble(Properties p, String key, DoubleProperty target, double min, double max) {
        String text = p.getProperty(key);
        if (text != null) {
            try {
                double value = Double.parseDouble(text);
                if (Double.isFinite(value)) {
                    target.set(Math.clamp(value, min, max));
                }
            } catch (NumberFormatException _) {
                LOG.log(Level.WARNING, "Ignoring {0}={1}", key, text);
            }
        }
    }

    private static void readNeutral(Properties p, ObjectProperty<FaceSignals> target) {
        String text = p.getProperty("face.neutral");
        if (text == null) {
            return;
        }
        try {
            String[] v = text.split(",");
            double[] n = new double[10];
            for (int i = 0; i < n.length; i++) {
                n[i] = Double.parseDouble(v[i]);
                if (!Double.isFinite(n[i])) {
                    throw new NumberFormatException("not finite");
                }
            }
            target.set(new FaceSignals(n[0], n[1], n[2], n[3], n[4], n[5], n[6], null, 0,
                    n[7], n[8], n[9], 0));
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException _) {
            LOG.log(Level.WARNING, "Ignoring face.neutral={0}", text);
        }
    }
}
