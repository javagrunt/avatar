package com.javagrunt.avatar.state;

/**
 * Turns flickering pose readings for one arm into deliberate gestures: a pose must last before it
 * shows, and must be gone for a while before the arm drops.
 */
public final class ArmHold {

    private static final long SHOW_NANOS = 250_000_000L;
    /** Hands pass the chin all the time, so resting the head takes longer to count. */
    private static final long SHOW_REST_NANOS = 700_000_000L;
    private static final long DROP_NANOS = 500_000_000L;
    /** One missed detection does not restart the wait. */
    private static final long MISS_NANOS = 150_000_000L;

    private ArmPose shown = ArmPose.DOWN;
    private ArmPose candidate = ArmPose.DOWN;
    private long candidateSince;
    private long candidateSeen;
    private long shownSeen;

    public ArmPose update(ArmPose seen, long now) {
        if (seen == shown) {
            shownSeen = now;
        }
        if (seen != ArmPose.DOWN) {
            if (seen != candidate || now - candidateSeen > MISS_NANOS) {
                candidate = seen;
                candidateSince = now;
            }
            candidateSeen = now;
            long wait = seen == ArmPose.HEAD_REST ? SHOW_REST_NANOS : SHOW_NANOS;
            if (seen != shown && now - candidateSince >= wait) {
                shown = seen;
                shownSeen = now;
            }
        } else if (now - shownSeen > DROP_NANOS) {
            shown = ArmPose.DOWN;
        }
        return shown;
    }
}
