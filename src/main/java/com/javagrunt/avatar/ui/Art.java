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

    /** The Spring leaf. The path uses a unit circle, scaled to {@code radius}. */
    static void springLeaf(GraphicsContext g, double x, double y, double radius, Color leaf, Color cloth) {
        g.save();
        g.translate(x, y);
        g.scale(radius, radius);
        g.setFill(leaf);
        g.beginPath();
        g.moveTo(0.70, -0.67);
        g.lineTo(0.82, -0.84);
        g.bezierCurveTo(0.93, -0.57, 1.01, -0.29, 1.0, 0);
        g.arc(0, 0, 1, 1, 0, -316.4);
        g.closePath();
        g.fill();
        g.setFill(cloth);
        g.beginPath();
        g.moveTo(0.81, -0.66);
        g.bezierCurveTo(0.92, -0.35, 0.97, -0.20, 0.94, 0.02);
        g.bezierCurveTo(0.88, 0.40, 0.75, 0.64, 0.46, 0.65);
        g.bezierCurveTo(0.20, 0.67, -0.10, 0.64, -0.32, 0.59);
        g.bezierCurveTo(0.20, 0.55, 0.62, 0.32, 0.67, -0.14); // vein, lower edge
        g.bezierCurveTo(0.45, 0.28, 0.00, 0.48, -0.53, 0.44); // vein, upper edge
        g.bezierCurveTo(-0.62, 0.42, -0.63, 0.30, -0.62, 0.08);
        g.bezierCurveTo(-0.60, -0.20, -0.42, -0.32, -0.14, -0.33);
        g.bezierCurveTo(0.20, -0.33, 0.52, -0.30, 0.81, -0.66);
        g.closePath();
        g.fill();
        g.fillOval(-0.70, 0.54, 0.2, 0.2);
        g.restore();
    }
}
