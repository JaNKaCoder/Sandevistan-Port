package com.smi7i.sandevistan.shim;

/**
 * Minimal 26.2 {@code ARGB} compatibility shim backed by plain int maths (1.21.1 only ships
 * {@code FastColor}).
 */
public final class ARGB {
    private ARGB() {
    }

    public static int color(int alpha, int rgb) {
        return (clamp(alpha) << 24) | (rgb & 0xFFFFFF);
    }

    public static int color(float alpha, int rgb) {
        return (Math.round(clamp(alpha) * 255.0F) << 24) | (rgb & 0xFFFFFF);
    }

    public static int color(int alpha, int red, int green, int blue) {
        return (clamp(alpha) << 24) | (clamp(red) << 16) | (clamp(green) << 8) | clamp(blue);
    }

    public static int scaleRGB(int rgb, float factor) {
        float k = Math.max(0.0F, factor);
        int r = Math.min(255, Math.round((rgb >> 16 & 0xFF) * k));
        int g = Math.min(255, Math.round((rgb >> 8 & 0xFF) * k));
        int b = Math.min(255, Math.round((rgb & 0xFF) * k));
        return r << 16 | g << 8 | b;
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    private static float clamp(float v) {
        return Math.max(0.0F, Math.min(1.0F, v));
    }
}
