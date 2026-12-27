package com.javagrunt.avatar.ui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

import com.javagrunt.avatar.state.ArmPose;
import com.javagrunt.avatar.state.AvatarState;
import com.javagrunt.avatar.state.EmaFilter;
import com.javagrunt.avatar.state.Viseme;

/**
 * The anime look: hard-edged cel shadows, tapered lines, a square jaw,
 * heavy straight brows and narrow eyes. Face parts sit on an
 * imaginary cylinder, so they slide and narrow as the head turns. Breathing and a trailing body keep the
 * figure alive between expressions.
 */
final class AnimeRenderer implements AvatarRenderer {

    private static final double CX = 320;
    private static final double EYE_Y = 268;
    private static final double EYE_DX = 57;
    private static final double EYE_SCALE = 1.12;
    private static final double LENS_TOP = 26;
    private static final double NOSE_Y = 328;
    private static final double MOUTH_Y = 370;
    private static final double CHIN_Y = 424;
    private static final double NECK_Y = 432;
    /** Radius of the cylinder the face is wrapped around, and how strongly head turn rotates it. */
    private static final double FACE_RADIUS = 150;
    private static final double TURN = 0.45;
    /** A slightly small head on a wide frame makes the figure look tall and athletic without bulky muscle. */
    private static final double HEAD_SCALE = 0.87;
    /** Moves the figure up into the space the smaller head leaves. */
    private static final double LIFT = 44;
    private static final double FLOOR_Y = UNITS + LIFT;
    private static final double ZOOM = 0.95;
    private static final double ZOOM_ARMS_WIDE = 0.55;
    private static final double ZOOM_ALPHA = 0.12;
    /** Extra lean, in degrees, into a hand that holds up the head. */
    private static final double REST_LEAN = 6;
    private static final double SEAT_TRAVEL = 230;
    private static final double MOUTH_ALPHA = 0.5;
    private static final double TRAIL_ALPHA = 0.07;
    /** The character looks friendly even when the user's face is at rest. */
    private static final double RESTING_SMILE = 0.2;
    private static final double BREATHS_PER_SECOND = 0.24;

    private static final Color LINE = Color.web("#24130c");
    private static final Color SKIN = Color.web("#a87043");
    private static final Color SKIN_SHADE = Color.web("#7f4c30");
    private static final Color SKIN_LIGHT = Color.web("#c98f5c");
    private static final Color SHINE = Color.web("#ffe9cf", 0.75);
    private static final Color BROW = Color.web("#25140d");
    private static final Color EYE_WHITE = Color.web("#fffaf2");
    private static final Color EYE_SHADE = Color.web("#8d6f7c", 0.5);
    private static final Color IRIS_DARK = Color.web("#2a1208");
    private static final Color IRIS_MID = Color.web("#7a3d17");
    private static final Color MOUTH = Color.web("#6b1f22");
    private static final Color TONGUE = Color.web("#dd7068");
    private static final Color TEETH = Color.web("#fffaf2");
    private static final Color SHIRT = Color.web("#fbf5e6");
    private static final Color SHIRT_SHADE = Color.web("#cfc9cf");
    private static final Color FRAME = Color.web("#17131a");
    private static final Color LENS = Color.web("#dff1ff", 0.04);
    private static final Color GLARE = Color.web("#ffffff", 0.42);

    private MouthShape mouth = MouthShape.of(Viseme.CLOSED, 0);
    private double breath;
    private double trailYaw;
    private double trailRoll;
    private double zoom = ZOOM;
    private double restLean;
    private final AnimeArm leftArm = new AnimeArm(-1);
    private final AnimeArm rightArm = new AnimeArm(1);

    // Pose of the frame being drawn.
    private double yaw;
    private double pitch;
    private double roll;
    private double smile;
    private double chinX;
    private double chinY;

