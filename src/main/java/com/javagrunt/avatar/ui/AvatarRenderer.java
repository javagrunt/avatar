package com.javagrunt.avatar.ui;

import javafx.scene.canvas.GraphicsContext;

import com.javagrunt.avatar.state.AvatarState;

/** One style of artwork. Implementations draw in a fixed {@link #UNITS} square that is scaled to the canvas. */
interface AvatarRenderer {

    double UNITS = 640;

    /**
     * @param size      canvas width and height in pixels
     * @param dtSeconds time since the previous frame, for animation
     */
    void render(GraphicsContext g, AvatarState state, double size, double dtSeconds);
}
