package com.smi7i.sandevistan.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FormattedCharSequence;

/**
 * Immediate-mode equivalent of the 26.2 render submit collector.
 *
 * <p>During the 1.21.1 {@code WorldRenderEvents.LAST} callback a {@code MultiBufferSource} is live,
 * so custom geometry can be written straight into its vertex buffers. The original effect code
 * keeps its pose/buffer lambdas unchanged.</p>
 */
public class SubmitNodeCollector {
    private final MultiBufferSource buffers;
    private boolean used;

    public SubmitNodeCollector(MultiBufferSource buffers) {
        this.buffers = buffers;
    }

    public void submitCustomGeometry(PoseStack poseStack, RenderType renderType, CustomGeometryRenderer renderer) {
        VertexConsumer buffer = this.buffers.getBuffer(renderType);
        renderer.render(poseStack.last(), buffer);
        this.used = true;
    }

    public void submitModelPart(ModelPart model, PoseStack poseStack, RenderType renderType, int light,
                                int overlay, Object crumblingOverlay) {
        VertexConsumer buffer = this.buffers.getBuffer(renderType);
        model.render(poseStack, buffer, light, overlay);
        this.used = true;
    }

    public boolean used() {
        return this.used;
    }

    /** Live 1.21.1 buffer source for callers that need to render a vanilla entity inside a pass. */
    public MultiBufferSource buffers() {
        return this.buffers;
    }

    /** World-space text used by Holo3D panels, drawn straight into the live entity buffers. */
    public void drawText(PoseStack poseStack, Font font, FormattedCharSequence text, float x, float y,
                         int color, boolean shadow) {
        if (shadow) {
            // 1.21.1's built-in shadow keeps full alpha and dims only RGB, which reads as a heavy
            // dark duplicate on the translucent in-world hologram panels. Draw the shadow pass
            // manually with reduced opacity so the text stays crisp like in 26.2.
            int a = color >>> 24 & 0xFF;
            int sa = Math.round(a * 0.32F);
            if (sa > 3) {
                int sc = sa << 24
                        | (color >> 16 & 0xFF) * 20 / 100 << 16
                        | (color >> 8 & 0xFF) * 20 / 100 << 8
                        | (color & 0xFF) * 20 / 100;
                org.joml.Matrix4f shadowPose = new org.joml.Matrix4f(poseStack.last().pose()).translate(1.0F, 1.0F, 0.0F);
                font.drawInBatch(text, x, y, sc, false, shadowPose, this.buffers,
                        Font.DisplayMode.SEE_THROUGH, 0, 15728880);
            }
        }
        font.drawInBatch(text, x, y, color, false, poseStack.last().pose(), this.buffers,
                Font.DisplayMode.SEE_THROUGH, 0, 15728880);
        this.used = true;
    }

    @FunctionalInterface
    public interface CustomGeometryRenderer {
        void render(PoseStack.Pose pose, VertexConsumer buffer);
    }
}