    @Override
    public void render(GraphicsContext g, AvatarState s, double size, double dt) {
        yaw = Art.limit(s.yawProperty().get(), 35);
        pitch = Art.limit(s.pitchProperty().get(), 25);
        roll = Art.limit(s.rollProperty().get(), 25);
        smile = RESTING_SMILE + (1 - RESTING_SMILE) * s.smileProperty().get();
        mouth = mouth.blend(MouthShape.of(s.visemeProperty().get(), s.mouthOpenProperty().get(),
                s.puckerProperty().get()), MOUTH_ALPHA, dt);
        chinX = CX + yaw * 0.55;
        chinY = CHIN_Y + pitch * 0.3 + mouth.opening() * 0.13;
        breath = (breath + dt * BREATHS_PER_SECOND) % 1;
        double follow = EmaFilter.timeCorrected(TRAIL_ALPHA, dt);
        trailYaw += (yaw - trailYaw) * follow;
        trailRoll += (roll - trailRoll) * follow;

        ArmPose left = s.leftArmProperty().get();
        ArmPose right = s.rightArmProperty().get();
        boolean wide = left == ArmPose.ARMS_WIDE || right == ArmPose.ARMS_WIDE;
        zoom += ((wide ? ZOOM_ARMS_WIDE : ZOOM) - zoom) * EmaFilter.timeCorrected(ZOOM_ALPHA, dt);
        boolean clasped = left == ArmPose.HEAD_REST && right == ArmPose.HEAD_REST;
        double lean = left == right ? 0 : left == ArmPose.HEAD_REST ? -REST_LEAN : right == ArmPose.HEAD_REST ? REST_LEAN : 0;
        restLean += (lean - restLean) * EmaFilter.timeCorrected(ZOOM_ALPHA, dt);
        roll = Art.limit(roll + restLean, 25);
        leftArm.update(left, clasped, this::onHead, dt);
        rightArm.update(right, clasped, this::onHead, dt);

        Art.backdrop(g, s, size);
        g.save();
        g.scale(size / UNITS, size / UNITS);
        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineJoin(StrokeLineJoin.ROUND);
        double near = zoom * Math.clamp(s.bodyScaleProperty().get(), 0.85, 1.2);
        g.translate(CX + Art.limit(s.bodyXProperty().get() * SEAT_TRAVEL, 60),
                UNITS + Art.limit(s.bodyYProperty().get() * SEAT_TRAVEL, 70));
        g.scale(near, near);
        g.translate(-CX, -FLOOR_Y);
        // The whole figure sways from the waist, slower than the head.
        g.translate(trailYaw * 0.35, 2.2 * Math.sin(breath * 2 * Math.PI));
        g.translate(CX, 700);
        g.rotate(trailRoll * 0.1);
        g.translate(-CX, -700);

        leftArm.upperArm(g);
        rightArm.upperArm(g);
        neck(g);
        shirt(g);
        forearms(g, true);
        if (AnimeArm.handsMeet(leftArm, rightArm)) {
            AnimeArm.claspedFingers(g, leftArm, rightArm);
        }
        g.save();
        g.translate(CX, NECK_Y);
        g.rotate(roll);
        g.scale(HEAD_SCALE, HEAD_SCALE);
        g.translate(-CX, -NECK_Y);
        ears(g);
        head(g);
        nose(g);
        mouth(g);
        eye(g, -1, s.leftEyeOpenProperty().get(), s.gazeXProperty().get(), s.gazeYProperty().get());
        eye(g, 1, s.rightEyeOpenProperty().get(), s.gazeXProperty().get(), s.gazeYProperty().get());
        if (s.glassesVisibleProperty().get()) {
            glasses(g);
        }
        // Drawn over the frames, as anime does, so expressions stay readable.
        brow(g, -1, s.leftBrowProperty().get());
        brow(g, 1, s.rightBrowProperty().get());
        g.restore();
        forearms(g, false);
        g.restore();
    }

    private void forearms(GraphicsContext g, boolean behindHead) {
        for (AnimeArm arm : new AnimeArm[] {leftArm, rightArm}) {
            if (arm.behindHead() == behindHead) {
                arm.forearm(g);
            }
        }
    }

