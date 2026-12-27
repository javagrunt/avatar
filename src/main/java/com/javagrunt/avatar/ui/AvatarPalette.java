package com.javagrunt.avatar.ui;

import javafx.scene.paint.Color;

/** Every color of the avatar in one place. Restyle the character by editing {@link #DEFAULT}. */
record AvatarPalette(Color outline, Color head, Color headShade, Color face, Color cheek, Color iris,
                     Color mouth, Color tongue, Color teeth, Color shirt, Color shirtShade,
                     Color gear, Color gearAccent, Color hat, Color hatBand, Color lens) {

    static final AvatarPalette DEFAULT = new AvatarPalette(
            Color.web("#17323a"), Color.web("#2fa6a0"), Color.web("#1f8582"), Color.web("#ffecd2"),
            Color.web("#ff9f80", 0.45), Color.web("#6b3f1d"),
            Color.web("#6e1f2b"), Color.web("#f0788a"), Color.WHITE,
            Color.web("#f0803c"), Color.web("#cf6425"),
            Color.web("#2b3040"), Color.web("#ffc145"),
            Color.web("#3d4f9f"), Color.web("#ffc145"), Color.web("#bfe6ff", 0.12));
}
