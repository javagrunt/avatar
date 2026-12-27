package com.javagrunt.avatar.ui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import com.javagrunt.avatar.state.ArmPose;
import com.javagrunt.avatar.state.EmaFilter;

/**
 * One arm of the anime figure. Limbs are chains of tapered capsules. Every outline of a part is drawn
 * before any fill, which merges the capsules into one shape.
 */
final class AnimeArm {

    private static final double MOVE_ALPHA = 0.16;
    private static final double OUTLINE = 3.6;
    private static final double CX = AvatarRenderer.UNITS / 2;

    private static final Color LINE = Color.web("#24130c");
    private static final Color SKIN = Color.web("#a87043");
    private static final Color SKIN_SHADE = Color.web("#7f4c30");
    private static final Color SHIRT = Color.web("#fbf5e6");
    private static final Color SHIRT_SHADE = Color.web("#cfc9cf");

    /** Maps a point in head drawing coordinates to where the leaning, turning head puts it. */
    interface HeadAnchor {
        double[] at(double x, double y);
    }

    /** A circle at the end of a capsule. */
    private record Joint(double x, double y, double r) {
        Joint shifted(double dx, double dy, double scale) {
            return new Joint(x + dx, y + dy, r * scale);
        }
    }

    private final double side;
    private final Joint shoulder;
    private ArmPose shape = ArmPose.DOWN;
    private boolean clasped;
    private double clock;
    private double[] elbow;
    private double[] wrist;
    /** Direction the hand points, as a unit vector. */
    private double[] aim;

    /** @param side -1 for the arm on screen left, 1 for screen right */
    AnimeArm(double side) {
        this.side = side;
        this.shoulder = new Joint(CX + side * 230, 544, 53);
        double[][] rest = target(ArmPose.DOWN, null);
        elbow = rest[0];
        wrist = rest[1];
        aim = rest[2];
    }

    /** @param clasped both hands hold up the head, so they meet under the chin */
    void update(ArmPose pose, boolean clasped, HeadAnchor head, double dt) {
        clock += dt;
        if (pose != ArmPose.DOWN) {
            shape = pose; // on the way down the hand keeps its last shape
        }
        this.clasped = pose == ArmPose.DOWN ? this.clasped : clasped;
        double[][] to = pose == ArmPose.HEAD_REST && clasped ? clasp(head) : target(pose, head);
        double a = EmaFilter.timeCorrected(MOVE_ALPHA, dt);
        elbow = mix(elbow, to[0], a);
        wrist = mix(wrist, to[1], a);
        aim = mix(aim, to[2], a);
    }

    private static double[] mix(double[] from, double[] to, double a) {
        return new double[] {from[0] + (to[0] - from[0]) * a, from[1] + (to[1] - from[1]) * a};
    }

    /** Elbow, wrist and hand direction for a pose. */
    private double[][] target(ArmPose pose, HeadAnchor head) {
        return switch (pose) {
            case DOWN -> new double[][] {at(246, 772), at(222, 990), {0, 1}};
            case HEAD_SCRATCH -> {
                // Rubbing the back of the head: the wrist slides, the elbow follows a little.
                double rub = Math.sin(clock * 2 * Math.PI * 2.4);
                double[] hand = head.at(CX + side * 84, 214 + 9 * rub);
                yield new double[][] {at(292, 372 + 4 * rub), {hand[0] + side * 44, hand[1] + 8}, {-side, -0.3}};
            }
            case ADJUST_GLASSES -> reach(at(262, 660), head.at(CX + side * 138, 276), side * -0.42, -0.91, 142);
            case HEAD_REST -> reach(at(196, 800), head.at(CX + side * 74, 392), side * -0.2, -0.98, 58);
            case THUMBS_UP -> new double[][] {at(276, 690), at(236, 520), {0, -1}};
            case ARMS_WIDE -> new double[][] {at(366, 520), at(448, 392), {side * 0.55, -0.83}};
        };
    }

    private double[][] clasp(HeadAnchor head) {
        double[] chin = head.at(CX, 424);
        return new double[][] {at(204, 772), {chin[0] + side * 48, chin[1] + 58}, {side * -0.72, -0.7}};
    }

    private double[] at(double out, double y) {
        return new double[] {CX + side * out, y};
    }

    /** Places the wrist so that a hand of the given length touches the contact point. */
    private static double[][] reach(double[] elbow, double[] contact, double dx, double dy, double length) {
        return new double[][] {elbow, {contact[0] - dx * length, contact[1] - dy * length}, {dx, dy}};
    }

    // ---- upper arm, drawn with the torso

    void upperArm(GraphicsContext g) {
        Joint end = new Joint(elbow[0], elbow[1], 36);
        Joint biceps = between(shoulder, end, 0.5, 44);
        limb(g, SKIN, SKIN_SHADE, shoulder, biceps, end);
    }