    // ---- projection

    /** Where a point of the head drawing ends up on the body, for hands that touch the head. */
    private double[] onHead(double x, double y) {
        return Art.leaning(CX + (x + yaw * 0.6 - CX) * HEAD_SCALE, NECK_Y + (y + pitch * 0.6 - NECK_Y) * HEAD_SCALE,
                CX, NECK_Y, roll);
    }

    /** Screen x of a face point after head turn. */
    private double turnX(double x) {
        return CX + FACE_RADIUS * Math.sin(faceAngle(x));
    }

    /** How much a face part at x narrows after head turn. */
    private double turnScale(double x) {
        return Math.cos(faceAngle(x)) / Math.cos(Math.asin((x - CX) / FACE_RADIUS));
    }

    private double faceAngle(double x) {
        return Math.asin((x - CX) / FACE_RADIUS) + Math.toRadians(yaw * TURN);
    }

    private double tiltY(double depth) {
        return pitch * depth;
    }

    // ---- line work

    /** A stroke that is thickest in the middle and comes to a point at both ends. */
    private static void taper(GraphicsContext g, double x0, double y0, double cx, double cy, double x1, double y1,
                              double width) {
        double length = Math.max(1e-6, Math.hypot(x1 - x0, y1 - y0));
        double nx = -(y1 - y0) / length * width;
        double ny = (x1 - x0) / length * width;
        g.beginPath();
        g.moveTo(x0, y0);
        g.quadraticCurveTo(cx + nx, cy + ny, x1, y1);
        g.quadraticCurveTo(cx - nx, cy - ny, x0, y0);
        g.closePath();
        g.fill();
    }

    private static void line(GraphicsContext g, double width) {
        g.setStroke(LINE);
        g.setLineWidth(width);
    }

    // ---- body

    private void neck(GraphicsContext g) {
        g.setFill(SKIN);
        neckPath(g);
        g.fill();
        g.save();
        neckPath(g);
        g.clip();
        g.setFill(SKIN_SHADE); // hard shadow cast by the jaw, ending in a point
        double[] left = lean(200, 330);
        double[] right = lean(440, 330);
        double[] jaw = lean(410, 420);
        g.beginPath();
        g.moveTo(left[0], left[1]);
        g.lineTo(right[0], right[1]);
        g.lineTo(jaw[0], jaw[1]);
        g.quadraticCurveTo(370, 452, 332, 484);
        g.quadraticCurveTo(300, 456, 250, 488);
        g.lineTo(200, 520);
        g.closePath();
        g.fill();
        g.setFill(LINE);
        taper(g, 274, 456, 290, 482, 312, 498, 2); // neck muscles
        taper(g, 368, 454, 352, 480, 330, 498, 2);
        g.restore();
        neckPath(g);
        line(g, 3.6);
        g.stroke();
    }

    private double[] lean(double x, double y) {
        return Art.leaning(x, y, CX, NECK_Y, roll);
    }

    /** The top edge leans with the head and stays hidden behind the jaw. */
    private void neckPath(GraphicsContext g) {
        double[] topLeft = lean(256, 350);
        double[] topRight = lean(384, 350);
        double[] sideLeft = lean(252, 410);
        double[] sideRight = lean(388, 410);
        g.beginPath();
        g.moveTo(topLeft[0], topLeft[1]);
        g.bezierCurveTo(sideLeft[0], sideLeft[1], 248, 440, 196, 468);
        g.bezierCurveTo(250, 530, 390, 530, 444, 468);
        g.bezierCurveTo(392, 440, sideRight[0], sideRight[1], topRight[0], topRight[1]);
        g.closePath();
    }

