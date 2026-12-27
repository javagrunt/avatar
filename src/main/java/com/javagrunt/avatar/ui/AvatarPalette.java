package com.javagrunt.avatar.ui;

import javafx.scene.paint.Color;

/** Every color of the avatar in one place, matched to the user's comic-style portrait. */
record AvatarPalette(Color outline, Color skin, Color skinShade, Color skinLight, Color brow,
                     Color eyeWhite, Color iris, Color mouth, Color tongue, Color teeth,
                     Color shirt, Color shirtShade, Color logo, Color frame, Color lens,
                     Color gear, Color gearAccent, Color hat, Color hatBand, Color earbud) {

    static final AvatarPalette DEFAULT = new AvatarPalette(
            Color.web("#2a1c10"), Color.web("#9c6b3f"), Color.web("#76502f"), Color.web("#ad7b4c"),
            Color.web("#3a2616"),
            Color.web("#efe6d2"), Color.web("#2f1d10"), Color.web("#5f2a22"), Color.web("#c0655a"),
            Color.web("#f3ecd9"),
            Color.web("#efe7d3"), Color.web("#c8c6ac"), Color.web("#62a83b"), Color.web("#201a15"),
            Color.web("#fff6e0", 0.07),
            Color.web("#2e3338"), Color.web("#62a83b"), Color.web("#56768f"), Color.web("#62a83b"),
            Color.web("#fbf8f0"));
}
