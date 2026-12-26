package com.smi7i.sandevistan.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/**
 * 1.21.1 compatibility facade for the 26.2 extraction-style GUI object.
 *
 * <p>The original client sources call fill/blit/text on a {@code GuiGraphicsExtractor}. In 1.21.1
 * these operations are performed immediately on {@link GuiGraphics}; this thin adapter keeps the
 * original HUD code intact and forwards every drawing call to the live 1.21.1 graphics object.</p>
 */
public class GuiGraphicsExtractor {
    private final GuiGraphics delegate;
    private final LegacyPose pose;
    private boolean pushedRootPose;

    public GuiGraphicsExtractor(GuiGraphics delegate) {
        this.delegate = delegate;
        // Fabric's 1.21.1 HUD callback can run after vanilla popped the GUI pose stack. Native
        // GuiGraphics.fill/renderItem require a live root pose, so supply one for that frame.
        this.ensurePose();
        this.pose = new LegacyPose(delegate.pose());
    }

    private void ensurePose() {
        try {
            this.delegate.pose().last();
        } catch (java.util.NoSuchElementException empty) {
            this.delegate.pose().pushPose();
            this.pushedRootPose = true;
        }
    }

    /** Releases the temporary root pose acquired for a HUD callback, if any. */
    public void closeFrame() {
        this.pose.close();
        if (this.pushedRootPose) {
            try {
                this.delegate.pose().popPose();
            } catch (java.util.NoSuchElementException ignored) {
            }
            this.pushedRootPose = false;
        }
    }

    public GuiGraphics delegate() {
        return this.delegate;
    }

    public int guiWidth() {
        return this.delegate.guiWidth();
    }

    public int guiHeight() {
        return this.delegate.guiHeight();
    }

    public LegacyPose pose() {
        return this.pose;
    }

    public void fill(int x0, int y0, int x1, int y1, int color) {
        this.ensurePose();
        this.delegate.fill(x0, y0, x1, y1, color);
    }

    public void fill(int x0, int y0, int x1, int y1, int color, int color2) {
        this.ensurePose();
        this.delegate.fill(x0, y0, x1, y1, color, color2);
    }

    public void fill(Object pipeline, int x0, int y0, int x1, int y1, int color) {
        this.ensurePose();
        if (pipeline == com.smi7i.sandevistan.shim.RenderPipelines.GUI_TEXT_HIGHLIGHT) {
            // 26.2 GUI_TEXT_HIGHLIGHT is an additive pipeline; the vanilla GuiGraphics.fill path
            // would blend with SRC_ALPHA instead, washing out activation flashes and scan glows.
            this.additiveFill(x0, y0, x1, y1, color);
            return;
        }
        this.delegate.fill(x0, y0, x1, y1, color);
    }

