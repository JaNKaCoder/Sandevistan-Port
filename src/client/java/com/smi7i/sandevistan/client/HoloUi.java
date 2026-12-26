package com.smi7i.sandevistan.client;

import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** Shared procedural holographic drawing helpers, adapted from the original 26.2 UI to 1.21.1 GuiGraphics. */
public final class HoloUi {
   public static final float TILT = -0.06F;
   public static final float GLOW = 0.22F;
   public static final float SCANLINES = 0.05F;

   /**
    * English/US-layout key label for HUD hints.
    *
    * <p>Vanilla's {@code getTranslatedKeyMessage()} asks GLFW for the character of the physical key
    * in the <em>current OS keyboard layout</em>: on a Russian layout the H key renders as "Р", the
    * R key as "К" and so on. Players then press the Latin lookalike (P instead of H, K instead of R),
    * triggering vanilla social interactions / cyberware screens instead of the mech ability. The
    * InputConstants key name is layout independent, so derive the label from it.</p>
    */
   public static String key(KeyMapping mapping) {
      if (mapping == null) {
         return "—";
      }
      String name = mapping.saveString();
      if (name.startsWith("key.keyboard.")) {
         String id = name.substring("key.keyboard.".length());
         if (id.length() == 1) {
            return id.toUpperCase(Locale.ROOT);
         }
         return switch (id) {
            case "left.shift" -> "LShift";
            case "right.shift" -> "RShift";
            case "left.control" -> "LCtrl";
            case "right.control" -> "RCtrl";
            case "left.alt" -> "LAlt";
            case "right.alt" -> "RAlt";
            case "caps.lock" -> "Caps";
            case "left.bracket" -> "[";
            case "right.bracket" -> "]";
            case "semicolon" -> ";";
            case "apostrophe" -> "'";
            case "grave.accent" -> "`";
            case "backslash" -> "\\";
            case "comma" -> ",";
            case "period" -> ".";
            case "slash" -> "/";
            case "minus" -> "-";
            case "equal" -> "=";
            case "page.up" -> "PgUp";
            case "page.down" -> "PgDn";
            default -> id.replace('.', ' ').toUpperCase(Locale.ROOT);
         };
      }
      if (name.startsWith("key.mouse.")) {
         return switch (name.substring("key.mouse.".length())) {
            case "left" -> "LMB";
            case "right" -> "RMB";
            case "middle" -> "MMB";
            default -> name.substring("key.mouse.".length()).toUpperCase(Locale.ROOT);
         };
      }
      return mapping.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
   }

   private HoloUi() {
   }

   public static void begin(GuiGraphics g, float px, float py, float tilt) {
      if (tilt == 0.0F) {
         return;
      }
      g.pose().pushPose();
      g.pose().translate(px, py, 0.0F);
      // Original 26.2 code applied Matrix3x2f(1, tilt, 0, 1, 0, 0). The same X-by-Y shear
      // in 4x4 form restores the slanted holographic perspective used by the HUD panels.
      org.joml.Matrix4f shear = new org.joml.Matrix4f();
      shear.m01(tilt);
      g.pose().mulPose(shear);
      g.pose().translate(-px, -py, 0.0F);
   }

   public static float flicker(long timeMs, int salt) {
      long slice = timeMs / 60L + salt * 31L;
      long h = slice * 2654435761L >>> 8;
      return (h & 63L) == 0L ? 0.55F : 0.92F + 0.08F * Mth.sin((float)timeMs / 180.0F + salt);
   }

   public static void panel(GuiGraphics g, int x0, int y0, int x1, int y1, int rgb, float alpha) {
      glow(g, x0, y0, x1, y1, rgb, 0.132F * alpha, 4);
      g.fill(x0, y0, x1, y1, argb(0.55F * alpha, darker(rgb)));
      scanlines(g, x0, y0, x1, y1, rgb, alpha);
      int border = argb(0.55F * alpha, rgb);
      g.fill(x0, y0, x1, y0 + 1, border);
      g.fill(x0, y1 - 1, x1, y1, border);
      g.fill(x0, y0, x0 + 1, y1, border);
      g.fill(x1 - 1, y0, x1, y1, border);
      int corner = argb(alpha, rgb);
      int c = 5;
      g.fill(x0 - 1, y0 - 1, x0 + c, y0 + 1, corner);
      g.fill(x0 - 1, y0 - 1, x0 + 1, y0 + c, corner);
      g.fill(x1 - c, y1 - 1, x1 + 1, y1 + 1, corner);
      g.fill(x1 - 1, y1 - c, x1 + 1, y1 + 1, corner);
   }

