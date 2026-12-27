package com.javagrunt.avatar.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BodyMovementTest {

    private static final long MS = 1_000_000;

    private static ArmPose hold(ArmHold arm, ArmPose seen, long fromMs, long toMs) {
        ArmPose shown = ArmPose.DOWN;
        for (long t = fromMs; t <= toMs; t += 33) {
            shown = arm.update(seen, t * MS);
        }
        return shown;
    }

    @Test
    void aGestureMustLastBeforeItShows() {
        ArmHold arm = new ArmHold();
        assertEquals(ArmPose.DOWN, hold(arm, ArmPose.THUMBS_UP, 1000, 1150));
        assertEquals(ArmPose.DOWN, hold(arm, ArmPose.DOWN, 1180, 2000));
        assertEquals(ArmPose.THUMBS_UP, hold(arm, ArmPose.THUMBS_UP, 2030, 2400));
    }

    @Test
    void aShownGestureSurvivesMissedFramesThenDrops() {
        ArmHold arm = new ArmHold();
        hold(arm, ArmPose.HEAD_SCRATCH, 1000, 1500);
        assertEquals(ArmPose.HEAD_SCRATCH, hold(arm, ArmPose.DOWN, 1530, 1900));
        assertEquals(ArmPose.DOWN, hold(arm, ArmPose.DOWN, 1930, 2200));
    }

    @Test
    void aHandPassingTheChinDoesNotRestTheHead() {
        ArmHold arm = new ArmHold();
        assertEquals(ArmPose.DOWN, hold(arm, ArmPose.HEAD_REST, 1000, 1500));
        assertEquals(ArmPose.HEAD_REST, hold(arm, ArmPose.HEAD_REST, 1533, 1900));
    }

    @Test
    void shiftingInTheSeatMovesTheBodyThenItSettles() {
        SeatFollower seat = new SeatFollower();
        BodySignals before = new BodySignals(300, 200, 100, ArmPose.DOWN, ArmPose.DOWN);
        BodySignals after = new BodySignals(340, 200, 115, ArmPose.DOWN, ArmPose.DOWN);
        for (int i = 0; i < 60; i++) {
            seat.update(before, 0.2, 1 / 60.0);
        }
        assertEquals(0, seat.x(), 1e-9);
        assertEquals(1, seat.scale(), 1e-9);
        for (int i = 0; i < 60; i++) {
            seat.update(after, 0.2, 1 / 60.0);
        }
        assertTrue(seat.x() > 0.25, "moved right");
        assertTrue(seat.scale() > 1.05, "leaned in");
        for (int i = 0; i < 60 * 60; i++) {
            seat.update(after, 0.2, 1 / 60.0);
        }
        assertEquals(0, seat.x(), 0.01);
        assertEquals(1, seat.scale(), 0.01);
    }

    @Test
    void mirroringSwapsArmsAndDirection() {
        BodySignals body = new BodySignals(300, 200, 100, ArmPose.THUMBS_UP, ArmPose.DOWN);
        assertEquals(new BodySignals(-300, 200, 100, ArmPose.DOWN, ArmPose.THUMBS_UP), body.mirrored());
    }
}
