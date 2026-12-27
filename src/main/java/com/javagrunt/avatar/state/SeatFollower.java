package com.javagrunt.avatar.state;

/**
 * Follows the user around in their seat. Movement is measured from the usual place, which itself drifts
 * toward wherever the user settles, so the avatar shifts and leans in but always ends up centered again.
 */
public final class SeatFollower {

    private static final double SETTLE_SECONDS = 12;
    /** Movement below this many face heights is ordinary head motion. */
    private static final double STILL = 0.04;

    private final EmaFilter x = new EmaFilter(0);
    private final EmaFilter y = new EmaFilter(0);
    private final EmaFilter scale = new EmaFilter(1);
    private double usualX;
    private double usualY;
    private double usualSize;

    /** @param body the newest reading, or null when nobody is in view */
    public void update(BodySignals body, double alpha, double dt) {
        if (body == null) {
            usualSize = 0; // whoever comes back starts centered
            x.update(0, alpha, dt);
            y.update(0, alpha, dt);
            scale.update(1, alpha, dt);
            return;
        }
        if (usualSize == 0) {
            usualX = body.x();
            usualY = body.y();
            usualSize = body.size();
        }
        double settle = 1 - Math.exp(-dt / SETTLE_SECONDS);
        usualX += (body.x() - usualX) * settle;
        usualY += (body.y() - usualY) * settle;
        usualSize += (body.size() - usualSize) * settle;
        x.update(beyondStill((body.x() - usualX) / usualSize), alpha, dt);
        y.update(beyondStill((body.y() - usualY) / usualSize), alpha, dt);
        scale.update(1 + beyondStill(body.size() / usualSize - 1), alpha, dt);
    }

    private static double beyondStill(double move) {
        return Math.signum(move) * Math.max(0, Math.abs(move) - STILL);
    }

    public double x() {
        return x.value();
    }

    public double y() {
        return y.value();
    }

    public double scale() {
        return scale.value();
    }
}
