package com.smi7i.sandevistan.client.mech;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.SandevistanManager;
import com.smi7i.sandevistan.client.Holo3D;
import com.smi7i.sandevistan.client.HoloUi;
import com.smi7i.sandevistan.client.SandevistanSounds;
import com.smi7i.sandevistan.mech.MechMeteor;
import com.smi7i.sandevistan.mech.MechPush;
import com.smi7i.sandevistan.mech.MechShowdown;
import com.smi7i.sandevistan.mech.MechSingularity;
import com.smi7i.sandevistan.mech.MechStatePayload;
import com.smi7i.sandevistan.mech.MechVortex;
import java.util.Locale;
import java.util.Random;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import com.smi7i.sandevistan.shim.GuiGraphicsExtractor;

public final class MechLifeHud {
   private static final int GREEN = 3800938;
   private static final int CYAN = 6022911;
   private static final int RED = 16722474;
   static int ticks;
   static int doses;
   static int attackCd;
   static int summonCd;
   static int dashCd;
   static int skillCd;
   static int meteorCd;
   static int dashCharges = 3;
   static long injectFlashAt;
   private static long flashMs = 900L;
   private static int flashColor = 3532890;
   static long dropShownAt;
   private static final long DROP_SHOW_MS = 11000L;
   private static final long DROP_FALL_MS = 2500L;
   private static final int ORANGE = 16738858;
   private static final int DROP_W = 230;
   private static final int DROP_H = 84;
   private static final float DROP_DIST = 1.45F;
   private static final float DROP_YAW = 8.0F;
   private static final float DROP_MARGIN = 0.16F;
   private static final int VOICE_DELAY = 22;
   private static int voiceDelay;
   private static Holo3D.Panel dropPanel;
   private static final float TINT_PER_DOSE = 0.055F;
   private static final long GLITCH_MS = 750L;
   private static final Random GR = new Random();
   static long lastInjectAt;

   public static void greenFlash(long durationMs) {
      colorFlash(3532890, durationMs);
   }

   public static void colorFlash(int rgb, long durationMs) {
      injectFlashAt = System.currentTimeMillis();
      flashMs = durationMs;
      flashColor = rgb;
   }

   private MechLifeHud() {
   }

