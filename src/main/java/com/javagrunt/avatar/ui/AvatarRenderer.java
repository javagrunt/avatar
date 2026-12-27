package com.javagrunt.avatar.ui;

import java.util.List;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

import com.javagrunt.avatar.state.AvatarState;
import com.javagrunt.avatar.state.Backdrop;
import com.javagrunt.avatar.state.Viseme;

/**
 * Draws the avatar as flat 2D layers, back to front, in a fixed 640x640 coordinate space that is
 * scaled to the canvas. Layers further forward shift more with head movement, which fakes depth.
 */
final class AvatarRenderer {

    static final double UNITS = 640;

    private static final double CX = 320;
    private static final double EAR_X = 118;
    private static final double EAR_Y = 268;
    private static final double EYE_Y = 248;
    private static final double EYE_DX = 51;
    private static final double NOSE_Y = 300;
    private static final double MOUTH_Y = 346;
    private static final double CHIN_Y = 414;
    private static final double NECK_Y = 430;
    private static final double MOUTH_ALPHA = 0.45;

    @FunctionalInterface
    private interface Layer {
        void draw(GraphicsContext g, AvatarState s);
    }

    private final AvatarPalette c;
    /** Z-order, back to front. */
    private final List<Layer> headLayers = List.of(
            this::baseHead,
            this::eyesAndBrows,
            this::glasses,
            this::mouth);

    private MouthShape mouth = MouthShape.of(Viseme.CLOSED, 0);

    AvatarRenderer(AvatarPalette palette) {
        this.c = palette;
    }

    void render(GraphicsContext g, AvatarState s, double size, double dt) {
        mouth = mouth.blend(MouthShape.of(s.visemeProperty().get(), s.mouthOpenProperty().get()), MOUTH_ALPHA, dt);

        g.clearRect(0, 0, size, size);
        if (s.backdropProperty().get() != Backdrop.TRANSPARENT) {
            g.setFill(s.backdropProperty().get() == Backdrop.GREEN ? Color.web("#00ff00") : Color.web("#ff00ff"));
            g.fillRect(0, 0, size, size);
        }

        g.save();
        g.scale(size / UNITS, size / UNITS);
        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineJoin(StrokeLineJoin.ROUND);
        double roll = clampDegrees(s.rollProperty().get(), 25);
        body(g, roll);
        g.translate(CX, NECK_Y);
        g.rotate(roll);
        g.translate(-CX, -NECK_Y);
        for (Layer layer : headLayers) {
            g.save();
            layer.draw(g, s);
            g.restore();
        }
        g.restore();
    }

    /** Shifts the current layer with head turn and tilt. Negative depth moves the other way (behind). */
    private static void parallax(GraphicsContext g, AvatarState s, double depth) {
        g.translate(clampDegrees(s.yawProperty().get(), 35) * depth, clampDegrees(s.pitchProperty().get(), 25) * depth);
    }

    private static double clampDegrees(double value, double limit) {
        return Math.clamp(value, -limit, limit);
    }

    private void outline(GraphicsContext g, double width) {
        g.setStroke(c.outline());
        g.setLineWidth(width);
    }

    private void body(GraphicsContext g, double roll) {
        neck(g, roll);
        outline(g, 5);
        g.setFill(c.shirt());
        shirtPath(g);
        g.fill();

        g.save();
        shirtPath(g);
        g.clip();
        g.setFill(c.shirtShade());
        g.beginPath(); // shaded side, away from the light
        g.moveTo(20, 660);
        g.lineTo(40, 500);
        g.bezierCurveTo(90, 540, 130, 590, 150, 660);
        g.closePath();
        g.fill();
        g.beginPath(); // shadow under the collar
        g.moveTo(232, 456);
        g.bezierCurveTo(262, 510, 340, 520, 408, 456);
        g.bezierCurveTo(350, 502, 280, 500, 232, 456);
        g.closePath();
        g.fill();
        g.restore();

        shirtPath(g);
        g.stroke();
        outline(g, 3);
        g.beginPath(); // collar rib
        g.moveTo(226, 462);
        g.bezierCurveTo(262, 518, 378, 518, 414, 462);
        g.moveTo(112, 566); // sleeve seams
        g.quadraticCurveTo(126, 604, 124, 650);
        g.moveTo(528, 566);
        g.quadraticCurveTo(514, 604, 516, 650);
        g.moveTo(176, 520); // folds
        g.quadraticCurveTo(196, 556, 198, 590);
        g.moveTo(462, 516);
        g.quadraticCurveTo(450, 536, 448, 560);
        g.stroke();
        springLeaf(g, CX, 576, 50);
    }

