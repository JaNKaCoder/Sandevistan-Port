package com.smi7i.sandevistan.client.mech;

/**
 * 1.21.1 mech pilot/avatar layer bridge.
 *
 * <p>26.2 attached mech poses through AvatarRenderState data keys and a render-state extraction
 * pass. Those types do not exist in 1.21.1; the native port renders the mech suit itself through
 * {@link MechSuitRenderer}, while this class keeps the lifecycle entrypoint used by the mech
 * client. The original layer implementation remains in {@code deferred-client} for a future
 * custom PlayerModel feature renderer.</p>
 */
public final class MechWornLayer {
    private MechWornLayer() {
    }

    public static void register() {
        MechWornRenderer.init();
    }

    public static float deathGlow(float t) {
        float v = 1.0F - t / 3.2F;
        if (v <= 0.0F) {
            return 0.0F;
        }
        return (float)(0.55F + 0.45F * Math.sin(t * 11.0F)) * v;
    }
}
