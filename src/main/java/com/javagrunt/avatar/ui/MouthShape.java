package com.javagrunt.avatar.ui;

import com.javagrunt.avatar.state.EmaFilter;
import com.javagrunt.avatar.state.Viseme;

/**
 * Mouth geometry that can be blended, so the mouth morphs between visemes and never pops.
 *
 * @param halfWidth  half the mouth width in avatar units
 * @param opening    distance between the lips in avatar units
 * @param smile      how far the corners lift
 * @param upperTeeth visible height of the upper teeth
 * @param lipTuck    0 to 1, lower lip pulled up under the teeth (F and V)
 * @param tongueOut  0 to 1, tongue tip between the teeth (TH)
 * @param tongueBack 0 to 1, tongue resting at the bottom of an open mouth
 * @param pucker     0 to 1, lips rounded and pushed forward
 */
record MouthShape(double halfWidth, double opening, double smile, double upperTeeth,
                  double lipTuck, double tongueOut, double tongueBack, double pucker) {

    static MouthShape of(Viseme viseme, double open) {
        return switch (viseme) {
            case CLOSED -> new MouthShape(42, 0, 13, 0, 0, 0, 0, 0);
            case A_O -> new MouthShape(44, 10 + 62 * open, 7, 11, 0, 0, 1, 0);
            case E_EE -> new MouthShape(54, 10 + 26 * open, 10, 12, 0, 0, 0.3, 0);
            case OO -> rounded(8 + 22 * open);
            case F_V -> new MouthShape(37, 16, 3, 11, 1, 0, 0, 0);
            case TH -> new MouthShape(37, 26, 3, 8, 0, 1, 0, 0);
        };
    }

    /** Kissing lips when the opening is zero, an "O" when it is not. */
    private static MouthShape rounded(double opening) {
        return new MouthShape(19, opening, 0, 0, 0, 0, 0, 1);
    }

    /** The shape for a viseme, rounded by how much the camera sees the lips pucker. */
    static MouthShape of(Viseme viseme, double open, double pucker) {
        MouthShape shape = of(viseme, open);
        return shape.mix(rounded(viseme == Viseme.CLOSED ? 0 : 8 + 22 * open), pucker);
    }

    MouthShape blend(MouthShape to, double alpha, double dt) {
        return mix(to, EmaFilter.timeCorrected(alpha, dt));
    }

    private MouthShape mix(MouthShape to, double a) {
        return new MouthShape(
                mix(halfWidth, to.halfWidth, a), mix(opening, to.opening, a), mix(smile, to.smile, a),
                mix(upperTeeth, to.upperTeeth, a), mix(lipTuck, to.lipTuck, a),
                mix(tongueOut, to.tongueOut, a), mix(tongueBack, to.tongueBack, a),
                mix(pucker, to.pucker, a));
    }

    private static double mix(double from, double to, double a) {
        return from + (to - from) * a;
    }
}