    void sleeveOutline(GraphicsContext g) {
        fill(g, LINE, OUTLINE / 2, sleeve());
    }

    void sleeve(GraphicsContext g) {
        Joint[] sleeve = sleeve();
        fill(g, SHIRT, -OUTLINE / 2, sleeve);
        if (side < 0) { // the light comes from the right
            g.save();
            path(g, sleeve[0], sleeve[1]);
            g.clip();
            fill(g, SHIRT_SHADE, -OUTLINE / 2, sleeve);
            fill(g, SHIRT, 0, sleeve[0].shifted(34, -14, 0.92), sleeve[1].shifted(30, -6, 0.86));
            g.restore();
        }
        double[] along = direction(sleeve[0], sleeve[1]);
        double nx = -along[1];
        double ny = along[0];
        Joint hem = sleeve[1];
        g.setStroke(LINE);
        g.setLineWidth(OUTLINE * 0.6);
        double inset = hem.r - 3;
        double back = hem.r * 0.42;
        g.beginPath(); // stitched hem, parallel to the opening
        g.moveTo(hem.x + nx * inset + along[0] * back * 0.4, hem.y + ny * inset + along[1] * back * 0.4);
        g.quadraticCurveTo(hem.x + along[0] * back * 1.7, hem.y + along[1] * back * 1.7,
                hem.x - nx * inset + along[0] * back * 0.4, hem.y - ny * inset + along[1] * back * 0.4);
        g.stroke();
    }

    /** A snug short sleeve that ends halfway down the upper arm. */
    private Joint[] sleeve() {
        Joint end = new Joint(elbow[0], elbow[1], 36);
        return new Joint[] {shoulder.shifted(0, 0, 1.03), between(shoulder, end, 0.46, 53)};
    }

    // ---- forearm and hand

    /** Hands that support or reach behind the head are drawn before it, so the head overlaps them. */
    boolean behindHead() {
        return shape == ArmPose.HEAD_SCRATCH || shape == ArmPose.HEAD_REST;
    }

    void forearm(GraphicsContext g) {
        Joint start = new Joint(elbow[0], elbow[1], 36);
        Joint end = new Joint(wrist[0], wrist[1], 26);
        Joint muscle = between(start, end, 0.3, 38);
        limb(g, SKIN, SKIN_SHADE, start, muscle, end);
        hand(g);
    }

    private void hand(GraphicsContext g) {
        double nudge = shape == ArmPose.ADJUST_GLASSES ? 2.5 * Math.sin(clock * 2 * Math.PI * 1.1) : 0;
        switch (shape) {
            case HEAD_SCRATCH -> merged(g, palm(), new Joint[0][]); // the fingers are out of sight
            case ADJUST_GLASSES -> {
                merged(g, palm(), new Joint[][] {
                        {p(66, 24, 13), p(104, 30, 12), p(142 + nudge, 22, 9.5)},
                        {p(26, 28, 15), p(66, 56, 13), p(106 + nudge, 50, 10)}});
                for (int i = 0; i < 3; i++) { // the other fingers are folded
                    single(g, p(70 - i * 5, 2 - i * 17, 14), p(94 - i * 7, 2 - i * 17, 13));
                }
            }
            case HEAD_REST -> {
                // The back of a relaxed fist. The knuckles are under the jaw.
                merged(g, new Joint[] {p(-4, 0, 26), p(30, 0, 36), p(60, 0, 38)}, new Joint[0][]);
                if (!clasped) {
                    creases(g, 26, 50, -19, 0, 19);
                }
            }
            case THUMBS_UP -> {
                merged(g, new Joint[] {p(4, 0, 26), p(36, 6, 40), p(58, 6, 36)},
                        new Joint[][] {{p(62, 26, 20), p(102, 24, 16), p(134, 32, 14)}});
                for (int i = 0; i < 4; i++) { // fingers wrapped around, stacked top to bottom
                    double b = i == 0 || i == 3 ? 24 : 27;
                    single(g, p(74 - i * 20, -30, 12.5), p(74 - i * 20, b - 14, 12.5));
                }
            }
            case ARMS_WIDE -> merged(g, palm(), new Joint[][] {
                    {p(66, -28, 13), p(100, -48, 11), p(128, -62, 9.5)},
                    {p(72, -9, 13), p(116, -18, 11.5), p(152, -26, 10)},
                    {p(72, 10, 13), p(118, 14, 11.5), p(156, 16, 10)},
                    {p(64, 28, 13), p(104, 42, 11.5), p(138, 52, 10)},
                    {p(26, 28, 15), p(54, 62, 13), p(78, 86, 11)}});
            case DOWN -> merged(g, palm(), new Joint[0][]);
        }
    }

    private Joint[] palm() {
        return new Joint[] {p(-4, 0, 26), p(34, 0, 38), p(58, 0, 39)};
    }

