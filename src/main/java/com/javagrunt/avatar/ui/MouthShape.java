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
 */
record MouthShape(double halfWidth, double opening, double smile, double upperTeeth,
                  double lipTuck, double tongueOut, double tongueBack) {

    static MouthShape of(Viseme viseme, double open) {
        return switch (viseme) {
            case CLOSED -> new MouthShape(42, 0, 13, 0, 0, 0, 0);
            case A_O -> new MouthShape(44, 24 + 46 * open, 7, 11, 0, 0, 1);
            case E_EE -> new MouthShape(54, 18 + 14 * open, 10, 12, 0, 0, 0.3);
            case F_V -> new MouthShape(37, 16, 3, 11, 1, 0, 0);
            case TH -> new MouthShape(37, 26, 3, 8, 0, 1, 0);
        };
    }

    MouthShape blend(MouthShape to, double alpha, double dt) {
        double a = EmaFilter.timeCorrected(alpha, dt);
        return new MouthShape(
                mix(halfWidth, to.halfWidth, a), mix(opening, to.opening, a), mix(smile, to.smile, a),
                mix(upperTeeth, to.upperTeeth, a), mix(lipTuck, to.lipTuck, a),
                mix(tongueOut, to.tongueOut, a), mix(tongueBack, to.tongueBack, a));
    }

    private static double mix(double from, double to, double a) {
        return from + (to - from) * a;
    }
}
