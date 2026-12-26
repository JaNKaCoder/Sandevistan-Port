package net.minecraft.client.renderer;

/**
 * Placeholder pipeline handles for legacy HUD calls. 1.21.1 GuiGraphics performs these draws
 * through its built-in GUI pipeline, so the adapter only needs a typed marker for the old argument.
 */
public final class RenderPipelines {
    public static final Object GUI_TEXTURED = new Object();
    public static final Object GUI_TEXT_HIGHLIGHT = new Object();
    public static final Object GUI_SNIPPET = new Object();
    public static final Object GLOBALS_SNIPPET = new Object();

    private RenderPipelines() {
    }
}
