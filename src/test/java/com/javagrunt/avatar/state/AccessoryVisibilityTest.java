package com.javagrunt.avatar.state;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AccessoryVisibilityTest {

    private final AvatarState state = new AvatarState();

    @Test
    void glassesStartOn() {
        assertTrue(state.glassesVisibleProperty().get());
    }

    @Test
    void autoFollowsTheDetectorAndManualModesOverrideIt() {
        state.glassesModeProperty().set(AccessoryMode.AUTO);
        assertFalse(state.glassesVisibleProperty().get());
        state.glassesDetectedProperty().set(true);
        assertTrue(state.glassesVisibleProperty().get());

        state.glassesModeProperty().set(AccessoryMode.OFF);
        assertFalse(state.glassesVisibleProperty().get());
        state.glassesDetectedProperty().set(false);
        state.glassesModeProperty().set(AccessoryMode.ON);
        assertTrue(state.glassesVisibleProperty().get());
    }
}
