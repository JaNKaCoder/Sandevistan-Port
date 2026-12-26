package com.smi7i.sandevistan.client;

/**
 * 26.2-only fullscreen world post-processing pass.
 *
 * <p>In 1.21.1 world effects are submitted directly through {@code WorldRenderEvents.LAST} by
 * {@link LevelRenderEventsCompat}; the HUD tint is drawn by {@link SandevistanHud}. This class is
 * retained as a documentation anchor for the removed render-state queue.</p>
 */
public final class SandevistanWorldPass {
   private SandevistanWorldPass() {
   }
}
