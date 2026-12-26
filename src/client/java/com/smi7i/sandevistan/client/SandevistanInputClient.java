package com.smi7i.sandevistan.client;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.KeyMapping;

/**
 * Legacy key bridge retained as a source-compatible holder for HUD hint code.
 *
 * <p>On 1.21.1 the actual client bootstrap lives in {@link SandevistanClient}; it owns the key
 * mappings, renderers and payload receivers. The old 26.2 initializer registered a second,
 * conflicting input loop, so it is intentionally not used as a Fabric entrypoint.</p>
 */
public class SandevistanInputClient implements ClientModInitializer {
    public static KeyMapping TOGGLE;
    public static KeyMapping DEFRAG;
    public static KeyMapping OPEN_CYBERWARE;
    public static KeyMapping SETTINGS;

    @Override
    public void onInitializeClient() {
        // Entrypoint is SandevistanClient; kept for binary/source references only.
    }
}
