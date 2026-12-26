package com.smi7i.sandevistan.client.compat;

import com.smi7i.sandevistan.Sandevistan;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Optional Entity Model Features integration.
 *
 * <p>The 26.2 build registered EMF animation hooks against render states that do not exist in
 * 1.21.1. The native renderers of this port are self-contained, so EMF is detected only to report
 * that the mod runs without its animation hook.</p>
 */
public final class EmfCompat {
    private EmfCompat() {
    }

    public static void init() {
        if (FabricLoader.getInstance().isModLoaded("entity_model_features")) {
            Sandevistan.LOGGER.info("Sandevistan: EMF detected; custom 1.21.1 renderers use their native path");
        }
    }
}
