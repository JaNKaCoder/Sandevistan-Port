package com.smi7i.sandevistan.client;

import net.minecraft.util.Mth;

/**
 * Colour themes for Sandevistan afterimages.
 *
 * <p>The original 26.2 palette rotates a fully saturated HSV hue for every snapshot. That is kept
 * as {@link #ORIGINAL}, while the curated themes use a short, low-contrast gradient that is easier
 * on the eyes in third person. Psychosis keeps an alarm-red tint in every theme.</p>
 */
public enum AfterimagePalette {
    AURORA("Аврора", 0x63D8E8, 0x5AB8F2, 0x6297EE, 0x7D82E6, 0x9A82DD),
    EMBER("Янтарь", 0xFFD08A, 0xFFAE73, 0xFA8E7F, 0xE5809B, 0xC482BF),
    MONOCHROME("Монохром", 0xE2ECF5, 0xC0D2E2, 0x9DB7CF, 0x829DBB, 0x7588AA),
    ORIGINAL("Радуга (оригинал)", new int[0]);

    private static final int NORMAL_CYCLE = 14;
    private static final int DAVID_CYCLE = 7;
    private static final int PSYCHOSIS_LOW = 0xE85D75;
    private static final int PSYCHOSIS_HIGH = 0xF08D7E;
    private final String label;
    private final int[] stops;

    AfterimagePalette(String label, int... stops) {
        this.label = label;
        this.stops = stops;
    }

    public String label() {
        return this.label;
    }

    public AfterimagePalette next() {
        AfterimagePalette[] values = values();
        return values[(this.ordinal() + 1) % values.length];
    }

    /** RGB without alpha for one ghost; alpha and fade stay in {@link SandevistanAfterimages}. */
    public int rgbFor(AfterimageRenderState state) {
        if (this == ORIGINAL) {
            if (state.psychosis) {
                float hue = (1.0F + Mth.sin(state.index * 0.5F) * SandevistanAfterimages.PSYCHOSIS_HUE_SWING) % 1.0F;
                return Mth.hsvToRgb(hue, SandevistanAfterimages.SATURATION, SandevistanAfterimages.BRIGHTNESS) & 0xFFFFFF;
            }
            if (state.david) {
                float hue = (0.37F + state.index * 0.055F) % 1.0F;
                return Mth.hsvToRgb(hue, 0.96F, 1.0F) & 0xFFFFFF;
            }
            float hue = (SandevistanAfterimages.START_HUE + state.index * SandevistanAfterimages.HUE_STEP) % 1.0F;
            return Mth.hsvToRgb(hue, 1.0F, 1.0F) & 0xFFFFFF;
        }

        if (state.psychosis) {
            float mix = 0.5F + 0.5F * Mth.sin(state.index * 0.5F);
            return mix(PSYCHOSIS_LOW, PSYCHOSIS_HIGH, mix);
        }

        int cycle = state.david ? DAVID_CYCLE : NORMAL_CYCLE;
        float t = (Math.floorMod(state.index, cycle) + 0.5F) / cycle;
        float scaled = t * (this.stops.length - 1);
        int lower = Math.min((int)scaled, this.stops.length - 1);
        int upper = Math.min(lower + 1, this.stops.length - 1);
        return mix(this.stops[lower], this.stops[upper], scaled - lower);
    }

    private static int mix(int from, int to, float t) {
        int r = Math.round(Mth.lerp(t, (from >> 16) & 0xFF, (to >> 16) & 0xFF));
        int g = Math.round(Mth.lerp(t, (from >> 8) & 0xFF, (to >> 8) & 0xFF));
        int b = Math.round(Mth.lerp(t, from & 0xFF, to & 0xFF));
        return r << 16 | g << 8 | b;
    }
}