    private void neck(GraphicsContext g, double roll) {
        outline(g, 5);
        g.setFill(c.skin());
        neckPath(g, roll);
        g.fill();
        g.save();
        neckPath(g, roll);
        g.clip();
        g.setFill(c.skinShade()); // shadow cast by the jaw
        g.beginPath();
        double[] left = leaning(190, 330, roll);
        double[] right = leaning(450, 330, roll);
        double[] jaw = leaning(410, 402, roll);
        double[] throat = leaning(380, 446, roll);
        g.moveTo(left[0], left[1]);
        g.lineTo(right[0], right[1]);
        g.lineTo(jaw[0], jaw[1]);
        g.bezierCurveTo(throat[0], throat[1], 320, 462, 288, 470);
        g.lineTo(280, 520);
        g.lineTo(190, 520);
        g.closePath();
        g.fill();
        g.restore();
        neckPath(g, roll);
        g.stroke();
        outline(g, 3);
        g.beginPath();
        g.moveTo(304, 458);
        g.lineTo(314, 482);
        g.moveTo(368, 452);
        g.lineTo(358, 480);
        g.stroke();
    }

    /** The top edge leans with the head and stays hidden behind the jaw; the collar end stays put. */
    private static void neckPath(GraphicsContext g, double roll) {
        double[] topLeft = leaning(258, 340, roll);
        double[] topRight = leaning(382, 340, roll);
        double[] sideLeft = leaning(251, 405, roll);
        double[] sideRight = leaning(389, 405, roll);
        g.beginPath();
        g.moveTo(topLeft[0], topLeft[1]);
        g.bezierCurveTo(sideLeft[0], sideLeft[1], 250, 440, 228, 462);
        g.bezierCurveTo(270, 520, 370, 520, 412, 462);
        g.bezierCurveTo(390, 440, sideRight[0], sideRight[1], topRight[0], topRight[1]);
        g.closePath();
    }

    /** Where a point fixed to the head ends up when the head leans by {@code degrees}. */
    private static double[] leaning(double x, double y, double degrees) {
        double sin = Math.sin(Math.toRadians(degrees));
        double cos = Math.cos(Math.toRadians(degrees));
        double dx = x - CX;
        double dy = y - NECK_Y;
        return new double[] {CX + dx * cos - dy * sin, NECK_Y + dx * sin + dy * cos};
    }

    private static void shirtPath(GraphicsContext g) {
        g.beginPath();
        g.moveTo(234, 450);
        g.bezierCurveTo(200, 472, 150, 478, 110, 492);
        g.bezierCurveTo(56, 512, 36, 580, 26, 660);
        g.lineTo(614, 660);
        g.bezierCurveTo(604, 580, 584, 512, 530, 492);
        g.bezierCurveTo(490, 478, 440, 472, 406, 450);
        g.bezierCurveTo(376, 502, 264, 502, 234, 450);
        g.closePath();
    }

