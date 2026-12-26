package net.fabricmc.fabric.api.client.rendering.v1.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Functional HUD layer used by the original 26.2 sources; invoked through 1.21.1 HudRenderCallback. */
@FunctionalInterface
public interface HudElement {
    void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
}