    private void shirt(GraphicsContext g) {
        leftArm.sleeveOutline(g);
        rightArm.sleeveOutline(g);
        shirtPath(g);
        line(g, 3.8);
        g.stroke();
        g.setFill(SHIRT);
        shirtPath(g);
        g.fill();
        g.save();
        shirtPath(g);
        g.clip();
        g.setFill(SHIRT_SHADE);
        g.beginPath(); // shaded side of the torso
        g.moveTo(60, 800);
        g.lineTo(60, 560);
        g.lineTo(140, 540);
        g.bezierCurveTo(142, 610, 158, 650, 196, 668);
        g.bezierCurveTo(178, 700, 176, 740, 180, 800);
        g.closePath();
        g.fill();
        g.beginPath(); // shadow under the collar
        g.moveTo(206, 456);
        g.bezierCurveTo(254, 544, 386, 540, 436, 456);
        g.bezierCurveTo(388, 518, 256, 520, 206, 456);
        g.closePath();
        g.fill();
        fold(g, 172, 560, 196, 606, 186, 676, 12);
        fold(g, 474, 556, 446, 602, 456, 668, 10);
        g.restore();
        leftArm.sleeve(g);
        rightArm.sleeve(g);

        Duke.draw(g, CX, 604, 142);
        g.setFill(LINE);
        taper(g, 132, 508, 160, 556, 142, 640, 3); // where the sleeves meet the chest
        taper(g, 508, 508, 480, 556, 498, 640, 3);
        taper(g, 198, 466, CX, 566, 442, 466, 2.2); // collar rib
    }

    private static void fold(GraphicsContext g, double x0, double y0, double cx, double cy, double x1, double y1,
                             double width) {
        g.beginPath();
        g.moveTo(x0, y0);
        g.quadraticCurveTo(cx, cy, x1, y1);
        g.quadraticCurveTo(cx - width * 1.6, cy, x0, y0);
        g.closePath();
        g.fill();
    }

    /** Broad shoulders and a loose shirt that narrows a little toward the waist. */
    private static void shirtPath(GraphicsContext g) {
        g.beginPath();
        g.moveTo(216, 446);
        g.bezierCurveTo(182, 470, 136, 480, 92, 491);
        g.bezierCurveTo(70, 530, 100, 600, 126, 650);
        g.bezierCurveTo(136, 690, 138, 740, 138, 800);
        g.lineTo(502, 800);
        g.bezierCurveTo(502, 740, 504, 690, 514, 650);
        g.bezierCurveTo(540, 600, 570, 530, 548, 491);
        g.bezierCurveTo(504, 480, 458, 470, 424, 446);
        g.bezierCurveTo(388, 514, 252, 514, 216, 446);
        g.closePath();
    }

    // ---- head

    private void ears(GraphicsContext g) {
        for (double side : new double[] {-1, 1}) {
            g.save();
            // The ear on the far side slips behind the head as it turns away.
            g.translate(CX + side * 114 - yaw * 0.45, 280 - pitch * 0.35);
            g.scale(side, 1);
            g.setFill(side < 0 ? SKIN_SHADE : SKIN);
            g.beginPath();
            g.moveTo(-10, -26);
            g.bezierCurveTo(6, -44, 27, -34, 24, -8);
            g.bezierCurveTo(22, 12, 10, 34, -10, 34);
            g.closePath();
            g.fill();
            line(g, 3.6);
            g.stroke();
            g.setFill(side < 0 ? LINE : SKIN_SHADE);
            taper(g, 15, -22, -2, -14, 6, 10, 3.4);
            g.restore();
        }
    }

    private void headPath(GraphicsContext g) {
        g.beginPath();
        g.moveTo(CX, 84);
        g.bezierCurveTo(396, 84, 438, 138, 438, 216);
        g.bezierCurveTo(438, 262, 437, 296, 433, 326);
        g.bezierCurveTo(430, 352, 425, 368, 412, 384); // square corner of the jaw
        g.bezierCurveTo(396, 402, chinX + 58, chinY - 2, chinX + 32, chinY);
        g.lineTo(chinX - 32, chinY);
        g.bezierCurveTo(chinX - 58, chinY - 2, 244, 402, 228, 384);
        g.bezierCurveTo(215, 368, 210, 352, 207, 326);
        g.bezierCurveTo(203, 296, 202, 262, 202, 216);
        g.bezierCurveTo(202, 138, 244, 84, CX, 84);
        g.closePath();
    }

