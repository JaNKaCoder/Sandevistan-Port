package com.smi7i.sandevistan.client;

import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;

public final class SandevistanCooldownPopup {
   private static final int LIFETIME = 32;
   private static final int RED = 16726602;
   private static final int WIDTH = 170;
   private static final int HEIGHT = 40;
   private static Holo3D.Panel panel;

   private SandevistanCooldownPopup() {
   }

   public static void init() {
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)mc -> {
         if (panel != null && !ClientSandevistanState.recharging()) {
            panel.remove();
            panel = null;
         }
      });
   }

   public static void show() {
      if (panel != null) {
         panel.remove();
      }

      panel = Holo3D.add(0.0F, -0.32F, 1.3F, 0.0F, 12.0F, 0.0F, 170, 40, 32, SandevistanCooldownPopup::draw);
   }

   private static void draw(Holo3D.Canvas c, float alpha, long timeMs) {
      c.panel(170.0F, 40.0F, 16726602, alpha);
      c.centeredText("!! ИМПЛАНТ ОСТЫВАЕТ !!", 85.0F, 6.0F, 16726602, alpha, 1.0F);
      String time = String.format(Locale.ROOT, "ГОТОВ ЧЕРЕЗ %.1f с", ClientSandevistanState.cooldownSecondsLeft());
      c.centeredText(time, 85.0F, 17.0F, 16756912, 0.85F * alpha, 1.0F);
      float bx0 = 10.0F;
      float bx1 = 160.0F;
      float by = 31.0F;
      c.fill(bx0, by, bx1, by + 3.0F, HoloUi.argb(0.4F * alpha, 4198416));
      float fill = (bx1 - bx0) * ClientSandevistanState.cooldownProgress();
      c.glow(bx0, by, bx0 + fill, by + 3.0F, 16726602, 0.25F * alpha, 3);
      c.fill(bx0, by, bx0 + fill, by + 3.0F, HoloUi.argb(alpha, 16726602));
   }
}