   static void init() {
      ClientPlayNetworking.registerGlobalReceiver(MechStatePayload.TYPE, (payload, context) -> {
         ticks = payload.ticks();
         if (payload.doses() < doses && MechClient.localInMech()) {
            greenFlash(900L);
            lastInjectAt = System.currentTimeMillis();
         }

         doses = payload.doses();
         dashCharges = payload.dashCooldown() / 10000;
         dashCd = payload.dashCooldown() % 10000;
         skillCd = payload.skillCooldown();
         meteorCd = payload.meteorCooldown();
         MechSingularityClient.cooldown = payload.singularityCooldown();
         MechPushClient.cooldown = payload.pushCooldown();
         attackCd = payload.attackCooldown();
         Minecraft mc = Minecraft.getInstance();
         if (payload.summonCooldown() > summonCd + 100 && mc.player != null && mc.player.isAlive() && !MechClient.localInMech()) {
            showDrop();
         }

         summonCd = payload.summonCooldown();
      });
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)mc -> {
         if (mc.player != null && !mc.isPaused()) {
            if (ticks > 0 && MechClient.localInMech()) {
               ticks--;
            }

            if (attackCd > 0) {
               attackCd--;
            }

            if (summonCd > 0) {
               summonCd--;
            }

            if (dashCd > 0) {
               dashCd--;
            }

            if (skillCd > 0) {
               skillCd--;
            }

            if (meteorCd > 0) {
               meteorCd--;
            }

            if (voiceDelay > 0 && --voiceDelay == 0) {
               SandevistanSounds.play(mc, ModSounds.MECH_CALL_VOICE, 1.0F);
            }
         }
      });
   }

   public static void showDrop() {
      dropShownAt = System.currentTimeMillis();
      if (dropPanel != null) {
         dropPanel.remove();
      }

      dropPanel = Holo3D.add(0.0F, 0.0F, 1.45F, 8.0F, 4.0F, 0.0F, 230, 84, 220, MechLifeHud::drawDrop);
      dropPanel.hudMargin = 0.16F;
      SandevistanSounds.play(Minecraft.getInstance(), ModSounds.MECH_CALL_RING, 0.9F);
      voiceDelay = 22;
      dropPanel.hud = true;
      dropPanel.hudX = -1.0F;
      dropPanel.hudY = 1.0F;
   }

   private static void drawDrop(Holo3D.Canvas c, float alpha, long now) {
      long t = now - dropShownAt;
      if ((MechClient.localInMech() || MechCutscene.active()) && dropPanel != null) {
         dropPanel.remove();
         dropPanel = null;
      }

      Minecraft mc = Minecraft.getInstance();
      float a = Math.min(1.0F, alpha * 1.15F);
      c.brightText = true;
      c.glow(0.0F, 0.0F, 230.0F, 84.0F, 6022911, 0.7F * a, 8);
      c.fill(0.0F, 0.0F, 230.0F, 84.0F, HoloUi.argb(0.82F * a, 135708));
      c.panel(230.0F, 84.0F, 6022911, a);
      c.fill(0.0F, 0.0F, 230.0F, 15.0F, HoloUi.argb(0.35F * a, 6022911));
      float bs = 42.0F;
      float bx = 230.0F - bs - 7.0F;
      float by = 20.0F;
      float pulse = 0.75F + 0.25F * (float)Math.abs(Math.sin(now / 180.0));
      c.glow(bx, by, bx + bs, by + bs, 16738858, 0.6F * a * pulse, 6);
      c.fill(bx, by, bx + bs, by + bs, HoloUi.argb(0.95F * a * pulse, 13650460));
      c.fill(bx + 3.0F, by + 3.0F, bx + bs - 3.0F, by + 6.0F, HoloUi.argb(a, 16734810));
      c.fill(bx + 3.0F, by + bs - 6.0F, bx + bs - 3.0F, by + bs - 3.0F, HoloUi.argb(a, 16734810));
      c.centeredText("CALL", bx + bs / 2.0F, by + bs / 2.0F - 4.0F, 16777215, a, 1.0F);
      c.text("◆ ВХОДЯЩИЙ ВЫЗОВ: НЕИЗВЕСТНЫЙ", 6.0F, 4.0F, 16777215, a, 1.0F);
      String[] lines = new String[]{"Чум, костюм уже летит.", "Залезай внутрь — лучше", "момента не будет."};
      int chars = (int)(t / 28L);

      for (int i = 0; i < lines.length; i++) {
         String s = lines[i];
         int show = Math.max(0, Math.min(s.length(), chars));
         chars -= s.length();
         if (show > 0) {
            c.text(s.substring(0, show), 6.0F, 21 + i * 11, 15138303, a, 1.0F);
         }
      }

      float sy = 67.0F;
      if (t < 2500L) {
         float p = (float)t / 2500.0F;
         int meters = Math.round(25.0F * (1.0F - p) * (1.0F - p));
         c.text("▼ КОСТЮМ ПАДАЕТ  " + meters + " м", 6.0F, sy, 16732240, a, 1.0F);
         c.fill(6.0F, sy + 10.0F, 224.0F, sy + 13.0F, HoloUi.argb(0.4F * a, 4198416));
         c.glow(6.0F, sy + 10.0F, 6.0F + 218.0F * p, sy + 13.0F, 16722474, 0.5F * a, 3);
         c.fill(6.0F, sy + 10.0F, 6.0F + 218.0F * p, sy + 13.0F, HoloUi.argb(a, 16728128));
      } else {
         c.text("✔ КОСТЮМ НА МЕСТЕ  [" + HoloUi.key(mc.options.keyUse) + "]", 6.0F, sy, 7077772, a, 1.0F);
      }
   }

   static void renderHealth(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && MechClient.localInMech() && !MechShowdownClient.hideHud()) {
         long now = System.currentTimeMillis();
         float hp = mc.player.getHealth();
         float max = Math.max(1.0F, mc.player.getMaxHealth());
         float frac = Math.max(0.0F, Math.min(1.0F, hp / max));
         int sw = mc.getWindow().getGuiScaledWidth();
         int w = 200;
         int h = 24;
         int x0 = (sw - w) / 2;
         // At narrow logical resolutions the centred health frame would sit on top of the timer.
         // Keep the original top row when there is room and drop below it otherwise.
         int y0 = (sw - 200) / 2 < 204 ? 58 : 16;
         boolean low = frac < 0.25F;
         int color = low ? 16722474 : (frac < 0.5F ? 16756800 : 3800938);
         float alpha = HoloUi.flicker(now, 41) * (low ? 0.6F + 0.4F * (float)Math.abs(Math.sin(now / 150.0)) : 1.0F);
         HoloUi.begin(g, x0, y0, 0.0F);
         HoloUi.panel(g, x0, y0, x0 + w, y0 + h, color, alpha);
         HoloUi.text(g, mc.font, "КОСТЮМ", x0 + 5, y0 + 3, color, alpha);
         String num = Math.round(hp) + " / " + Math.round(max);
         HoloUi.text(g, mc.font, num, x0 + w - 5 - mc.font.width(num), y0 + 3, color, alpha);
         int segs = 25;
         int bx = x0 + 5;
         int by = y0 + 14;
         int bw = w - 10;
         int gap = 1;
         float segW = (float)(bw - gap * (segs - 1)) / segs;
         int lit = (int)Math.ceil(segs * frac);

         for (int i = 0; i < segs; i++) {
            int sx = bx + Math.round(i * (segW + gap));
            int ex = bx + Math.round(i * (segW + gap) + segW);
            boolean on = i < lit;
            g.fill(sx, by, ex, by + 5, HoloUi.argb(on ? 0.9F * alpha : 0.22F * alpha, on ? color : 1714730));
         }

         if (lit > 0) {
            HoloUi.glow(g, bx, by, bx + Math.round(bw * frac), by + 5, color, 0.22F * alpha, 2);
         }

         g.pose().popMatrix();
      }
   }

   static void render(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !MechShowdownClient.hideHud()) {
         if (MechClient.localInMech()) {
            long now = System.currentTimeMillis();
            boolean dying = ticks <= 0;
            int x0 = 20;
            int y0 = 18;
            int w = 172;
            int h = dying ? 44 : 34;
            int color = dying ? 16722474 : 3800938;
            float alpha = HoloUi.flicker(now, 11) * (dying ? 0.6F + 0.4F * (float)Math.abs(Math.sin(now / 160.0)) : 1.0F);
            HoloUi.begin(g, x0, y0, -0.06F);
            HoloUi.panel(g, x0, y0, x0 + w, y0 + h, color, alpha);
            int secs = (ticks + 19) / 20;
            String time = dying ? "0:00" : String.format(Locale.ROOT, "%d:%02d", secs / 60, secs % 60);
            HoloUi.text(g, mc.font, "КОСТЮМ  " + time, x0 + 5, y0 + 4, color, alpha);
            int bx = x0 + 5;
            int by = y0 + 16;
            int cell = 18;

            for (int i = 0; i < 5; i++) {
               boolean full = i < doses;
               int c = full ? 6022911 : 2109504;
               g.fill(bx + i * (cell + 3), by, bx + i * (cell + 3) + cell, by + 6, HoloUi.argb(full ? 0.9F * alpha : 0.5F * alpha, c));
               if (full) {
                  HoloUi.glow(g, bx + i * (cell + 3), by, bx + i * (cell + 3) + cell, by + 6, 6022911, 0.25F * alpha, 2);
               }
            }

            String key = HoloUi.key(MechClient.INJECT);
            HoloUi.text(g, mc.font, "[" + key + "] +0:45", bx + 5 * (cell + 3) + 2, by - 1, 6022911, 0.8F * alpha);
            if (dying) {
               HoloUi.text(g, mc.font, "ЖИЗНЕОБЕСПЕЧЕНИЕ ОТКАЗАЛО", x0 + 5, y0 + 30, 16722474, alpha);
            }

            g.pose().popMatrix();
            renderEject(g, mc, now);
         }
      }
   }

   static int dosesUsed() {
      return Math.max(0, 5 - doses);
   }

   private static void renderSyringeEffects(GuiGraphicsExtractor g, Minecraft mc) {
      if (MechClient.localInMech() && !MechShowdownClient.hideHud()) {
         int sw = mc.getWindow().getGuiScaledWidth();
         int sh = mc.getWindow().getGuiScaledHeight();
         long now = System.currentTimeMillis();
         int used = dosesUsed();
         if (used > 0) {
            float tint = 0.055F * used * (0.92F + 0.08F * (float)Math.sin(now / 700.0));
            g.fill(0, 0, sw, sh, HoloUi.argb(tint, 2875482));
         }

         long t = now - lastInjectAt;
         if (lastInjectAt > 0L && t < 750L) {
            float k = 1.0F - (float)t / 750.0F;
            GR.setSeed(now / 45L);
            int strips = 6 + 3 * used;

            for (int i = 0; i < strips; i++) {
               if (!(GR.nextFloat() > 0.55F + 0.4F * k)) {
                  int y = GR.nextInt(sh);
                  int h = 1 + GR.nextInt(6);
                  int x = GR.nextInt(sw / 2) - sw / 4;
                  int w = sw / 3 + GR.nextInt(sw);
                  int col = GR.nextInt(3) == 0 ? 16777215 : (GR.nextBoolean() ? 3800938 : 2097104);
                  g.fill(x, y, x + w, y + h, HoloUi.argb((0.15F + 0.35F * GR.nextFloat()) * k, col));
               }
            }

            if (GR.nextFloat() < 0.7F * k) {
               String[] words = new String[]{
                  "DOSE_INJECTED",
                  "NEURO.SYNC ++",
                  "0x" + Integer.toHexString(GR.nextInt(1048575)).toUpperCase(),
                  "BLOOD.CHEM ▲",
                  "СИНХРОНИЗАЦИЯ " + used + "/5"
               };
               String s = words[GR.nextInt(words.length)];
               HoloUi.text(g, mc.font, s, GR.nextInt(Math.max(1, sw - 120)), GR.nextInt(Math.max(1, sh - 20)), 3800938, 0.8F * k);
            }
         }

         boolean showdownSpent = Boolean.TRUE.equals(mc.player.getAttached(ModAttachments.MECH_SHOWDOWN_DONE));
         if (used >= 5 && !showdownSpent) {
            GR.setSeed(now / 55L);

            for (int i = 0; i < 4 + GR.nextInt(5); i++) {
               if (!(GR.nextFloat() > 0.45F)) {
                  int y = GR.nextInt(sh);
                  int hh = 1 + GR.nextInt(4);
                  int x = GR.nextInt(sw) - sw / 3;
                  int ww = sw / 4 + GR.nextInt(sw / 2);
                  g.fill(x, y, x + ww, y + hh, HoloUi.argb(0.12F + 0.25F * GR.nextFloat(), GR.nextBoolean() ? 3800938 : 16722512));
               }
            }

            long cycle = now % 2600L;
            if (cycle < 260L) {
               float k = 1.0F - (float)cycle / 260.0F;
               GR.setSeed(now / 35L);

               for (int i = 0; i < 14; i++) {
                  int y = GR.nextInt(sh);
                  int hh = 2 + GR.nextInt(14);
                  int col = new int[]{16719936, 2154751, 3800938, 16777215}[GR.nextInt(4)];
                  g.fill(0, y, sw, y + hh, HoloUi.argb((0.15F + 0.3F * GR.nextFloat()) * k, col));
               }

               g.fill(0, 0, sw, sh, HoloUi.argb(0.12F * k, GR.nextBoolean() ? 16711728 : 65376));
               String[] err = new String[]{"NEURAL OVERLOAD", "SYNC 100%", "ONE LAST SHOWDOWN", "ПОСЛЕДНИЙ БОЙ ДОСТУПЕН", "[K]"};

               for (int i = 0; i < 3; i++) {
                  HoloUi.text(
                     g,
                     mc.font,
                     err[GR.nextInt(err.length)],
                     GR.nextInt(Math.max(1, sw - 140)),
                     GR.nextInt(Math.max(1, sh - 20)),
                     GR.nextBoolean() ? 16724048 : 3800938,
                     0.85F * k
                  );
               }
            }
         }

         if (showdownSpent) {
            used = 0;
         }

         int segs = 20;
         int segH = 4;
         int gap = 2;
         int bw = 10;
         int bh = segs * (segH + gap);
         int bx = sw - 150 - 10 - 14 - bw;
         int by = sh - 10 - bh;
         if (by < 20) {
            by = 20;
         }

         float fill = used / 5.0F;
         int lit = Math.round(segs * fill);
         float pulse = 0.8F + 0.2F * (float)Math.sin(now / 300.0);
         HoloUi.glow(g, bx - 1, by - 1, bx + bw + 1, by + bh + 1, 6022911, 0.12F, 3);

         for (int i = 0; i < segs; i++) {
            int y1 = by + bh - (i + 1) * (segH + gap);
            boolean on = i < lit;
            g.fill(bx, y1, bx + bw, y1 + segH, HoloUi.argb(on ? 0.85F * pulse : 0.2F, on ? 6022911 : 932416));
            if (on) {
               HoloUi.glow(g, bx, y1, bx + bw, y1 + segH, 6022911, 0.18F * pulse, 2);
            }
         }
      }
   }

   static void renderInjectFlash(GuiGraphicsExtractor g) {
      renderSyringeEffects(g, Minecraft.getInstance());
      if (injectFlashAt != 0L) {
         long t = System.currentTimeMillis() - injectFlashAt;
         if (t > flashMs) {
            injectFlashAt = 0L;
         } else {
            float k = t < 80L ? (float)t / 80.0F : 1.0F - (float)(t - 80L) / (float)(flashMs - 80L);
            k *= k;
            Minecraft mc = Minecraft.getInstance();
            int sw = mc.getWindow().getGuiScaledWidth();
            int sh = mc.getWindow().getGuiScaledHeight();
            g.fill(0, 0, sw, sh, HoloUi.argb(0.55F * k, flashColor));
            int edge = sh / 5;

            for (int i = 0; i < 6; i++) {
               float a = 0.12F * k * (6 - i) / 6.0F;
               int e = edge * (i + 1) / 6;
               g.fill(0, 0, sw, e, HoloUi.argb(a, flashColor));
               g.fill(0, sh - e, sw, sh, HoloUi.argb(a, flashColor));
            }
         }
      }
   }

   private static void renderEject(GuiGraphicsExtractor g, Minecraft mc, long now) {
      if (MechClient.ejectHeld > 0) {
         float p = Math.min(1.0F, MechClient.ejectHeld / 30.0F);
         int sw = mc.getWindow().getGuiScaledWidth();
         int sh = mc.getWindow().getGuiScaledHeight();
         int w = 170;
         int h = 34;
         int x0 = (sw - w) / 2;
         int y0 = sh / 2 + 24;
         float alpha = 0.75F + 0.25F * (float)Math.abs(Math.sin(now / 90.0));
         HoloUi.begin(g, x0, y0, -0.06F);
         HoloUi.panel(g, x0, y0, x0 + w, y0 + h, 16722474, alpha);
         HoloUi.text(g, mc.font, "КОСТЮМ СНИМАЕТСЯ...", x0 + 5, y0 + 4, 16722474, alpha);
         HoloUi.text(g, mc.font, "ПИЛОТ НЕ ВЫЖИВЕТ", x0 + 5, y0 + 15, 16756912, 0.8F * alpha);
         int by = y0 + h - 7;
         g.fill(x0 + 5, by, x0 + w - 5, by + 3, HoloUi.argb(0.35F * alpha, 2099208));
         int fw = Math.round((w - 10) * p);
         if (fw > 0) {
            g.fill(x0 + 5, by, x0 + 5 + fw, by + 3, HoloUi.argb(0.95F * alpha, 16722474));
            HoloUi.glow(g, x0 + 5, by, x0 + 5 + fw, by + 3, 16722474, 0.3F * alpha, 2);
         }

         g.pose().popMatrix();
      }
   }

   static void renderAbilities(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !MechShowdownClient.hideHud()) {
         long now = System.currentTimeMillis();
         int sw = mc.getWindow().getGuiScaledWidth();
         int sh = mc.getWindow().getGuiScaledHeight();
         float alpha = HoloUi.flicker(now, 23);
         // Leave enough room for the longest ability name plus its right-aligned status.
         int w = Math.max(150, Math.min(180, sw - 16));
         int x0 = sw - w - 10;
         if (MechClient.localInMech()) {
            int h = 136;
            int y0 = sh - h - 10;
            HoloUi.begin(g, x0, y0, 0.06F);
            HoloUi.panel(g, x0, y0, x0 + w, y0 + h, 3800938, alpha);
            HoloUi.text(g, mc.font, "КОСТЮМ: СПОСОБНОСТИ", x0 + 5, y0 + 4, 3800938, alpha);
            boolean attacking = MechClient.localAttacking();
            float atk = attacking ? 0.0F : 1.0F - attackCd / 240.0F;
            String atkState = attacking ? "БЬЁТ" : (attackCd > 0 ? String.format(Locale.ROOT, "%dс", (attackCd + 19) / 20) : "ГОТОВА");
            ability(g, mc, x0 + 5, y0 + 16, w - 10, "[" + HoloUi.key(MechClient.ATTACK) + "] АТАКА", atkState, atk, attacking ? 16722474 : 3800938, alpha);
            float dose = doses / 5.0F;
            ability(g, mc, x0 + 5, y0 + 31, w - 10, "[" + HoloUi.key(MechClient.INJECT) + "] ШПРИЦ", doses + "/5", dose, 6022911, alpha);
            float dash = (dashCharges + (dashCharges < 3 && dashCd > 0 ? 1.0F - dashCd / 60.0F : 0.0F)) / 3.0F;
            String dashState = dashCharges >= 3 ? "ГОТОВ" : String.format(Locale.ROOT, "%.1fс", dashCd / 20.0F);
            ability(
               g,
               mc,
               x0 + 5,
               y0 + 46,
               w - 10,
               "[" + HoloUi.key(MechClient.DASH) + "] РЫВОК (" + dashCharges + ")",
               dashState,
               dash,
               dashCharges > 0 ? 3800938 : 16722474,
               alpha
            );
            boolean vortex = MechVortex.isActive(mc.player);
            float sk = vortex ? 0.0F : 1.0F - skillCd / 400.0F;
            ability(
               g,
               mc,
               x0 + 5,
               y0 + 61,
               w - 10,
               "[" + HoloUi.key(MechClient.VORTEX) + "] ВИХРЬ",
               vortex ? "АКТИВЕН" : (skillCd > 0 ? String.format(Locale.ROOT, "%dс", (skillCd + 19) / 20) : "ГОТОВ"),
               sk,
               vortex ? 16722474 : 6022911,
               alpha
            );
            boolean meteor = MechMeteor.isActive(mc.player);
            float mt = meteor ? 0.0F : 1.0F - meteorCd / 360.0F;
            ability(
               g,
               mc,
               x0 + 5,
               y0 + 76,
               w - 10,
               "[" + HoloUi.key(MechClient.METEOR) + "] МЕТЕОР (держать)",
               meteor ? "АКТИВЕН" : (meteorCd > 0 ? String.format(Locale.ROOT, "%dс", (meteorCd + 19) / 20) : "ГОТОВ"),
               mt,
               meteor ? 16722474 : 6022911,
               alpha
            );
            boolean sing = MechSingularity.isActive(mc.player);
            int sCd = MechSingularityClient.cooldown;
            float sf = sing ? 0.0F : 1.0F - sCd / 1800.0F;
            ability(
               g,
               mc,
               x0 + 5,
               y0 + 91,
               w - 10,
               "[" + HoloUi.key(MechSingularityClient.KEY) + "] СИНГУЛЯРНОСТЬ",
               sing ? "!!!" : (sCd > 0 ? String.format(Locale.ROOT, "%dс", (sCd + 19) / 20) : "ГОТОВА"),
               sf,
               sing ? 12607743 : (sCd > 0 ? 6978176 : 11563263),
               alpha
            );
            boolean done = Boolean.TRUE.equals(mc.player.getAttached(ModAttachments.MECH_SHOWDOWN_DONE));
            boolean ready = MechShowdown.available(mc.player);
            boolean live = MechShowdown.isActive(mc.player);
            float pulseK = 0.6F + 0.4F * (float)Math.abs(Math.sin(now / 220.0));
            boolean pushing = MechPush.isActive(mc.player);
            int pCd = MechPushClient.cooldown;
            ability(
               g,
               mc,
               x0 + 5,
               y0 + 106,
               w - 10,
               "[" + HoloUi.key(MechPushClient.KEY) + "] МАГНИТ",
               pushing ? "ТЯНЕТ" : (pCd > 0 ? String.format(Locale.ROOT, "%dс", (pCd + 19) / 20) : "ГОТОВ"),
               pushing ? 0.0F : 1.0F - pCd / 400.0F,
               pushing ? 16722474 : 16736368,
               alpha
            );
            ability(
               g,
               mc,
               x0 + 5,
               y0 + 121,
               w - 10,
               "[" + HoloUi.key(MechClient.SHOWDOWN) + "] ПОСЛЕДНИЙ БОЙ",
               live ? "!!!" : (done ? "ПОТРАЧЕН" : (ready ? "ГОТОВ" : dosesUsed() + "/5")),
               done ? 0.0F : dosesUsed() / 5.0F,
               !ready && !live ? 6978176 : 16762938,
               alpha * (ready ? pulseK : 1.0F)
            );
            g.pose().popMatrix();
         } else {
            int h = 30;
            int y0 = sh - h - 10;
            if (!SandevistanManager.hasAnySandevistan(mc.player)) {
               return;
            }

            boolean ready = summonCd <= 0;
            int color = ready ? 3800938 : 6022911;
            HoloUi.begin(g, x0, y0, 0.06F);
            HoloUi.panel(g, x0, y0, x0 + w, y0 + h, color, alpha * (ready ? 0.7F + 0.3F * (float)Math.abs(Math.sin(now / 400.0)) : 1.0F));
            float charge = 1.0F - summonCd / 600.0F;
            ability(
               g,
               mc,
               x0 + 5,
               y0 + 6,
               w - 10,
               "[" + HoloUi.key(MechClient.SUMMON) + "] ВЫЗОВ КОСТЮМА",
               ready ? "ГОТОВ" : String.format(Locale.ROOT, "%dс", (summonCd + 19) / 20),
               charge,
               color,
               alpha
            );
            g.pose().popMatrix();
         }
      }
   }

   static void renderMeteorHud(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && MechMeteor.isHidden(mc.player)) {
         long now = System.currentTimeMillis();
         int sw = mc.getWindow().getGuiScaledWidth();
         int sh = mc.getWindow().getGuiScaledHeight();
         long s = MechMeteor.startTime(mc.player);
         float age = (float)(mc.level.getGameTime() - s - 14L);
         float in = Math.min(1.0F, age / 8.0F);
         int green = 3800938;

         for (int i = 0; i < 14; i++) {
            float a = in * 0.05F * (14 - i) / 14.0F;
            int c = HoloUi.argb(a, 204812);
            int m = i * 3;
            g.fill(0, m, sw, m + 3, c);
            g.fill(0, sh - m - 3, sw, sh - m, c);
            g.fill(m, 0, m + 3, sh, c);
            g.fill(sw - m - 3, 0, sw - m, sh, c);
         }

         for (int y = 0; y < sh; y += 4) {
            g.fill(0, y, sw, y + 1, HoloUi.argb(0.035F * in, green));
         }

         int sweep = (int)(now / 6L % (sh + 40)) - 20;
         g.fill(0, sweep, sw, sweep + 2, HoloUi.argb(0.08F * in, green));
         Random r = new Random(7L);

         for (int i = 0; i < 26; i++) {
            float ang = r.nextFloat() * (float) Math.PI * 2.0F;
            float speed = 0.6F + r.nextFloat() * 0.8F;
            float ph = ((float)now / 1000.0F * speed + r.nextFloat()) % 1.0F;
            float d0 = 0.55F + 0.5F * ph;
            float d1 = d0 + 0.08F + 0.06F * speed;
            float cx = sw / 2.0F;
            float cy = sh / 2.0F;
            float rx = sw * 0.5F;
            float ry = sh * 0.5F;
            int x0 = (int)(cx + Math.cos(ang) * rx * d0);
            int y0 = (int)(cy + Math.sin(ang) * ry * d0);
            int x1 = (int)(cx + Math.cos(ang) * rx * d1);
            int y1 = (int)(cy + Math.sin(ang) * ry * d1);
            int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
            int col = HoloUi.argb(0.35F * in * (1.0F - ph), 13172696);

            for (int k = 0; k <= steps; k += 2) {
               int x = x0 + (x1 - x0) * k / Math.max(1, steps);
               int y = y0 + (y1 - y0) * k / Math.max(1, steps);
               g.fill(x, y, x + 1, y + 1, col);
            }
         }

         int cx = sw / 2;
         int cy = sh / 2;
         int b = 14;
         int l = 6;
         int bc = HoloUi.argb(0.7F * in, green);
         g.fill(cx - b, cy - b, cx - b + l, cy - b + 1, bc);
         g.fill(cx - b, cy - b, cx - b + 1, cy - b + l, bc);
         g.fill(cx + b - l, cy - b, cx + b, cy - b + 1, bc);
         g.fill(cx + b - 1, cy - b, cx + b, cy - b + l, bc);
         g.fill(cx - b, cy + b - 1, cx - b + l, cy + b, bc);
         g.fill(cx - b, cy + b - l, cx - b + 1, cy + b, bc);
         g.fill(cx + b - l, cy + b - 1, cx + b, cy + b, bc);
         g.fill(cx + b - 1, cy + b - l, cx + b, cy + b, bc);
         float left = 1.0F - Math.max(0.0F, age) / 240.0F;
         int w = 180;
         int x0 = (sw - w) / 2;
         int y0 = sh - 78;
         float fl = HoloUi.flicker(now, 41) * in;
         HoloUi.centeredText(g, mc.font, "◇ МАСКИРОВКА ◇", sw / 2, y0, green, fl);
         HoloUi.centeredText(g, mc.font, "отпусти [" + HoloUi.key(MechClient.METEOR) + "] — удар", sw / 2, y0 + 11, 12124104, 0.75F * fl);
         g.fill(x0, y0 + 24, x0 + w, y0 + 27, HoloUi.argb(0.35F * in, 663568));
         int fw = Math.round(w * Math.max(0.0F, left));
         if (fw > 0) {
            int col = left < 0.25F && now / 150L % 2L == 0L ? 16724040 : green;
            g.fill(x0, y0 + 24, x0 + fw, y0 + 27, HoloUi.argb(0.9F * in, col));
            HoloUi.glow(g, x0, y0 + 24, x0 + fw, y0 + 27, col, 0.3F * in, 2);
         }
      }
   }

   private static void ability(GuiGraphicsExtractor g, Minecraft mc, int x, int y, int w, String name, String state, float fill, int color, float alpha) {
      HoloUi.text(g, mc.font, name, x, y, color, alpha);
      HoloUi.text(g, mc.font, state, x + w - mc.font.width(state), y, color, alpha);
      int by = y + 10;
      g.fill(x, by, x + w, by + 3, HoloUi.argb(0.35F * alpha, 1056800));
      int fw = Math.round(w * Math.max(0.0F, Math.min(1.0F, fill)));
      if (fw > 0) {
         g.fill(x, by, x + fw, by + 3, HoloUi.argb(0.9F * alpha, color));
         HoloUi.glow(g, x, by, x + fw, by + 3, color, 0.25F * alpha, 2);
      }
   }
}
