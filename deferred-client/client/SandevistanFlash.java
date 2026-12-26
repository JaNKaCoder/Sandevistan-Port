package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.Optional;
import java.util.Random;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;

public final class SandevistanFlash {
   private static final int DURATION = 16;
   private static final int COLOR_START = 14745599;
   private static final int COLOR_MID = 3207423;
   private static final int COLOR_END = 2162528;
   private static final float SCREEN_PEAK = 0.85F;
   private static final float EDGE_PEAK = 1.0F;
   private static final ResourceLocation XRAY = ResourceLocation.fromNamespaceAndPath("sandevistan", "textures/gui/activation_xray.png");
   private static final float XRAY_PEAK = 0.95F;
   private static final float XRAY_HOLD = 0.35F;
   private static final float XRAY_ZOOM = 0.08F;
   private static int xrayW;
   private static int xrayH;
   private static int ticksLeft;
   private static boolean prevActive;
   private static long seed;

   private SandevistanFlash() {
   }

   public static void init() {
      HudElementRegistry.attachElementBefore(
         VanillaHudElements.CROSSHAIR, ResourceLocation.fromNamespaceAndPath("sandevistan", "activation_flash"), SandevistanFlash::render
      );
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)mc -> {
         boolean active = ClientSandevistanState.active;
         if (active && !prevActive) {
            ticksLeft = 16;
            seed = System.nanoTime();
            checkXray(mc);
         } else if (ticksLeft > 0) {
            ticksLeft--;
         }

         prevActive = active;
      });
   }

   private static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
      if (ticksLeft > 0) {
         float age = 16 - ticksLeft + deltaTracker.getGameTimeDeltaPartialTick(true);
         float t = Mth.clamp(age / 16.0F, 0.0F, 1.0F);
         float intensity = (float)Math.pow(1.0F - t, 2.2);
         int rgb = t < 0.35F ? lerpRgb(14745599, 3207423, t / 0.35F) : lerpRgb(3207423, 2162528, (t - 0.35F) / 0.65F);
         Minecraft mc = Minecraft.getInstance();
         int w = mc.getWindow().getGuiScaledWidth();
         int h = mc.getWindow().getGuiScaledHeight();
         RenderPipeline additive = RenderPipelines.GUI_TEXT_HIGHLIGHT;
         if (xrayW > 0 && t < 1.0F) {
            float fade = t < 0.35F ? 1.0F : 1.0F - (t - 0.35F) / 0.65F;
            fade = fade * fade * (3.0F - 2.0F * fade);
            int alpha = Math.round(255.0F * Mth.clamp(fade * 0.95F, 0.0F, 1.0F));
            if (alpha > 2) {
               float zoom = 1.0F + 0.08F * t;
               float cover = Math.max((float)w / xrayW, (float)h / xrayH) * zoom;
               int dw = Math.round(xrayW * cover);
               int dh = Math.round(xrayH * cover);
               graphics.blit(
                  RenderPipelines.GUI_TEXTURED, XRAY, (w - dw) / 2, (h - dh) / 2, 0.0F, 0.0F, dw, dh, xrayW, xrayH, xrayW, xrayH, alpha << 24 | 16777215
               );
            }
         }

         graphics.fill(additive, 0, 0, w, h, 0xFF000000 | scale(rgb, intensity * 0.85F));
         int edge = 0xFF000000 | scale(rgb, intensity * 1.0F);
         int band = Math.max(8, w / 6);
         edgeGlow(graphics, 0, 0, w, band, edge, true, false);
         edgeGlow(graphics, 0, h - band, w, h, edge, false, false);
         edgeGlow(graphics, 0, 0, band, h, edge, true, true);
         edgeGlow(graphics, w - band, 0, w, h, edge, false, true);
         if (t < 0.5F) {
            Random random = new Random(seed + (long)(age * 2.0F));

            for (int i = 0; i < 4; i++) {
               int y = random.nextInt(Math.max(1, h));
               int height = 1 + random.nextInt(4);
               graphics.fill(additive, 0, y, w, Math.min(h, y + height), 0xFF000000 | scale(14745599, intensity));
            }
         }
      }
   }

   private static void edgeGlow(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int edgeColor, boolean brightFirst, boolean vertical) {
      int size = vertical ? x1 - x0 : y1 - y0;
      int steps = 12;

      for (int i = 0; i < steps; i++) {
         float k = 1.0F - (float)i / steps;
         int a = brightFirst ? size * i / steps : size - size * (i + 1) / steps;
         int b = brightFirst ? size * (i + 1) / steps : size - size * i / steps;
         int color = 0xFF000000 | scale(edgeColor & 16777215, k * k / 1.5F);
         if (vertical) {
            graphics.fill(RenderPipelines.GUI_TEXT_HIGHLIGHT, x0 + a, y0, x0 + b, y1, color);
         } else {
            graphics.fill(RenderPipelines.GUI_TEXT_HIGHLIGHT, x0, y0 + a, x1, y0 + b, color);
         }
      }
   }

   private static void checkXray(Minecraft mc) {
      xrayH = 0;
      xrayW = 0;
      Optional<Resource> resource = mc.getResourceManager().getResource(XRAY);
      if (!resource.isEmpty()) {
         try (InputStream in = resource.get().open()) {
            NativeImage image = NativeImage.read(in);

            try {
               xrayW = image.getWidth();
               xrayH = image.getHeight();
            } catch (Throwable var8) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (image != null) {
               image.close();
            }
         } catch (Exception ignored) {
            xrayH = 0;
            xrayW = 0;
         }
      }
   }

   private static int lerpRgb(int a, int b, float k) {
      k = Mth.clamp(k, 0.0F, 1.0F);
      int r = Math.round((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * k);
      int g = Math.round((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * k);
      int bl = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * k);
      return r << 16 | g << 8 | bl;
   }

   private static int scale(int rgb, float k) {
      k = Mth.clamp(k, 0.0F, 1.0F);
      int r = Math.round((rgb >> 16 & 0xFF) * k);
      int g = Math.round((rgb >> 8 & 0xFF) * k);
      int b = Math.round((rgb & 0xFF) * k);
      return r << 16 | g << 8 | b;
   }
}
