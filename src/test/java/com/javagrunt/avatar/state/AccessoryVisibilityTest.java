package com.javagrunt.avatar.state;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AccessoryVisibilityTest {

    private final AvatarState state = new AvatarState();

    @Test
    void headphonesSuppressEarbudsHoweverTheyWereTurnedOn() {
        state.headphonesModeProperty().set(AccessoryMode.AUTO);
        state.earbudsEnabledProperty().set(true);
        assertTrue(state.earbudsVisibleProperty().get());

        state.headphonesDetectedProperty().set(true);
        assertTrue(state.headphonesVisibleProperty().get());
        assertFalse(state.earbudsVisibleProperty().get(), "AUTO detection");

        state.headphonesModeProperty().set(AccessoryMode.OFF);
        assertTrue(state.earbudsVisibleProperty().get(), "earbuds return when headphones go away");

        state.headphonesModeProperty().set(AccessoryMode.ON);
        assertFalse(state.earbudsVisibleProperty().get(), "manual ON");
    }

    @Test
    void manualModesOverrideTheDetector() {
        state.glassesModeProperty().set(AccessoryMode.OFF);
        state.glassesDetectedProperty().set(true);
        assertFalse(state.glassesVisibleProperty().get());
        state.glassesDetectedProperty().set(false);
        state.glassesModeProperty().set(AccessoryMode.ON);
        assertTrue(state.glassesVisibleProperty().get());
        state.hatDetectedProperty().set(true);
        state.hatModeProperty().set(AccessoryMode.OFF);
        assertFalse(state.hatVisibleProperty().get());
    }
}
