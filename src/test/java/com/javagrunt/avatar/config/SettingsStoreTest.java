package com.javagrunt.avatar.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.javagrunt.avatar.state.AccessoryMode;
import com.javagrunt.avatar.state.AvatarState;
import com.javagrunt.avatar.state.Backdrop;
import com.javagrunt.avatar.state.FaceSignals;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SettingsStoreTest {

    @TempDir
    Path directory;

    @Test
    void settingsSurviveARestart() {
        SettingsStore store = new SettingsStore(directory.resolve("nested/settings.properties"));
        FaceSignals neutral = new FaceSignals(3.5, -1, 0.25, 0.9, 0.8, 0.1, -0.1, null, 0, 0.2, -0.3, 0.1, 0);
        AvatarState saved = new AvatarState();
        saved.glassesModeProperty().set(AccessoryMode.AUTO);
        saved.microphoneIdProperty().set("Mic: ünïcode = 1");
        saved.gateDbProperty().set(-52);
        saved.backdropProperty().set(Backdrop.GREEN);
        saved.gesturesProperty().set(false);
        saved.neutralFaceProperty().set(neutral);
        store.save(saved);

        AvatarState loaded = new AvatarState();
        store.load(loaded);
        assertEquals(AccessoryMode.AUTO, loaded.glassesModeProperty().get());
        assertEquals("Mic: ünïcode = 1", loaded.microphoneIdProperty().get());
        assertEquals(-52, loaded.gateDbProperty().get());
        assertEquals(Backdrop.GREEN, loaded.backdropProperty().get());
        assertEquals(false, loaded.gesturesProperty().get());
        assertEquals(neutral, loaded.neutralFaceProperty().get());
        assertTrue(Double.isNaN(loaded.stageXProperty().get()), "an unset position stays unset");
    }

    @Test
    void badValuesFallBackOneByOne() throws IOException {
        Path file = directory.resolve("settings.properties");
        Files.writeString(file, """
                stage.backdrop=SOMETIMES
                audio.gainDb=loud
                face.smoothingAlpha=99
                face.neutral=1,2
                accessory.glasses=AUTO
                """);
        AvatarState state = new AvatarState();
        new SettingsStore(file).load(state);
        assertEquals(Backdrop.TRANSPARENT, state.backdropProperty().get());
        assertEquals(6, state.gainDbProperty().get());
        assertEquals(1, state.smoothingAlphaProperty().get());
        assertEquals(FaceSignals.NEUTRAL, state.neutralFaceProperty().get());
        assertEquals(AccessoryMode.AUTO, state.glassesModeProperty().get());
    }
}
