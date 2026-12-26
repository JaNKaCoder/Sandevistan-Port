package com.smi7i.sandevistan.client.mech;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.smi7i.sandevistan.Sandevistan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30C;

/**
 * 1.21.1 screen-space black-hole lens distortion.
 *
 * <p>The 26.2 original copied the main render target into a texture target and drew a fullscreen
 * triangle with the {@code sandevistan:lens} pipeline. 1.21.1 exposes the same effect through a
 * core shader registered by {@code ClientResources}; the framebuffer copy is done with
 * {@code glBlitFramebuffer}.</p>
 */
public final class SingularityLens {
    private static ShaderInstance shader;
    private static TextureTarget copy;
    private static boolean failed;

    private SingularityLens() {
    }

    public static void setShader(ShaderInstance instance) {
        shader = instance;
    }

    public static boolean available() {
        return shader != null && !failed;
    }

    public static void run(Minecraft mc, float cx, float cy, float rs, float strength,
                           float ringR, float ringW, float ringK, float time, float swirl, float horizon) {
        if (shader == null || failed) {
            return;
        }
        RenderTarget main = mc.getMainRenderTarget();
        int w = main.width;
        int h = main.height;
        if (w <= 0 || h <= 0) {
            return;
        }
        // Use whatever framebuffer the world is currently rendered into (main target in Fancy,
        // the level/translucent targets under Fabulous graphics) instead of assuming main.
        int targetFbo = GL11.glGetInteger(GL30C.GL_FRAMEBUFFER_BINDING);
        if (targetFbo == 0) {
            targetFbo = main.frameBufferId;
        }
        try {
            if (copy == null || copy.width != w || copy.height != h) {
                if (copy != null) {
                    copy.destroyBuffers();
                }
                copy = new TextureTarget(w, h, false, false);
            }
            // Copy the already rendered world into the lens texture.
            GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, targetFbo);
            GlStateManager._glBindFramebuffer(GL30C.GL_DRAW_FRAMEBUFFER, copy.frameBufferId);
            GL30C.glBlitFramebuffer(0, 0, w, h, 0, 0, w, h, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
            GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, targetFbo);
            GlStateManager._viewport(0, 0, w, h);
            GlStateManager._disableDepthTest();
            GlStateManager._depthMask(false);
            GlStateManager._disableBlend();
            GlStateManager._disableCull();
            GlStateManager._colorMask(true, true, true, true);

            shader.setSampler("InSampler", copy.getColorTextureId());
            Uniform hole = shader.getUniform("Hole");
            if (hole != null) {
                hole.set(cx, cy, rs, strength);
            }
            Uniform ring = shader.getUniform("Ring");
            if (ring != null) {
                ring.set(ringR, ringW, ringK, (float)w / (float)h);
            }
            Uniform misc = shader.getUniform("Misc");
            if (misc != null) {
                misc.set(time, swirl, horizon, 0.0F);
            }
            RenderSystem.setShader(() -> shader);
            BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
            buffer.addVertex(-1.0F, -1.0F, 0.0F);
            buffer.addVertex(3.0F, -1.0F, 0.0F);
            buffer.addVertex(-1.0F, 3.0F, 0.0F);
            BufferUploader.drawWithShader(buffer.buildOrThrow());

            GlStateManager._depthMask(true);
            GlStateManager._enableDepthTest();
            GlStateManager._enableCull();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        } catch (Throwable t) {
            failed = true;
            Sandevistan.LOGGER.warn("Sandevistan: lens distortion disabled", t);
        }
    }
}
