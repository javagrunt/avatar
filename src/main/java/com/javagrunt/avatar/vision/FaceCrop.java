package com.javagrunt.avatar.vision;

/**
 * A square, possibly rotated region of a frame, in pixels. It converts between the frame and the
 * upright square image that a model expects.
 *
 * @param angle rotation in radians, positive clockwise on screen
 */
record FaceCrop(double centerX, double centerY, double size, double angle) {

    /** The whole frame, padded to a square. */
    static FaceCrop wholeFrame(CameraFrame frame) {
        return new FaceCrop(frame.width() / 2.0, frame.height() / 2.0, Math.max(frame.width(), frame.height()), 0);
    }

    /** Maps a position inside the crop (0 to 1 on both axes) to frame pixels. */
    double[] toFrame(double u, double v) {
        double dx = (u - 0.5) * size;
        double dy = (v - 0.5) * size;
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new double[] {centerX + dx * cos - dy * sin, centerY + dx * sin + dy * cos};
    }

    /** Samples the crop as interleaved RGB floats, {@code value / 255 * scale + offset}. Outside is black. */
    float[] sample(CameraFrame frame, int side, float scale, float offset) {
        float[] rgb = new float[side * side * 3];
        double step = size / side;
        double cos = Math.cos(angle) * step;
        double sin = Math.sin(angle) * step;
        double[] origin = toFrame(0.5 / side, 0.5 / side);
        for (int row = 0, i = 0; row < side; row++) {
            // Pixel centers sit at half coordinates, so shift back by 0.5 for indexing.
            double x = origin[0] - row * sin - 0.5;
            double y = origin[1] + row * cos - 0.5;
            for (int column = 0; column < side; column++, x += cos, y += sin) {
                int x0 = (int) Math.floor(x);
                int y0 = (int) Math.floor(y);
                double fx = x - x0;
                double fy = y - y0;
                for (int channel = 2; channel >= 0; channel--) { // BGR to RGB
                    double top = pixel(frame, x0, y0, channel) * (1 - fx) + pixel(frame, x0 + 1, y0, channel) * fx;
                    double bottom = pixel(frame, x0, y0 + 1, channel) * (1 - fx)
                            + pixel(frame, x0 + 1, y0 + 1, channel) * fx;
                    rgb[i++] = (float) ((top * (1 - fy) + bottom * fy) / 255) * scale + offset;
                }
            }
        }
        return rgb;
    }

    private static int pixel(CameraFrame frame, int x, int y, int channel) {
        if (x < 0 || y < 0 || x >= frame.width() || y >= frame.height()) {
            return 0;
        }
        return frame.bgr()[(y * frame.width() + x) * 3 + channel] & 0xFF;
    }

    /** The smallest crop around the points at the given angle, enlarged by {@code margin}. */
    static FaceCrop around(double[][] points, double angle, double margin) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        for (double[] p : points) {
            double x = p[0] * cos + p[1] * sin;
            double y = -p[0] * sin + p[1] * cos;
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
        }
        double x = (minX + maxX) / 2;
        double y = (minY + maxY) / 2;
        return new FaceCrop(x * cos - y * sin, x * sin + y * cos, Math.max(maxX - minX, maxY - minY) * margin, angle);
    }
}