    /** The Spring leaf on the shirt. The path uses a unit circle, scaled to {@code radius}. */
    private void springLeaf(GraphicsContext g, double x, double y, double radius) {
        g.save();
        g.translate(x, y);
        g.scale(radius, radius);
        g.setFill(c.logo());
        g.beginPath();
        g.moveTo(0.70, -0.67);
        g.lineTo(0.82, -0.84);
        g.bezierCurveTo(0.93, -0.57, 1.01, -0.29, 1.0, 0);
        g.arc(0, 0, 1, 1, 0, -316.4);
        g.closePath();
        g.fill();
        g.setFill(c.shirt());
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

    private void baseHead(GraphicsContext g, AvatarState s) {
        g.save();
        parallax(g, s, -0.25);
        ear(g, -1);
        ear(g, 1);
        g.restore();

        double chin = CHIN_Y + mouth.opening() * 0.14; // the jaw drops as the mouth opens
        outline(g, 5);
        g.setFill(c.skin());
        headPath(g, chin);
        g.fill();
        g.save();
        headPath(g, chin);
        g.clip();
        g.setFill(c.skinShade()); // underside of the jaw
        g.beginPath();
        g.moveTo(208, 340);
        g.bezierCurveTo(240, chin - 14, 300, chin - 10, 330, chin - 11);
        g.bezierCurveTo(366, chin - 12, 390, chin - 34, 410, 366);
        g.lineTo(440, chin + 20);
        g.lineTo(200, chin + 20);
        g.closePath();
        g.fill();
        parallax(g, s, 0.3);
        g.setFill(c.skinLight()); // sheen on the scalp
        g.save();
        g.translate(366, 142);
        g.rotate(32);
        g.fillOval(-27, -9, 54, 18);
        g.restore();
        g.restore();
        headPath(g, chin);
        g.stroke();
        nose(g, s);
    }

    private static void headPath(GraphicsContext g, double chin) {
        g.beginPath();
        g.moveTo(CX, 96);
        g.bezierCurveTo(394, 96, 434, 152, 435, 232);
        g.bezierCurveTo(436, 266, 432, 300, 424, 330);
        g.bezierCurveTo(412, 376, 366, chin, CX, chin);
        g.bezierCurveTo(274, chin, 228, 376, 216, 330);
        g.bezierCurveTo(208, 300, 204, 266, 205, 232);
        g.bezierCurveTo(206, 152, 246, 96, CX, 96);
        g.closePath();
    }

    /** @param side -1 for screen left, 1 for screen right */
    private void ear(GraphicsContext g, double side) {
        g.save();
        g.translate(CX + side * EAR_X, EAR_Y);
        g.scale(side, 1);
        outline(g, 5);
        g.setFill(side < 0 ? c.skinShade() : c.skin());
        g.beginPath();
        g.moveTo(-8, -26);
        g.bezierCurveTo(6, -44, 30, -38, 27, -8);
        g.bezierCurveTo(25, 14, 14, 36, -10, 34);
        g.closePath();
        g.fill();
        g.stroke();
        outline(g, 3);
        g.beginPath();
        g.moveTo(17, -20);
        g.bezierCurveTo(4, -24, 4, -6, 8, 0);
        g.quadraticCurveTo(8, 12, 0, 18);
        g.stroke();
        g.restore();
    }

    private void nose(GraphicsContext g, AvatarState s) {
        g.save();
        parallax(g, s, 0.7);
        g.setFill(c.skinShade());
        g.beginPath();
        g.moveTo(CX - 27, NOSE_Y);
        g.quadraticCurveTo(CX - 14, NOSE_Y + 7, CX, NOSE_Y + 7);
        g.quadraticCurveTo(CX + 14, NOSE_Y + 7, CX + 27, NOSE_Y);
        g.quadraticCurveTo(CX + 14, NOSE_Y + 17, CX, NOSE_Y + 17);
        g.quadraticCurveTo(CX - 14, NOSE_Y + 17, CX - 27, NOSE_Y);
        g.closePath();
        g.fill();
        outline(g, 3.5);
        g.beginPath();
        g.moveTo(CX - 25, NOSE_Y - 12); // wings
        g.quadraticCurveTo(CX - 35, NOSE_Y + 2, CX - 23, NOSE_Y + 6);
        g.moveTo(CX + 25, NOSE_Y - 12);
        g.quadraticCurveTo(CX + 35, NOSE_Y + 2, CX + 23, NOSE_Y + 6);
        g.moveTo(CX - 15, NOSE_Y + 3); // nostrils
        g.quadraticCurveTo(CX - 9, NOSE_Y + 2, CX - 5, NOSE_Y + 8);
        g.moveTo(CX + 15, NOSE_Y + 3);
        g.quadraticCurveTo(CX + 9, NOSE_Y + 2, CX + 5, NOSE_Y + 8);
        g.stroke();
        g.restore();
    }

    private void eyesAndBrows(GraphicsContext g, AvatarState s) {
        parallax(g, s, 0.5);
        double lookX = clampDegrees(s.yawProperty().get(), 25) * 0.25;
        double lookY = clampDegrees(s.pitchProperty().get(), 20) * 0.15;
        eye(g, -1, s.leftEyeOpenProperty().get(), lookX, lookY);
        eye(g, 1, s.rightEyeOpenProperty().get(), lookX, lookY);
        brow(g, -1, s.leftBrowProperty().get());
        brow(g, 1, s.rightBrowProperty().get());
    }

    /** @param side -1 for screen left, 1 for screen right */
    private void eye(GraphicsContext g, double side, double open, double lookX, double lookY) {
        double x = CX + side * EYE_DX;
        double o = Math.clamp(open, 0.0, 1.0);
        double lid = EYE_Y + 7 - 33 * o; // control point of the upper lid: above when open, below when shut
        if (o > 0.12) {
            g.save();
            eyePath(g, x, lid, 17 * o);
            g.clip();
            g.setFill(c.eyeWhite());
            g.fillRect(x - 26, EYE_Y - 20, 52, 40);
            g.setFill(c.iris());
            g.fillOval(x + lookX - 10.5, EYE_Y - 3 + lookY - 10.5, 21, 21);
            g.setFill(Color.WHITE);
            g.fillOval(x + lookX + 1, EYE_Y - 3 + lookY - 6, 5, 5);
            g.restore();
            g.setStroke(c.skinShade());
            g.setLineWidth(2.5);
            g.beginPath();
            g.moveTo(x - 16, EYE_Y + 5);
            g.quadraticCurveTo(x, EYE_Y + 17 * o, x + 16, EYE_Y + 5);
            g.stroke();
        }
        outline(g, 4.5);
        g.beginPath();
        g.moveTo(x - 23, EYE_Y + 3);
        g.quadraticCurveTo(x, lid, x + 23, EYE_Y + 3);
        g.stroke();
    }

    private static void eyePath(GraphicsContext g, double x, double lid, double lower) {
        g.beginPath();
        g.moveTo(x - 22, EYE_Y + 3);
        g.quadraticCurveTo(x, lid, x + 22, EYE_Y + 3);
        g.quadraticCurveTo(x, EYE_Y + 3 + lower, x - 22, EYE_Y + 3);
        g.closePath();
    }

    /** A lowered brow tilts its inner end down. */
    private void brow(GraphicsContext g, double side, double raise) {
        double x = CX + side * EYE_DX;
        double y = EYE_Y - 35 - 13 * Math.clamp(raise, -1.0, 1.0);
        double frown = 8 * Math.max(0, -raise);
        g.setStroke(c.brow());
        g.setLineWidth(7);
        g.beginPath();
        g.moveTo(x + side * 30, y + 5);
        g.quadraticCurveTo(x + side * 6, y - 8, x - side * 24, y + 2 + frown);
        g.stroke();
    }

    private void glasses(GraphicsContext g, AvatarState s) {
        if (!s.glassesVisibleProperty().get()) {
            return;
        }
        double shift = clampDegrees(s.yawProperty().get(), 35);
        parallax(g, s, 0.55);
        g.setStroke(c.frame());
        g.setLineWidth(6);
        for (double side : new double[] {-1, 1}) {
            // The far end of each arm stays at the ear, so it stretches and shrinks with head turn.
            g.strokeLine(CX + side * (EYE_DX + 42), EYE_Y - 16, CX + side * (EAR_X - 5) - shift * 0.75, EYE_Y - 6);
            lensPath(g, side);
            g.setFill(c.lens());
            g.fill();
            g.stroke();
            g.setLineWidth(9); // heavier brow line
            g.strokeLine(CX + side * 15, EYE_Y - 21, CX + side * (EYE_DX + 41), EYE_Y - 22);
            g.setLineWidth(6);
        }
        g.beginPath();
        g.moveTo(CX - 13, EYE_Y - 13);
        g.quadraticCurveTo(CX, EYE_Y - 19, CX + 13, EYE_Y - 13);
        g.stroke();
    }

    private static void lensPath(GraphicsContext g, double side) {
        double in = CX + side * 12;
        double out = CX + side * (EYE_DX + 43);
        g.beginPath();
        g.moveTo(in, EYE_Y - 21);
        g.lineTo(out, EYE_Y - 22);
        g.bezierCurveTo(out, EYE_Y + 2, out - side * 2, EYE_Y + 28, out - side * 18, EYE_Y + 28);
        g.lineTo(in + side * 20, EYE_Y + 28);
        g.bezierCurveTo(in + side * 6, EYE_Y + 28, in + side * 2, EYE_Y + 4, in, EYE_Y - 21);
        g.closePath();
    }

    private void mouth(GraphicsContext g, AvatarState s) {
        parallax(g, s, 0.5);
        MouthShape m = mouth;
        double corner = MOUTH_Y - m.smile();
        double bottom = MOUTH_Y + m.opening() * 0.75;
        outline(g, 3);
        g.beginPath();
        for (double side : new double[] {-1, 1}) { // smile creases
            g.moveTo(CX + side * (m.halfWidth() - 3), corner - 5);
            g.quadraticCurveTo(CX + side * (m.halfWidth() + 4), corner - 3, CX + side * (m.halfWidth() + 5), corner + 5);
        }
        double chinLine = Math.max(bottom, MOUTH_Y + 6) + 15; // under the lower lip
        g.moveTo(CX - 16, chinLine);
        g.quadraticCurveTo(CX, chinLine + 6, CX + 16, chinLine);
        g.stroke();

        if (m.opening() < 5) {
            outline(g, 4.5);
            g.beginPath();
            g.moveTo(CX - m.halfWidth(), corner);
            g.quadraticCurveTo(CX, MOUTH_Y + m.smile() + m.opening(), CX + m.halfWidth(), corner);
            g.stroke();
            return;
        }
        double top = MOUTH_Y - m.opening() * 0.25 - m.smile() * 0.5;
        g.setFill(c.mouth());
        mouthPath(g, m.halfWidth(), corner, top, bottom);
        g.fill();

        g.save();
        mouthPath(g, m.halfWidth(), corner, top, bottom);
        g.clip();
        if (m.tongueBack() > 0.05) {
            double tongue = m.opening() * 0.36 * m.tongueBack();
            g.setFill(c.tongue());
            g.fillOval(CX - m.halfWidth() * 0.72, bottom - tongue, m.halfWidth() * 1.44, tongue * 2.4);
            outline(g, 3);
            g.strokeOval(CX - m.halfWidth() * 0.72, bottom - tongue, m.halfWidth() * 1.44, tongue * 2.4);
        }
        if (m.upperTeeth() > 0.5) {
            // A band that follows the curve of the upper lip.
            double t = m.upperTeeth();
            double w = m.halfWidth();
            double lift = through(top, corner);
            g.setFill(c.teeth());
            outline(g, 3);
            g.beginPath();
            g.moveTo(CX - w - 4, corner + t);
            g.bezierCurveTo(CX - w * 0.6, lift + t, CX + w * 0.6, lift + t, CX + w + 4, corner + t);
            g.lineTo(CX + w + 4, top - 20);
            g.lineTo(CX - w - 4, top - 20);
            g.closePath();
            g.fill();
            g.stroke();
        }
        g.restore();
        outline(g, 4.5);
        mouthPath(g, m.halfWidth(), corner, top, bottom);
        g.stroke();

        if (m.lipTuck() > 0.05) {
            // Lower lip rides up over the opening and meets the teeth.
            double lip = 12 * m.lipTuck();
            g.setFill(c.skinLight());
            outline(g, 3);
            g.fillRoundRect(CX - m.halfWidth() * 0.7, bottom - lip * 0.8, m.halfWidth() * 1.4, lip, lip, lip);
            g.strokeRoundRect(CX - m.halfWidth() * 0.7, bottom - lip * 0.8, m.halfWidth() * 1.4, lip, lip, lip);
        }
        if (m.tongueOut() > 0.05) {
            double out = 18 * m.tongueOut();
            g.setFill(c.tongue());
            outline(g, 3);
            g.fillRoundRect(CX - 18, top + m.upperTeeth(), 36, out, 22, 22);
            g.strokeRoundRect(CX - 18, top + m.upperTeeth(), 36, out, 22, 22);
        }
    }

    /** A gently curved upper lip over a deep, rounded lower lip. */
    private static void mouthPath(GraphicsContext g, double halfWidth, double corner, double top, double bottom) {
        double upper = through(top, corner);
        double lower = through(bottom, corner);
        g.beginPath();
        g.moveTo(CX - halfWidth, corner);
        g.bezierCurveTo(CX - halfWidth * 0.6, upper, CX + halfWidth * 0.6, upper, CX + halfWidth, corner);
        g.bezierCurveTo(CX + halfWidth * 0.92, lower, CX - halfWidth * 0.92, lower, CX - halfWidth, corner);
        g.closePath();
    }

    /** Control-point height that makes a symmetric cubic curve pass through {@code middle} at its center. */
    private static double through(double middle, double ends) {
        return (middle - 0.25 * ends) / 0.75;
    }
}