    private void head(GraphicsContext g) {
        g.setFill(SKIN);
        headPath(g);
        g.fill();
        g.save();
        headPath(g);
        g.clip();

        double t = yaw * 0.7; // the shadow edge follows the turn
        g.setFill(SKIN_SHADE);
        g.beginPath();
        g.moveTo(180, 70);
        g.lineTo(262, 78);
        g.bezierCurveTo(222 + t, 124, 216 + t, 190, 222 + t, 236);
        g.bezierCurveTo(216 + t, 270, 222 + t, 300, 246 + t, 322); // cheekbone
        g.bezierCurveTo(238 + t, 352, 256 + t, 388, 290 + t * 0.5, chinY - 12);
        g.quadraticCurveTo(352, chinY - 7, 410, 380);
        g.lineTo(420, 440);
        g.lineTo(180, 440);
        g.closePath();
        g.fill();

        g.setFill(SKIN_LIGHT); // rim light on the lit side
        g.beginPath();
        g.moveTo(386, 98);
        g.bezierCurveTo(440, 140, 446, 230, 432, 306);
        g.bezierCurveTo(434, 230, 428, 150, 386, 98);
        g.closePath();
        g.fill();

        g.setFill(SHINE); // glossy scalp highlight, split the way anime hair shine is
        double sx = yaw * 0.5;
        double sy = pitch * 0.5;
        shine(g, 338 + sx, 118 + sy, 384 + sx, 136 + sy, 404 + sx, 176 + sy, 9);
        shine(g, 407 + sx, 188 + sy, 411 + sx, 197 + sy, 412 + sx, 208 + sy, 5);

        if (smile > RESTING_SMILE + 0.05) {
            smileLines(g);
        }
        g.restore();
        headPath(g);
        line(g, 3.8);
        g.stroke();
    }

    private static void shine(GraphicsContext g, double x0, double y0, double cx, double cy, double x1, double y1,
                              double width) {
        taper(g, x0, y0, cx, cy, x1, y1, width);
    }

    /** Creases beside the mouth that deepen with a smile. */
    private void smileLines(GraphicsContext g) {
        // Never use setGlobalAlpha inside a clip: JavaFX then fades everything drawn in it.
        g.setFill(SKIN_SHADE.deriveColor(0, 1, 1, Math.min(1, (smile - RESTING_SMILE) * 2)));
        double y = tiltY(0.8);
        for (double side : new double[] {-1, 1}) {
            taper(g, turnX(CX + side * 32), 328 + y, turnX(CX + side * 56), 344 + y,
                    turnX(CX + side * 54), 372 + y, 3);
        }
    }

    private void nose(GraphicsContext g) {
        double x = turnX(CX) + yaw * 0.28; // the tip sticks out further than the face
        double y = NOSE_Y + tiltY(0.95);
        double bridge = turnX(CX);
        g.setFill(SKIN_SHADE);
        g.beginPath(); // the shaded side of a straight, strong bridge
        g.moveTo(bridge - 13, y - 58);
        g.quadraticCurveTo(bridge - 7, y - 34, x - 9, y - 12);
        g.lineTo(x - 20, y - 3);
        g.quadraticCurveTo(bridge - 15, y - 30, bridge - 13, y - 58);
        g.closePath();
        g.fill();
        g.beginPath();
        g.moveTo(x - 21, y - 1);
        g.quadraticCurveTo(x, y + 5, x + 20, y - 2);
        g.lineTo(x + 8, y + 11);
        g.lineTo(x - 9, y + 11);
        g.closePath();
        g.fill();
        g.setFill(SKIN_LIGHT);
        taper(g, bridge + 3, y - 46, bridge + 5, y - 28, x + 4, y - 9, 3);
        g.setFill(LINE);
        taper(g, x - 22, y - 12, x - 30, y + 3, x - 14, y + 4, 3);
        taper(g, x + 22, y - 12, x + 30, y + 3, x + 14, y + 4, 3);
        taper(g, x - 10, y + 5, x, y + 10, x + 10, y + 4, 2.4);
    }