    private void additiveFill(int x0, int y0, int x1, int y1, int color) {
        int alpha = color >>> 24;
        if (alpha == 0) {
            return;
        }
        this.delegate.flush();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.blendFuncSeparate(1, 1, 1, 0);
        com.mojang.blaze3d.systems.RenderSystem.disableCull();
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        org.joml.Matrix4f matrix = this.delegate.pose().last().pose();
        int r = color >> 16 & 0xFF;
        int g = color >> 8 & 0xFF;
        int b = color & 0xFF;
        com.mojang.blaze3d.vertex.BufferBuilder buffer = com.mojang.blaze3d.vertex.Tesselator.getInstance()
                .begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        buffer.addVertex(matrix, (float) x0, (float) y0, 0.0F).setColor(r, g, b, alpha);
        buffer.addVertex(matrix, (float) x0, (float) y1, 0.0F).setColor(r, g, b, alpha);
        buffer.addVertex(matrix, (float) x1, (float) y1, 0.0F).setColor(r, g, b, alpha);
        buffer.addVertex(matrix, (float) x1, (float) y0, 0.0F).setColor(r, g, b, alpha);
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(buffer.buildOrThrow());
        com.mojang.blaze3d.systems.RenderSystem.enableCull();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    public void fill(RenderType type, int x0, int y0, int x1, int y1, int color) {
        this.delegate.fill(type, x0, y0, x1, y1, color);
    }

    public void fillGradient(int x0, int y0, int x1, int y1, int colorFrom, int colorTo) {
        this.ensurePose();
        this.delegate.fillGradient(x0, y0, x1, y1, colorFrom, colorTo);
    }

    public void hLine(int x0, int x1, int y, int color) {
        this.delegate.hLine(x0, x1, y, color);
    }

    public void vLine(int x, int y0, int y1, int color) {
        this.delegate.vLine(x, y0, y1, color);
    }

    public void enableScissor(int x0, int y0, int x1, int y1) {
        this.delegate.enableScissor(x0, y0, x1, y1);
    }

    public void disableScissor() {
        this.delegate.disableScissor();
    }

    /** Layered extraction strata are implicit in immediate-mode 1.21.1 rendering. */
    public void nextStratum() {
    }

    public void flush() {
        this.delegate.flush();
    }

    public int text(Font font, String text, int x, int y, int color, boolean shadow) {
        this.ensurePose();
        return this.delegate.drawString(font, text, x, y, color, shadow);
    }

    public int text(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        this.ensurePose();
        return this.delegate.drawString(font, text, x, y, color, shadow);
    }

    public int text(Font font, Component text, int x, int y, int color, boolean shadow) {
        this.ensurePose();
        return this.delegate.drawString(font, text, x, y, color, shadow);
    }

    public int drawString(Font font, String text, int x, int y, int color, boolean shadow) {
        return this.delegate.drawString(font, text, x, y, color, shadow);
    }

    public int drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
        return this.delegate.drawString(font, text, x, y, color, shadow);
    }

    public int drawString(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        return this.delegate.drawString(font, text, x, y, color, shadow);
    }

    public void drawCenteredString(Font font, String text, int cx, int y, int color) {
        this.delegate.drawCenteredString(font, text, cx, y, color);
    }

    public void drawCenteredString(Font font, Component text, int cx, int y, int color) {
        this.delegate.drawCenteredString(font, text, cx, y, color);
    }

    public void drawWordWrap(Font font, Component text, int x, int y, int width, int color) {
        this.delegate.drawWordWrap(font, text, x, y, width, color);
    }

    public void item(ItemStack stack, int x, int y) {
        this.ensurePose();
        this.delegate.renderItem(stack, x, y);
    }

    public void item(ItemStack stack, int x, int y, int seed) {
        this.delegate.renderItem(stack, x, y, seed);
    }

    public void item(ItemStack stack, int x, int y, int seed, int guiOffset) {
        this.delegate.renderItem(stack, x, y, seed, guiOffset);
    }

    public void renderItem(ItemStack stack, int x, int y) {
        this.delegate.renderItem(stack, x, y);
    }

    public void renderItem(LivingEntityLike entity, ItemStack stack, int x, int y, int seed) {
        // Only kept for source compatibility; item-only drawing is used by the ported screens.
        this.delegate.renderItem(stack, x, y, seed);
    }

