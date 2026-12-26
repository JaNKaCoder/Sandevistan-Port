package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.BlendFactor;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.ResourceLocation;

public class SandevistanHud {
   public static final float TINT_R = 0.5F;
   public static final float TINT_G = 1.15F;
   public static final float TINT_B = 0.58F;
   public static final float RED_R = 1.35F;
   public static final float RED_G = 0.6F;
   public static final float RED_B = 0.55F;
   public static final int GLOW_RGB = 399882;
   public static final BlendFunction MULTIPLY_2X = new BlendFunction(BlendFactor.DST_COLOR, BlendFactor.SRC_COLOR, BlendFactor.ZERO, BlendFactor.ONE);
   private static final RenderPipeline GUI_MULTIPLY_2X = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.GUI_SNIPPET})
         .withLocation(ResourceLocation.fromNamespaceAndPath("sandevistan", "pipeline/gui_multiply_2x"))
         .withColorTargetState(new ColorTargetState(MULTIPLY_2X))
         .build()
   );

   public static void init() {
      HudElementRegistry.addFirst(ResourceLocation.fromNamespaceAndPath("sandevistan", "green_tint"), SandevistanHud::render);
   }

   private static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
      if (IrisCompat.shadersActive()) {
         float partial = deltaTracker.getGameTimeDeltaPartialTick(true);
         if (ClientSandevistanState.anyFilter(partial)) {
            float t = ClientSandevistanState.tintForFrame(partial);
            float red = ClientSandevistanState.overheatForFrame(partial);
            Minecraft mc = Minecraft.getInstance();
            int w = mc.getWindow().getGuiScaledWidth();
            int h = mc.getWindow().getGuiScaledHeight();
            graphics.fill(GUI_MULTIPLY_2X, 0, 0, w, h, multiplyColor(t, red));
            int glow = glowColor(t);
            if ((glow & 16777215) != 0) {
               graphics.fill(RenderPipelines.GUI_TEXT_HIGHLIGHT, 0, 0, w, h, glow);
            }
         }
      }
   }

   public static void fillGreenTint(GuiGraphicsExtractor graphics, int w, int h, float t) {
      if (!(t <= 0.005F)) {
         graphics.fill(GUI_MULTIPLY_2X, 0, 0, w, h, multiplyColor(t, 0.0F));
         int glow = glowColor(t);
         if ((glow & 16777215) != 0) {
            graphics.fill(RenderPipelines.GUI_TEXT_HIGHLIGHT, 0, 0, w, h, glow);
         }
      }
   }

   public static int multiplyColor(float t, float red) {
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
      return Math.max(0, Math.min(255, Math.round(multiplier * 0.5F * 255.0F)));
   }
}