    // ---- eyes

    /**
     * Drawn in local coordinates with positive x toward the outer corner.
     *
     * @param side -1 for screen left, 1 for screen right
     */
    private void eye(GraphicsContext g, double side, double openness, double gazeX, double gazeY) {
        double open = Math.clamp(openness, 0.0, 1.0);
        double lower = open * (1 - 0.4 * smile); // cheeks push the lower lid up
        double shut = 1 - open;
        double happy = shut * smile; // eyes closed in a smile curve upward
        double innerY = 4;
        double outerY = -2 + 5 * shut;
        double upInner = innerY - 24 * open + 9 * shut - 24 * happy;
        double upOuter = innerY - 22 * open + 9 * shut - 24 * happy;

        g.save();
        g.translate(turnX(CX + side * EYE_DX), EYE_Y + tiltY(0.75));
        g.scale(EYE_SCALE * side * turnScale(CX + side * EYE_DX), EYE_SCALE);

        if (open > 0.08) {
            g.save();
            g.beginPath();
            g.moveTo(-27, innerY);
            g.bezierCurveTo(-18, upInner, 14, upOuter, 28, outerY);
            g.bezierCurveTo(20, 6 + 9 * lower, -10, 8 + 9 * lower, -27, innerY);
            g.closePath();
            g.clip();
            g.setFill(EYE_WHITE);
            g.fillRect(-40, -50, 80, 100);
            iris(g, side, gazeX * 11, gazeY * 5 - 3);
            g.setFill(EYE_SHADE); // shadow of the lid on the eyeball
            g.beginPath();
            g.moveTo(-34, innerY);
            g.bezierCurveTo(-18, upInner, 14, upOuter, 34, outerY);
            g.lineTo(30, outerY + 4);
            g.bezierCurveTo(14, upOuter + 7, -16, upInner + 7, -34, innerY + 4);
            g.closePath();
            g.fill();
            g.restore();

            g.setFill(SKIN_SHADE); // a plain lower lid and a low crease, without lashes
            taper(g, 26, outerY + 3, 14, 9 + 9 * lower, -14, 7 + 6 * lower, 1.8);
            taper(g, -24, upInner * 0.7 - 1, 4, upOuter - 5, 30, outerY - 8, 2);
        }

        g.setFill(LINE); // upper lid: an even, nearly straight line that stops at the corner
        g.beginPath();
        g.moveTo(-29, innerY + 1);
        g.bezierCurveTo(-19, upInner - 4, 14, upOuter - 5, 30, outerY - 1);
        g.lineTo(28, outerY + 2);
        g.bezierCurveTo(14, upOuter + 2, -17, upInner + 2, -29, innerY + 1);
        g.closePath();
        g.fill();
        g.restore();
    }

    private static void iris(GraphicsContext g, double side, double lookX, double lookY) {
        double x = lookX * side; // the eye is mirrored, gaze is not
        g.setFill(LINE);
        g.fillOval(x - 12.5, lookY - 13.5, 25, 27);
        g.setFill(new LinearGradient(0, lookY - 12, 0, lookY + 12, false, CycleMethod.NO_CYCLE,
                new Stop(0, IRIS_DARK), new Stop(1, IRIS_MID)));
        g.fillOval(x - 10.5, lookY - 11.5, 21, 23);
        g.setFill(IRIS_DARK);
        g.fillOval(x - 5.5, lookY - 6, 11, 12);
        // Light comes from the upper right for both eyes, so undo the mirroring.
        g.setFill(Color.WHITE);
        g.fillOval(x + side * 4.5 - 3, lookY - 7, 6, 6);
    }