    /**
     * Original 26.2 sprite blits pass a pipeline and an ARGB tint. 1.21.1's public blit takes no
     * tint, so the colour is applied through the shader colour while the sprite is drawn.
     */
    public void blit(Object pipeline, ResourceLocation texture, int x, int y, float u, float v,
                     int width, int height, int textureWidth, int textureHeight, int regionWidth,
                     int regionHeight, int argb) {
        this.ensurePose();
        float a = (argb >>> 24 & 0xFF) / 255.0F;
        float r = (argb >>> 16 & 0xFF) / 255.0F;
        float g = (argb >>> 8 & 0xFF) / 255.0F;
        float b = (argb & 0xFF) / 255.0F;
        // 1.21.1's position_tex blit does not enable blending, so an alpha tinted blit (e.g. the
        // activation X-ray overlay) was drawn fully opaque over the whole screen. Enable the
        // standard translucent blend around the tinted draw and restore the state afterwards.
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(r, g, b, a);
        this.delegate.blit(texture, x, y, width, height, u, v, regionWidth, regionHeight, textureWidth, textureHeight);
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    public void blit(ResourceLocation texture, int x, int y, float u, float v, int width, int height,
                     int textureWidth, int textureHeight) {
        this.delegate.blit(texture, x, y, width, height, u, v, textureWidth, textureHeight, textureWidth, textureHeight);
    }

    public void requestCursor(Object cursor) {
        // Cursor shape requests from 26.2 are cosmetic; 1.21.1 leaves the OS cursor untouched.
    }

    public void setTooltipForNextFrame(Font font, Component text, int mouseX, int mouseY) {
        this.delegate.renderTooltip(font, text, mouseX, mouseY);
    }

    public void setTooltipForNextFrame(Font font, java.util.List<Component> lines, int mouseX, int mouseY) {
        this.delegate.renderTooltip(font, lines, java.util.Optional.empty(), mouseX, mouseY);
    }

    public void renderTooltip(Font font, ItemStack stack, int mouseX, int mouseY) {
        this.delegate.renderTooltip(font, stack, mouseX, mouseY);
    }

    public void renderTooltip(Font font, Component text, int mouseX, int mouseY) {
        this.delegate.renderTooltip(font, text, mouseX, mouseY);
    }

    public void renderTooltip(Font font, java.util.List<Component> lines, int mouseX, int mouseY) {
        this.delegate.renderTooltip(font, lines, java.util.Optional.empty(), mouseX, mouseY);
    }

    public void renderItemDecorations(Font font, ItemStack stack, int x, int y) {
        this.delegate.renderItemDecorations(font, stack, x, y);
    }

    public void renderItemDecorations(Font font, ItemStack stack, int x, int y, String count) {
        this.delegate.renderItemDecorations(font, stack, x, y, count);
    }

    /** Marker interface retained so old call sites compile if they reference LivingEntity render variants. */
    public interface LivingEntityLike {
    }

    /** 2D affine facade mapping the old {@code Matrix3x2fStack} calls onto a 1.21.1 {@link PoseStack}. */
    public static final class LegacyPose {
        private final PoseStack stack;
        private int ownedPushes;

        private LegacyPose(PoseStack stack) {
            this.stack = stack;
        }

        public void pushMatrix() {
            this.stack.pushPose();
            this.ownedPushes++;
        }

        public void popMatrix() {
            if (this.ownedPushes > 0) {
                this.stack.popPose();
                this.ownedPushes--;
            }
        }

        public void translate(float x, float y) {
            this.stack.translate(x, y, 0.0D);
        }

        public void scale(float x, float y) {
            this.stack.scale(x, y, 1.0F);
        }

        public void rotate(float radians) {
            this.stack.mulPose(Axis.ZP.rotation(radians));
        }

        public void shearXByY(float shear) {
            org.joml.Matrix4f matrix = new org.joml.Matrix4f();
            matrix.m01(shear);
            this.stack.mulPose(matrix);
        }

        /** 2D affine matrix product used by the original glitch/shear HUD code. */
        public void mul(Object matrix) {
            if (matrix instanceof org.joml.Matrix3x2f m) {
                // Matrix3x2f is column-major: m00,m01,m10,m11,m20,m21 map to a 3x3 affine
                // transform embedded at the top-left of a 4x4 PoseStack matrix.
                org.joml.Matrix4f out = new org.joml.Matrix4f(
                        m.m00(), m.m10(), 0.0F, m.m20(),
                        m.m01(), m.m11(), 0.0F, m.m21(),
                        0.0F, 0.0F, 1.0F, 0.0F,
                        0.0F, 0.0F, 0.0F, 1.0F);
                this.stack.mulPose(out);
            }
        }

        private void close() {
            while (this.ownedPushes > 0) {
                try {
                    this.stack.popPose();
                } catch (java.util.NoSuchElementException ignored) {
                }
                this.ownedPushes--;
            }
        }

        public PoseStack raw() {
            return this.stack;
        }
    }
}
