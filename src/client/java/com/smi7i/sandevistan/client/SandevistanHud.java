package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Green/red Sandevistan visor tint for the 1.21.1 HUD.
 *
 * <p>26.2 used custom multiply/add render pipelines. 1.21.1 draws the same two full-screen passes
 * immediately through its position-colour shader: the visor first multiplies the world colour and
 * then adds the faint green glow. Using a normal alpha layer here washed the whole screen out.</p>
 */
public class SandevistanHud {
   public static final float TINT_R = 0.5F;
   public static final float TINT_G = 1.15F;
   public static final float TINT_B = 0.58F;
   public static final float RED_R = 1.35F;
   public static final float RED_G = 0.6F;
   public static final float RED_B = 0.55F;
   public static final int GLOW_RGB = 399882;

   public static void init() {
      HudElementRegistry.addFirst(ResourceLocation.fromNamespaceAndPath("sandevistan", "green_tint"), SandevistanHud::render);
   }

   private static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
      float partial = deltaTracker.getGameTimeDeltaPartialTick(true);
      // The original applied this tint in WorldPass regardless of whether a shader pack was active.
      // Do not gate it on Iris: without Iris the combat filter was completely invisible.
      if (ClientSandevistanState.anyFilter(partial)) {
         float t = ClientSandevistanState.tintForFrame(partial);
         float red = ClientSandevistanState.overheatForFrame(partial);
         Minecraft mc = Minecraft.getInstance();
         int w = mc.getWindow().getGuiScaledWidth();
         int h = mc.getWindow().getGuiScaledHeight();
         drawVisorPass(graphics, w, h, multiplyColor(t, red), 774, 0);
         int glow = glowColor(t);
         if ((glow & 0xFFFFFF) != 0) {
            drawVisorPass(graphics, w, h, glow, 1, 1);
         }
      }
   }

   /**
    * Draws one full-screen coloured quad with explicit GL blend factors.
    * Multiply: source RGB * destination RGB (sourceFactor=DST_COLOR, destFactor=ZERO).
    * Glow: source RGB + destination RGB (ONE, ONE).
    */
   private static void drawVisorPass(GuiGraphicsExtractor graphics, int w, int h, int argb, int srcFactor, int dstFactor) {
      if (w <= 0 || h <= 0) {
         return;
      }
      // Flush already queued vanilla GUI geometry so the framebuffer contains the rendered world.
      graphics.delegate().flush();
      int r = argb >> 16 & 0xFF;
      int g = argb >> 8 & 0xFF;
      int b = argb & 0xFF;
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(srcFactor, dstFactor, 1, 0);
      RenderSystem.disableCull();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      Matrix4f matrix = graphics.delegate().pose().last().pose();
      BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
      buffer.addVertex(matrix, 0.0F, 0.0F, 0.0F).setColor(r, g, b, 255);
      buffer.addVertex(matrix, 0.0F, (float)h, 0.0F).setColor(r, g, b, 255);
      buffer.addVertex(matrix, (float)w, (float)h, 0.0F).setColor(r, g, b, 255);
      buffer.addVertex(matrix, (float)w, 0.0F, 0.0F).setColor(r, g, b, 255);
      BufferUploader.drawWithShader(buffer.buildOrThrow());
      RenderSystem.enableCull();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
   }

   public static void fillGreenTint(GuiGraphicsExtractor graphics, int w, int h, float t) {
      if (!(t <= 0.005F)) {
         int rgb = multiplyColor(t, 0.0F) & 16777215;
         graphics.fill(0, 0, w, h, (int)(MthClamp(t, 0.0F) * 255.0F) << 24 | rgb);
         int glow = glowColor(t);
         if ((glow & 16777215) != 0) {
            graphics.fill(0, 0, w, h, glow);
         }
      }
   }

   private static float MthClamp(float t, float red) {
      return Math.max(0.0F, Math.min(1.0F, 0.16F * t + 0.10F * red));
   }

   private static int tintRgb(float t, float red) {
      int r = Math.max(0, Math.min(255, Math.round((1.0F - 0.45F * t) * (1.0F + 0.30F * red) * 255.0F)));
      int g = Math.max(0, Math.min(255, Math.round((1.0F + 0.12F * t) * (1.0F - 0.35F * red) * 255.0F)));
      int b = Math.max(0, Math.min(255, Math.round((1.0F - 0.35F * t) * (1.0F - 0.35F * red) * 255.0F)));
      return r << 16 | g << 8 | b;
   }

   public static int multiplyColor(float t, float red) {
      // 26.2 used a MULTIPLY_2X blend (result = 2 * src * dst) with half-brightness channels.
      // 1.21.1 only has a single DST_COLOR multiply pass, so use the full multiplier directly;
      // the previous half() values halved the whole framebuffer and produced a dark filter.
      int r = half((1.0F + -0.5F * t) * (1.0F + 0.35000002F * red));
      int g = half((1.0F + 0.14999998F * t) * (1.0F + -0.39999998F * red));
      int b = half((1.0F + -0.42000002F * t) * (1.0F + -0.45F * red));
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   public static int glowColor(float t) {
      int r = Math.round(6.0F * t);
      int g = Math.round(26.0F * t);
      int b = Math.round(10.0F * t);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   private static int half(float multiplier) {
      return Math.max(0, Math.min(255, Math.round(multiplier * 255.0F)));
   }
}
