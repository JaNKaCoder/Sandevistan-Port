package com.smi7i.sandevistan.client;

import java.util.function.Supplier;

public final class HoloToast {
   private static final int WIDTH = 190;
   private static final int HEIGHT = 32;
   private static final int LIFETIME = 34;
   private static Holo3D.Panel panel;

   private HoloToast() {
   }

   public static void show(String title, Supplier<String> subtitle, int rgb) {
      if (panel != null) {
         panel.remove();
      }

      panel = Holo3D.add(0.0F, -0.32F, 1.3F, 0.0F, 12.0F, 0.0F, 190, 32, 34, (c, alpha, timeMs) -> {
         c.panel(190.0F, 32.0F, rgb, alpha);
         c.centeredText(title, 95.0F, 6.0F, rgb, alpha, 1.0F);
         c.centeredText(subtitle.get(), 95.0F, 18.0F, 13691104, 0.85F * alpha, 1.0F);
      });
   }
}