    /** Hand coordinates: {@code a} runs from the wrist to the fingertips, {@code b} toward the thumb. */
    private Joint p(double a, double b, double r) {
        double length = Math.max(1e-6, Math.hypot(aim[0], aim[1]));
        double fx = aim[0] / length;
        double fy = aim[1] / length;
        // The thumb is on the side facing the head when the hand points up.
        double tx = side * fy;
        double ty = -side * fx;
        return new Joint(wrist[0] + fx * a + tx * b, wrist[1] + fy * a + ty * b, r);
    }

    /** Palm and fingers as one shape that opens into the forearm. */
    private void merged(GraphicsContext g, Joint[] palm, Joint[][] fingers) {
        fill(g, LINE, OUTLINE / 2, palm[1], palm[2]);
        for (Joint[] finger : fingers) {
            fill(g, LINE, OUTLINE / 2, finger);
        }
        fill(g, SKIN, -OUTLINE / 2, palm);
        for (Joint[] finger : fingers) {
            fill(g, SKIN, -OUTLINE / 2, finger);
        }
    }

    private static void single(GraphicsContext g, Joint... finger) {
        fill(g, LINE, OUTLINE / 2, finger);
        fill(g, SKIN, -OUTLINE / 2, finger);
    }

    /** Lines along the hand, between the fingers. */
    private void creases(GraphicsContext g, double from, double to, double... across) {
        g.setStroke(LINE);
        g.setLineWidth(2.2);
        for (double b : across) {
            Joint start = p(from, b * 0.9, 0);
            Joint end = p(to, b, 0);
            g.strokeLine(start.x, start.y, end.x, end.y);
        }
    }

    static boolean handsMeet(AnimeArm left, AnimeArm right) {
        return left.clasped && right.clasped && left.shape == ArmPose.HEAD_REST && right.shape == ArmPose.HEAD_REST
                && Math.hypot(left.wrist[0] - right.wrist[0], left.wrist[1] - right.wrist[1]) < 112;
    }

    /** Interlaced fingers over the place where the two hands meet. */
    static void claspedFingers(GraphicsContext g, AnimeArm left, AnimeArm right) {
        double x = (left.wrist[0] + right.wrist[0]) / 2;
        double y = (left.wrist[1] + right.wrist[1]) / 2 - 24;
        fill(g, SKIN, 0, new Joint(x - 22, y + 4, 27), new Joint(x + 22, y + 4, 27));
        for (int i = 0; i < 4; i++) {
            double fx = x - 33 + i * 20;
            single(g, new Joint(fx + 9, y - 17, 10.5), new Joint(fx - 3, y + 21, 10.5));
        }
    }

    // ---- capsules

    private static void limb(GraphicsContext g, Color light, Color shade, Joint... joints) {
        fill(g, LINE, OUTLINE / 2, joints);
        fill(g, shade, -OUTLINE / 2, joints);
        Joint[] lit = new Joint[joints.length];
        for (int i = 0; i < joints.length; i++) {
            lit[i] = joints[i].shifted(joints[i].r * 0.2 - OUTLINE / 2, -joints[i].r * 0.06, 0.79);
        }
        fill(g, light, 0, lit);
    }

    private static Joint between(Joint a, Joint b, double t, double r) {
        return new Joint(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, r);
    }

    private static double[] direction(Joint a, Joint b) {
        double length = Math.max(1e-6, Math.hypot(b.x - a.x, b.y - a.y));
        return new double[] {(b.x - a.x) / length, (b.y - a.y) / length};
    }

    private static void fill(GraphicsContext g, Color color, double grow, Joint... joints) {
        g.setFill(color);
        for (int i = 0; i + 1 < joints.length; i++) {
            path(g, joints[i].shifted(0, 0, 1 + grow / joints[i].r), joints[i + 1].shifted(0, 0, 1 + grow / joints[i + 1].r));
            g.fill();
        }
    }

    /** The outline around two circles and the straight edges that touch both. */
    private static void path(GraphicsContext g, Joint a, Joint b) {
        double distance = Math.max(1e-6, Math.hypot(b.x - a.x, b.y - a.y));
        double heading = Math.atan2(b.y - a.y, b.x - a.x);
        double tangent = Math.acos(Math.clamp((a.r - b.r) / distance, -1.0, 1.0));
        g.beginPath();
        arc(g, a, heading + tangent, heading + 2 * Math.PI - tangent, true);
        arc(g, b, heading - tangent, heading + tangent, false);
        g.closePath();
    }

    private static void arc(GraphicsContext g, Joint j, double from, double to, boolean first) {
        int steps = 14;
        for (int i = 0; i <= steps; i++) {
            double angle = from + (to - from) * i / steps;
            double x = j.x + Math.cos(angle) * j.r;
            double y = j.y + Math.sin(angle) * j.r;
            if (first && i == 0) {
                g.moveTo(x, y);
            } else {
                g.lineTo(x, y);
            }
        }
    }
}
