package com.javagrunt.avatar.state;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MouthSourceTest {

    @Test
    void testShapeBeatsCameraBeatsMicrophone() {
        assertEquals(Viseme.TH, MouthSource.choose(Viseme.TH, Viseme.A_O, 1, Viseme.E_EE));
        assertEquals(Viseme.A_O, MouthSource.choose(null, Viseme.A_O, 1, Viseme.E_EE));
        assertEquals(Viseme.E_EE, MouthSource.choose(null, null, 0, Viseme.E_EE));
    }

    @Test
    void soundAddsConsonantsOnlyToANearlyClosedMouth() {
        assertEquals(Viseme.F_V, MouthSource.choose(null, Viseme.E_EE, 0.2, Viseme.F_V));
        assertEquals(Viseme.A_O, MouthSource.choose(null, Viseme.A_O, 0.8, Viseme.F_V));
        assertEquals(Viseme.CLOSED, MouthSource.choose(null, Viseme.CLOSED, 0, Viseme.F_V), "keyboard noise");
    }

    @Test
    void mirroringSwapsSides() {
        FaceSignals face = new FaceSignals(10, 5, 3, 1, 0, 0.5, -0.5, Viseme.A_O, 0.4, 0.3, 0.2, 1, 0.6);
        assertEquals(new FaceSignals(-10, 5, -3, 0, 1, -0.5, 0.5, Viseme.A_O, 0.4, -0.3, 0.2, 1, 0.6), face.mirrored());
    }
}
