package com.smi7i.sandevistan.shim;

import net.minecraft.client.DeltaTracker;

/** Functional HUD layer used by the original 26.2 sources; invoked through 1.21.1 HudRenderCallback. */
@FunctionalInterface
public interface HudElement {
    void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
}