   public static void glow(GuiGraphics g, int x0, int y0, int x1, int y1, int rgb, float strength, int radius) {
      if (!(strength <= 0.005F)) {
         for (int i = 1; i <= radius; i++) {
            float k = strength * (1.0F - (float)(i - 1) / radius) / radius;
            g.fill(x0 - i, y0 - i, x1 + i, y1 + i, argb(k, rgb));
         }
      }
   }

   public static void scanlines(GuiGraphics g, int x0, int y0, int x1, int y1, int rgb, float alpha) {
      for (int y = y0 + 1; y < y1 - 1; y += 2) {
         g.fill(x0 + 1, y, x1 - 1, y + 1, argb(0.05F * alpha, rgb));
      }
   }

   public static void text(GuiGraphics g, Font font, String text, int x, int y, int rgb, float alpha) {
      int haze = argb(0.18F * alpha, rgb);
      g.drawString(font, text, x - 1, y, haze, false);
      g.drawString(font, text, x + 1, y, haze, false);
      g.drawString(font, text, x, y - 1, haze, false);
      g.drawString(font, text, x, y + 1, haze, false);
      g.drawString(font, text, x, y, argb(alpha, brighter(rgb)), false);
   }

   public static void centeredText(GuiGraphics g, Font font, String text, int cx, int y, int rgb, float alpha) {
      text(g, font, text, cx - font.width(text) / 2, y, rgb, alpha);
   }

   // Overloads used by the legacy HUD classes that still draw through the extraction-style adapter.
   public static void begin(com.smi7i.sandevistan.shim.GuiGraphicsExtractor g, float px, float py, float tilt) {
      if (tilt == 0.0F) {
         return;
      }
      g.pose().pushMatrix();
      g.pose().translate(px, py);
      g.pose().shearXByY(tilt);
      g.pose().translate(-px, -py);
   }

   public static void panel(com.smi7i.sandevistan.shim.GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int rgb, float alpha) {
      panel(g.delegate(), x0, y0, x1, y1, rgb, alpha);
   }

   public static void glow(com.smi7i.sandevistan.shim.GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int rgb, float strength, int radius) {
      glow(g.delegate(), x0, y0, x1, y1, rgb, strength, radius);
   }

   public static void scanlines(com.smi7i.sandevistan.shim.GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int rgb, float alpha) {
      scanlines(g.delegate(), x0, y0, x1, y1, rgb, alpha);
   }

   public static void text(com.smi7i.sandevistan.shim.GuiGraphicsExtractor g, Font font, String text, int x, int y, int rgb, float alpha) {
      text(g.delegate(), font, text, x, y, rgb, alpha);
   }

   public static void centeredText(com.smi7i.sandevistan.shim.GuiGraphicsExtractor g, Font font, String text, int cx, int y, int rgb, float alpha) {
      centeredText(g.delegate(), font, text, cx, y, rgb, alpha);
   }

   public static int argb(float alpha, int rgb) {
      return Mth.clamp(Math.round(alpha * 255.0F), 0, 255) << 24 | rgb & 16777215;
   }

   public static int scale(int rgb, float k) {
      k = Mth.clamp(k, 0.0F, 1.0F);
      return Math.round((rgb >> 16 & 0xFF) * k) << 16 | Math.round((rgb >> 8 & 0xFF) * k) << 8 | Math.round((rgb & 0xFF) * k);
   }

   private static int darker(int rgb) {
      return rgb >> 3 & 2039583;
   }

   private static int brighter(int rgb) {
      int r = Math.min(255, (rgb >> 16 & 0xFF) + 40);
      int g = Math.min(255, (rgb >> 8 & 0xFF) + 40);
      int b = Math.min(255, (rgb & 0xFF) + 40);
      return r << 16 | g << 8 | b;
   }
}
