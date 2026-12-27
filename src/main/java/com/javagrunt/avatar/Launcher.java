package com.javagrunt.avatar;

import javafx.application.Application;

/**
 * Entry point for every way of running the app. The JVM refuses to start a main class that extends
 * {@link Application} when JavaFX is on the classpath, as it is in the shaded jar, so this one does not.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        Application.launch(AvatarApp.class, args);
    }
}