    private void brow(GraphicsContext g, double side, double raise) {
        double r = Math.clamp(raise, -1.0, 1.0);
        double frown = Math.max(0, -r);
        g.save();
        g.translate(turnX(CX + side * EYE_DX), EYE_Y - 41 - 13 * r + tiltY(0.6));
        g.scale(side * turnScale(CX + side * EYE_DX), 1);
        g.setFill(BROW);
        g.beginPath(); // thick and nearly straight, with the bend close to the outer end
        g.moveTo(-35, -4 + 9 * frown);
        g.lineTo(18, -12 + 2 * frown);
        g.lineTo(42, 0);
        g.lineTo(40, 4);
        g.lineTo(17, 0 + 2 * frown);
        g.lineTo(-34, 9 + 9 * frown);
        g.closePath();
        g.fill();
        g.restore();
    }

    private void glasses(GraphicsContext g) {
        double y = EYE_Y + 2 + tiltY(0.8);
        g.setStroke(FRAME);
        for (double side : new double[] {-1, 1}) {
            double x = turnX(CX + side * EYE_DX);
            double w = 45 * turnScale(CX + side * EYE_DX);
            g.setLineWidth(5);
            g.strokeLine(x + side * w, y - 20, CX + side * 113 - yaw * 0.4, y - 14 - pitch * 0.9);

            lens(g, x, y, w);
            g.setFill(LENS);
            g.fill();
            g.save();
            lens(g, x, y, w);
            g.clip();
            g.setFill(GLARE); // two hard diagonal streaks in the upper right corner
            streak(g, x + w * 0.62, y, 9);
            streak(g, x + w * 0.92, y, 4);
            g.restore();
            lens(g, x, y, w);
            g.setLineWidth(4.6);
            g.stroke();
            g.setLineWidth(8);
            g.strokeLine(x - w + 3, y - LENS_TOP, x + w - 3, y - LENS_TOP);
        }
        double left = turnX(CX - EYE_DX) + 45 * turnScale(CX - EYE_DX);
        double right = turnX(CX + EYE_DX) - 45 * turnScale(CX + EYE_DX);
        g.setLineWidth(5);
        g.beginPath();
        g.moveTo(left, y - 16);
        g.quadraticCurveTo((left + right) / 2, y - 25, right, y - 16);
        g.stroke();
    }

    private static void streak(GraphicsContext g, double x, double y, double width) {
        g.beginPath();
        g.moveTo(x, y - 34);
        g.lineTo(x + width, y - 34);
        g.lineTo(x + width - 26, y + 6);
        g.lineTo(x - 26, y + 6);
        g.closePath();
        g.fill();
    }

    private static void lens(GraphicsContext g, double x, double y, double w) {
        g.beginPath();
        g.moveTo(x - w, y - LENS_TOP);
        g.lineTo(x + w, y - LENS_TOP);
        g.lineTo(x + w * 0.95, y + 18);
        g.quadraticCurveTo(x + w * 0.92, y + 27, x + w * 0.74, y + 27);
        g.lineTo(x - w * 0.74, y + 27);
        g.quadraticCurveTo(x - w * 0.92, y + 27, x - w * 0.95, y + 18);
        g.closePath();
    }

    // ---- mouth

