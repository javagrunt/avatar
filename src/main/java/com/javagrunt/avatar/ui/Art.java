package com.javagrunt.avatar.ui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import com.javagrunt.avatar.state.AvatarState;
import com.javagrunt.avatar.state.Backdrop;

/** Drawing helpers shared by the avatar styles. */
final class Art {

    private Art() {
    }

    static void backdrop(GraphicsContext g, AvatarState s, double size) {
        g.clearRect(0, 0, size, size);
        if (s.backdropProperty().get() != Backdrop.TRANSPARENT) {
            g.setFill(s.backdropProperty().get() == Backdrop.GREEN ? Color.web("#00ff00") : Color.web("#ff00ff"));
            g.fillRect(0, 0, size, size);
        }
    }

    static double limit(double value, double limit) {
        return Math.clamp(value, -limit, limit);
    }

    /** Where a point fixed to the head ends up when the head leans by {@code degrees} around a pivot. */
    static double[] leaning(double x, double y, double pivotX, double pivotY, double degrees) {
        double sin = Math.sin(Math.toRadians(degrees));
        double cos = Math.cos(Math.toRadians(degrees));
        double dx = x - pivotX;
        double dy = y - pivotY;
        return new double[] {pivotX + dx * cos - dy * sin, pivotY + dx * sin + dy * cos};
    }
}
