package com.javagrunt.avatar;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.Observable;
import javafx.stage.Stage;
import javafx.util.Duration;

import com.javagrunt.avatar.config.SettingsStore;
import com.javagrunt.avatar.state.AvatarState;
import com.javagrunt.avatar.ui.AvatarStage;
import com.javagrunt.avatar.ui.SettingsStage;

/** Wires the shared state, the engine and the two windows together. */
public final class AvatarApp extends Application {

    private final SettingsStore store = SettingsStore.standard();
    private AvatarState state;
    private AvatarEngine engine;

    @Override
    public void start(Stage primaryStage) {
        state = new AvatarState();
        store.load(state);
        engine = new AvatarEngine(state);

        SettingsStage settings = new SettingsStage(state, engine);
        AvatarStage avatar = new AvatarStage(primaryStage, state, settings::reveal);
        engine.setFrameListener(avatar::render);

        saveSoonAfterChanges();
        engine.start();
        avatar.show();
        settings.showBeside(primaryStage);
        // The avatar is the app: closing it quits, while closing settings only hides that window.
        primaryStage.setOnHidden(_ -> Platform.exit());
    }

    /** Ctrl+C under Maven skips stop(), so settings are also saved shortly after each change. */
    private void saveSoonAfterChanges() {
        PauseTransition delay = new PauseTransition(Duration.seconds(1));
        delay.setOnFinished(_ -> store.save(state));
        InvalidationListener changed = _ -> delay.playFromStart();
        for (Observable property : state.persistentProperties()) {
            property.addListener(changed);
        }
    }

    @Override
    public void stop() {
        if (engine != null) {
            engine.close();
            store.save(state);
        }
    }
}