    private void mouth(GraphicsContext g) {
        MouthShape m = mouth;
        double w = m.halfWidth() * (0.86 + 0.2 * smile) * turnScale(CX);
        double x = turnX(CX) + yaw * 0.08;
        double y = MOUTH_Y + tiltY(0.8);
        double p = m.pucker();
        double corner = y - m.smile() * 0.35 - 7 * smile * (1 - p) + m.opening() * 0.28 * p;
        if (p > 0.03) {
            puckerCreases(g, x, y, w, m.opening(), p);
        }

        g.setFill(SKIN_SHADE); // lower lip shadow
        double under = y + m.opening() * 0.75 + 12;
        taper(g, x - 13, under, x, under + 5, x + 13, under, 3);

        if (m.opening() < 5) {
            g.setFill(LINE);
            double dip = y + 3 * (1 - p) + 7 * smile * (1 - p) + m.opening();
            taper(g, x - w, corner, x, dip, x + w, corner, 3.4 + 2.6 * p);
            if (p > 0.3) {
                return;
            }
            taper(g, x - w - 3, corner - 3, x - w - 1, corner + 2, x - w + 5, corner + 3, 1.6);
            taper(g, x + w + 3, corner - 3, x + w + 1, corner + 2, x + w - 5, corner + 3, 1.6);
            return;
        }
        double top = y - m.opening() * 0.22 - 2;
        double bottom = y + m.opening() * 0.78;
        mouthPath(g, x, w, corner, top, bottom, p);
        g.setFill(MOUTH);
        g.fill();
        g.save();
        mouthPath(g, x, w, corner, top, bottom, p);
        g.clip();
        double tongue = Math.max(m.tongueBack() * m.opening() * 0.4, 0);
        g.setFill(TONGUE);
        g.fillOval(x - w * 0.7, bottom - tongue, w * 1.4, tongue * 2.4);
        if (m.upperTeeth() > 0.5) {
            g.setFill(TEETH);
            g.beginPath();
            g.moveTo(x - w, top - 20);
            g.lineTo(x + w, top - 20);
            g.lineTo(x + w * 0.86, corner + m.upperTeeth() * 0.8);
            g.quadraticCurveTo(x, top + m.upperTeeth() * 1.3, x - w * 0.86, corner + m.upperTeeth() * 0.8);
            g.closePath();
            g.fill();
        }
        if (m.tongueOut() > 0.05) {
            g.setFill(TONGUE);
            double out = 15 * m.tongueOut();
            g.fillRoundRect(x - 14, top + m.upperTeeth() * 0.8, 28, out, 18, 18);
        }
        if (m.lipTuck() > 0.05) {
            g.setFill(SKIN); // the lower lip rides up to the teeth
            double lip = 10 * m.lipTuck();
            g.fillOval(x - w, bottom - lip, w * 2, lip * 2.4);
            g.setFill(LINE);
            taper(g, x - w * 0.8, bottom - lip * 0.5, x, bottom - lip * 1.5, x + w * 0.8, bottom - lip * 0.5, 1.6);
        }
        g.restore();
        mouthPath(g, x, w, corner, top, bottom, p);
        line(g, 3.2);
        g.stroke();
    }

    /** Skin creases that show the lips pushing forward. Lips have no color or outline, which looks like lipstick. */
    private static void puckerCreases(GraphicsContext g, double x, double y, double w, double opening, double p) {
        double middle = y + opening * 0.28;
        double reach = 8 + opening * 0.25;
        g.setFill(SKIN_SHADE.deriveColor(0, 1, 1, p));
        for (double side : new double[] {-1, 1}) {
            double from = x + side * (w + 8);
            taper(g, from, middle - reach, from + side * 6, middle, from, middle + reach, 3);
        }
        double above = y - opening * 0.22 - 10;
        taper(g, x - 6, above, x, above + 4, x + 6, above, 2.4);
    }

    private static void mouthPath(GraphicsContext g, double x, double w, double corner, double top, double bottom,
                                  double round) {
        double upper = (top - 0.25 * corner) / 0.75;
        double lower = (bottom - 0.25 * corner) / 0.75;
        g.beginPath();
        g.moveTo(x - w, corner);
        double wide = w * (0.5 + 0.5 * round); // at full width both curves make an ellipse
        double low = w * (0.8 + 0.2 * round);
        g.bezierCurveTo(x - wide, upper, x + wide, upper, x + w, corner);
        g.bezierCurveTo(x + low, lower, x - low, lower, x - w, corner);
        g.closePath();
    }
}
