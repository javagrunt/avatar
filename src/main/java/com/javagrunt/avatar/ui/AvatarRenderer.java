package com.javagrunt.avatar.ui;

import java.util.List;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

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
    private static final double HEAD_TOP = 150;
    private static final double HEAD_WIDTH = 290;
    private static final double HEAD_HEIGHT = 330;
    private static final double EAR_Y = 325;
    private static final double EYE_Y = 305;
    private static final double EYE_DX = 62;
    private static final double MOUTH_Y = 408;
    private static final double NECK_Y = 480;
    private static final double MOUTH_ALPHA = 0.45;

    @FunctionalInterface
    private interface Layer {
        void draw(GraphicsContext g, AvatarState s);
    }

    private final AvatarPalette c;
    /** Z-order, back to front. */
    private final List<Layer> headLayers = List.of(
            this::headphonesBand,
            this::baseHead,
            this::earGear,
            this::eyesAndBrows,
            this::glasses,
            this::mouth,
            this::hat);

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
        body(g);
        g.translate(CX, NECK_Y);
        g.rotate(clampDegrees(s.rollProperty().get(), 25));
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

    private void body(GraphicsContext g) {
        outline(g, 7);
        g.setFill(c.headShade());
        g.fillRoundRect(CX - 42, 450, 84, 100, 30, 30);
        g.strokeRoundRect(CX - 42, 450, 84, 100, 30, 30);
        g.setFill(c.shirt());
        g.beginPath();
        g.moveTo(120, 650);
        g.bezierCurveTo(125, 560, 190, 530, 262, 522);
        g.quadraticCurveTo(CX, 566, 378, 522);
        g.bezierCurveTo(450, 530, 515, 560, 520, 650);
        g.closePath();
        g.fill();
        g.stroke();
        g.setStroke(c.shirtShade());
        g.setLineWidth(9);
        g.beginPath();
        g.moveTo(254, 536);
        g.quadraticCurveTo(CX, 584, 386, 536);
        g.stroke();
        g.setFill(c.teeth());
        g.setFont(Font.font("Monospaced", FontWeight.BOLD, 40));
        g.setTextAlign(TextAlignment.CENTER);
        g.fillText("{ }", CX, 620);
    }

    private void headphonesBand(GraphicsContext g, AvatarState s) {
        if (!s.headphonesVisibleProperty().get()) {
            return;
        }
        parallax(g, s, -0.15);
        strokeBand(g, c.outline(), 36);
        strokeBand(g, c.gear(), 23);
        strokeBand(g, c.gearAccent(), 5);
    }

    private void strokeBand(GraphicsContext g, Color color, double width) {
        g.setStroke(color);
        g.setLineWidth(width);
        g.strokeArc(CX - 160, 118, 320, 400, 0, 180, ArcType.OPEN);
    }

    private void baseHead(GraphicsContext g, AvatarState s) {
        double left = CX - HEAD_WIDTH / 2;
        outline(g, 7);
        g.setFill(c.headShade());
        for (double x : new double[] {left - 20, left + HEAD_WIDTH - 20}) {
            g.fillRoundRect(x, EAR_Y - 38, 40, 76, 30, 30);
            g.strokeRoundRect(x, EAR_Y - 38, 40, 76, 30, 30);
        }
        g.setFill(c.head());
        g.fillRoundRect(left, HEAD_TOP, HEAD_WIDTH, HEAD_HEIGHT, 220, 220);
        g.strokeRoundRect(left, HEAD_TOP, HEAD_WIDTH, HEAD_HEIGHT, 220, 220);
        parallax(g, s, 0.45);
        g.setFill(c.face());
        g.fillRoundRect(CX - 118, 222, 236, 236, 170, 170);
        g.setFill(c.cheek());
        g.fillOval(CX - 106, 350, 44, 28);
        g.fillOval(CX + 62, 350, 44, 28);
    }

    /** Earbuds or headphone cups. AvatarState guarantees that both are never visible together. */
    private void earGear(GraphicsContext g, AvatarState s) {
        double leftEar = CX - HEAD_WIDTH / 2 - 6;
        double rightEar = CX + HEAD_WIDTH / 2 + 6;
        parallax(g, s, -0.15);
        outline(g, 7);
        if (s.headphonesVisibleProperty().get()) {
            for (double x : new double[] {leftEar, rightEar}) {
                g.setFill(c.gear());
                g.fillRoundRect(x - 31, EAR_Y - 58, 62, 116, 50, 50);
                g.strokeRoundRect(x - 31, EAR_Y - 58, 62, 116, 50, 50);
                g.setFill(c.gearAccent());
                g.fillRoundRect(x - 10, EAR_Y - 30, 20, 60, 20, 20);
            }
        } else if (s.earbudsVisibleProperty().get()) {
            outline(g, 5);
            g.setFill(c.teeth());
            for (double x : new double[] {leftEar, rightEar}) {
                g.fillRoundRect(x - 7, EAR_Y, 14, 52, 14, 14);
                g.strokeRoundRect(x - 7, EAR_Y, 14, 52, 14, 14);
                g.fillOval(x - 15, EAR_Y - 16, 30, 30);
                g.strokeOval(x - 15, EAR_Y - 16, 30, 30);
            }
        }
    }

    private void eyesAndBrows(GraphicsContext g, AvatarState s) {
        parallax(g, s, 0.75);
        double lookX = clampDegrees(s.yawProperty().get(), 25) * 0.35;
        double lookY = clampDegrees(s.pitchProperty().get(), 20) * 0.35;
        eye(g, CX - EYE_DX, s.leftEyeOpenProperty().get(), lookX, lookY);
        eye(g, CX + EYE_DX, s.rightEyeOpenProperty().get(), lookX, lookY);
        brow(g, CX - EYE_DX, s.leftBrowProperty().get(), -1);
        brow(g, CX + EYE_DX, s.rightBrowProperty().get(), 1);
    }

    private void eye(GraphicsContext g, double x, double open, double lookX, double lookY) {
        double halfWidth = 29;
        double halfHeight = 36 * Math.clamp(open, 0.0, 1.0);
        outline(g, 6);
        if (halfHeight < 5) {
            g.strokeArc(x - halfWidth, EYE_Y - 12, halfWidth * 2, 24, 180, 180, ArcType.OPEN);
            return;
        }
        g.setFill(Color.WHITE);
        g.fillOval(x - halfWidth, EYE_Y - halfHeight, halfWidth * 2, halfHeight * 2);
        g.save();
        g.beginPath();
        g.arc(x, EYE_Y, halfWidth, halfHeight, 0, 360);
        g.closePath();
        g.clip();
        g.setFill(c.iris());
        g.fillOval(x + lookX - 19, EYE_Y + lookY - 21, 38, 42);
        g.setFill(c.outline());
        g.fillOval(x + lookX - 11, EYE_Y + lookY - 12, 22, 24);
        g.setFill(Color.WHITE);
        g.fillOval(x + lookX - 11, EYE_Y + lookY - 15, 12, 12);
        g.restore();
        g.strokeOval(x - halfWidth, EYE_Y - halfHeight, halfWidth * 2, halfHeight * 2);
    }

    /** @param side -1 for screen left, 1 for screen right; a lowered brow tilts its inner end down */
    private void brow(GraphicsContext g, double x, double raise, double side) {
        double y = EYE_Y - 54 - 18 * Math.clamp(raise, -1.0, 1.0);
        double frown = 12 * Math.max(0, -raise);
        outline(g, 11);
        g.beginPath();
        g.moveTo(x + side * 28, y + 4);
        g.quadraticCurveTo(x, y - 10, x - side * 26, y + 2 + frown);
        g.stroke();
    }

    private void glasses(GraphicsContext g, AvatarState s) {
        if (!s.glassesVisibleProperty().get()) {
            return;
        }
        parallax(g, s, 0.95);
        double w = 98;
        double h = 88;
        double top = EYE_Y - h / 2 + 2;
        outline(g, 9);
        g.strokeLine(CX - EYE_DX - w / 2, EYE_Y - 8, CX - 142, EYE_Y - 14);
        g.strokeLine(CX + EYE_DX + w / 2, EYE_Y - 8, CX + 142, EYE_Y - 14);
        g.strokeArc(CX - 15, EYE_Y - 14, 30, 24, 0, 180, ArcType.OPEN);
        for (double x : new double[] {CX - EYE_DX, CX + EYE_DX}) {
            g.setFill(c.lens());
            g.fillRoundRect(x - w / 2, top, w, h, 46, 46);
            g.setStroke(Color.web("#ffffff", 0.7));
            g.setLineWidth(5);
            g.strokeLine(x + 18, top + 16, x + 32, top + 30);
            outline(g, 9);
            g.strokeRoundRect(x - w / 2, top, w, h, 46, 46);
        }
    }

    private void mouth(GraphicsContext g, AvatarState s) {
        parallax(g, s, 0.7);
        MouthShape m = mouth;
        double corner = MOUTH_Y - m.smile();
        outline(g, 6);
        if (m.opening() < 5) {
            g.beginPath();
            g.moveTo(CX - m.halfWidth(), corner);
            g.quadraticCurveTo(CX, MOUTH_Y + m.smile() + m.opening(), CX + m.halfWidth(), corner);
            g.stroke();
            return;
        }
        double top = MOUTH_Y - m.opening() / 2;
        double bottom = MOUTH_Y + m.opening() / 2;
        g.setFill(c.mouth());
        mouthPath(g, m.halfWidth(), corner, top, bottom);
        g.fill();

        g.save();
        mouthPath(g, m.halfWidth(), corner, top, bottom);
        g.clip();
        if (m.tongueBack() > 0.05) {
            double tongue = m.opening() * 0.42 * m.tongueBack();
            g.setFill(c.tongue());
            g.fillOval(CX - m.halfWidth() * 0.65, bottom - tongue, m.halfWidth() * 1.3, tongue * 2.2);
        }
        g.setFill(c.teeth());
        g.fillRect(CX - m.halfWidth(), top - 8, m.halfWidth() * 2, m.upperTeeth() + 8);
        g.restore();
        mouthPath(g, m.halfWidth(), corner, top, bottom);
        g.stroke();

        if (m.lipTuck() > 0.05) {
            // Lower lip rides up over the opening and meets the teeth.
            double lip = 13 * m.lipTuck();
            g.setFill(c.tongue());
            g.fillRoundRect(CX - m.halfWidth() * 0.72, bottom - lip * 0.7, m.halfWidth() * 1.44, lip, lip, lip);
            outline(g, 4);
            g.strokeRoundRect(CX - m.halfWidth() * 0.72, bottom - lip * 0.7, m.halfWidth() * 1.44, lip, lip, lip);
        }
        if (m.tongueOut() > 0.05) {
            double out = 24 * m.tongueOut();
            g.setFill(c.tongue());
            g.fillRoundRect(CX - 21, top + m.upperTeeth(), 42, out, 26, 26);
            outline(g, 4);
            g.strokeRoundRect(CX - 21, top + m.upperTeeth(), 42, out, 26, 26);
        }
    }

    private static void mouthPath(GraphicsContext g, double halfWidth, double corner, double top, double bottom) {
        double pull = halfWidth * 0.75;
        g.beginPath();
        g.moveTo(CX - halfWidth, corner);
        g.bezierCurveTo(CX - pull, top - 3, CX + pull, top - 3, CX + halfWidth, corner);
        g.bezierCurveTo(CX + pull, bottom + 8, CX - pull, bottom + 8, CX - halfWidth, corner);
        g.closePath();
    }

    private void hat(GraphicsContext g, AvatarState s) {
        if (!s.hatVisibleProperty().get()) {
            return;
        }
        parallax(g, s, 0.2);
        outline(g, 7);
        g.setFill(c.hat());
        g.beginPath();
        g.moveTo(CX - 142, 226);
        g.bezierCurveTo(CX - 150, 60, CX + 150, 60, CX + 142, 226);
        g.closePath();
        g.fill();
        g.stroke();
        g.setFill(c.hatBand());
        g.fillOval(CX - 13, 88, 26, 18);
        g.strokeOval(CX - 13, 88, 26, 18);
        // Folded beanie cuff
        g.fillRoundRect(CX - 154, 188, 308, 50, 34, 34);
        g.strokeRoundRect(CX - 154, 188, 308, 50, 34, 34);
    }
}
