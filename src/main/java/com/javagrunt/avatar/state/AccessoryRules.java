package com.javagrunt.avatar.state;

/** Pure accessory visibility rules, kept free of JavaFX so they are trivial to test. */
public final class AccessoryRules {

    private AccessoryRules() {
    }

    public static boolean resolve(AccessoryMode mode, boolean detected) {
        return switch (mode) {
            case AUTO -> detected;
            case ON -> true;
            case OFF -> false;
        };
    }

    /** Over-ear headphones cover the ears, so they always win over earbuds. */
    public static boolean earbudsVisible(boolean earbudsRequested, boolean headphonesVisible) {
        return earbudsRequested && !headphonesVisible;
    }
}
