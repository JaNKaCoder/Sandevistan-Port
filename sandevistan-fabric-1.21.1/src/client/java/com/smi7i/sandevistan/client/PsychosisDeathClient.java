package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.PsychosisDeath;
import com.smi7i.sandevistan.shim.GuiGraphicsExtractor;
import com.smi7i.sandevistan.shim.HudElementRegistry;
import java.util.Random;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

/**
 * Client half of the cyberpsychosis death sequence: cinematic camera, body collapse animation
 * helpers, HUD corruption and input/camera locking.
 */
public final class PsychosisDeathClient {
   private static CameraType previousCamera;
   private static boolean cameraForced;
   private static long lastSoundAge = -1L;

   private PsychosisDeathClient() {
   }

   public static void init() {
      ClientTickEvents.END_CLIENT_TICK.register(PsychosisDeathClient::tick);
      HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("sandevistan", "psychosis_death_hud"), PsychosisDeathClient::renderHud);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> reset());
   }

   private static void reset() {
      Minecraft mc = Minecraft.getInstance();
      if (cameraForced && previousCamera != null) {
         mc.options.setCameraType(previousCamera);
      }
      cameraForced = false;
      previousCamera = null;
      lastSoundAge = -1L;
   }

   public static float ageSeconds(Player player, float partial) {
      if (player == null) {
         return -1.0F;
      }
      long s = (Long)player.getAttachedOrElse(ModAttachments.CYBERPSYCHOSIS_DEATH_START, 0L);
      if (s <= 0L) {
         return -1.0F;
      }
      long a = player.level().getGameTime() - s;
      if (a < 0L) {
         return -1.0F;
      }
      return (a + partial) / 20.0F;
   }

   public static boolean dying(Player player) {
      return player != null && ageSeconds(player, 0.0F) >= 0.0F;
   }

   public static float progress(Player player, float partial) {
      float age = ageSeconds(player, partial);
      return age < 0.0F ? 0.0F : Mth.clamp(age * 20.0F / PsychosisDeath.DURATION, 0.0F, 1.0F);
   }

   private static void tick(Minecraft mc) {
      LocalPlayer player = mc.player;
      boolean dying = player != null && player.isAlive() && dying(player);
      if (dying && !cameraForced) {
         previousCamera = mc.options.getCameraType();
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         cameraForced = true;
         lastSoundAge = -1L;
         if (mc.getCameraEntity() != player) {
            mc.setCameraEntity(player);
         }
      } else if (!dying && cameraForced) {
         if (previousCamera != null) {
            mc.options.setCameraType(previousCamera);
         }
         cameraForced = false;
         previousCamera = null;
         lastSoundAge = -1L;
      }

      if (dying && player != null) {
         float age = ageSeconds(player, mc.getTimer().getGameTimeDeltaPartialTick(true));
         long tick = (long)(age * 20.0F);
         if (lastSoundAge != tick) {
            lastSoundAge = tick;
            // Start/distortion/hollow cues are broadcast server-side by PsychosisDeath; the
            // flatline sting is local-only, played once as the body hits the ground.
            if (tick == 65L) {
               SandevistanSounds.play(mc, ModSounds.MECH_FLATLINE, 0.65F);
            }
         }
         if (mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         }
      }
   }

   /** Cinematic close orbit that shows the collapse without switching to first person. */
   public static double[] camera(float partial) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player == null || mc.level == null || !player.isAlive()) {
         return null;
      }
      float age = ageSeconds(player, partial);
      if (age < 0.0F) {
         return null;
      }
      Vec3 pos = player.getPosition(partial);
      float fall = smooth((age - 1.4F) / 1.4F);
      float angle = player.getYRot() + 42.0F + Math.min(age, 5.0F) * 16.0F;
      double dist = 3.1 + 0.25 * Math.min(age, 5.0F);
      Vec3 dir = Vec3.directionFromRotation(0.0F, angle);
      Vec3 target = pos.add(0.0, 1.35 - 0.55 * fall, 0.0);
      Vec3 cam = pos.add(dir.scale(dist)).add(0.0, 1.85 - 0.45 * fall, 0.0);
      BlockHitResult hit = mc.level.clip(new net.minecraft.world.level.ClipContext(target, cam, Block.VISUAL, Fluid.NONE, player));
      if (hit.getType() != Type.MISS) {
         cam = hit.getLocation().add(target.subtract(hit.getLocation()).normalize().scale(0.35));
      }
      Vec3 d = target.subtract(cam);
      double yaw = Math.toDegrees(Math.atan2(-d.x, d.z));
      double pitch = -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
      return new double[]{cam.x, cam.y, cam.z, yaw, pitch};
   }

   private static void renderHud(GuiGraphicsExtractor g, DeltaTracker delta) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player == null) {
         return;
      }
      float partial = delta.getGameTimeDeltaPartialTick(true);
      float age = ageSeconds(player, partial);
      if (age < 0.0F) {
         return;
      }
      int w = mc.getWindow().getGuiScaledWidth();
      int h = mc.getWindow().getGuiScaledHeight();
      long ms = System.currentTimeMillis();
      Random random = new Random(ms / 65L * 31L + 11L);
      int progress = Math.min(7, (int)(progress(player, partial) * 8.0F));

      // Subtle scanlines and chromatic edge bars; keep the middle readable so the collapse is visible.
      for (int y = (int)(ms / 35L) % 4; y < h; y += 4) {
         g.fill(0, y, w, y + 1, 0x22000000);
      }
      for (int i = 0; i < 5 + progress; i++) {
         int by = random.nextInt(Math.max(1, h));
         int bh = 1 + random.nextInt(3 + progress);
         int bx = random.nextInt(Math.max(1, w / 3));
         int bw = w / 4 + random.nextInt(Math.max(1, w / 2));
         int col = random.nextBoolean() ? 0x5500E08A : 0x55E83A4A;
         g.fill(bx, by, Math.min(w, bx + bw), Math.min(h, by + bh), col);
      }
      int edge = Math.max(1, w / 14);
      g.fill(0, 0, edge, h, (0x30 + progress * 6) << 24 | 0xB0001A);
      g.fill(w - edge, 0, w, h, (0x30 + progress * 6) << 24 | 0xB0001A);
      int top = Math.round(h * 0.075F);
      g.fill(0, 0, w, top, -16777216);
      g.fill(0, h - top, w, h, -16777216);

      float flick = HoloUi.flicker(ms, 71);
      int cx = w / 2;
      int cy = top + 22;
      String title = "КИБЕРПСИХОЗ";
      int tw = mc.font.width(title);
      float scale = 1.8F;
      g.pose().pushMatrix();
      g.pose().translate(cx - tw * scale * 0.5F, cy);
      g.pose().scale(scale, scale);
      int glitch = random.nextInt(3) - 1;
      HoloUi.text(g, mc.font, title, -2 + glitch, 0, 0xFF2A4A, 0.8F * flick);
      HoloUi.text(g, mc.font, title, 2 - glitch, 0, 0x18E08A, 0.85F * flick);
      g.pose().popMatrix();

      String sub = age > 3.3F ? "ЛИЧНОСТЬ НЕ ВОССТАНОВЛЕНА" : "СИНХРОНИЗАЦИЯ НАРУШЕНА";
      HoloUi.centeredText(g, mc.font, sub, cx, cy + 22, age > 3.3F ? 0xFF3A4A : 0x18E08A, 0.85F * flick);
      int barW = Math.min(220, w / 3);
      int barY = h - top - 18;
      g.fill(cx - barW / 2, barY, cx + barW / 2, barY + 4, 0x55101820);
      int fill = Math.round(barW * progress(player, partial));
      g.fill(cx - barW / 2, barY, cx - barW / 2 + fill, barY + 4, 0xFF3344);
      HoloUi.centeredText(g, mc.font, "СИГНАЛ ПИЛОТА ПОТЕРЯН", cx, barY - 12, 0xFF6A76, 0.7F * flick);
      if (progress >= 1.0F) {
         g.fill(0, 0, w, h, 0x66000000);
      }
   }

   private static float smooth(float x) {
      x = Mth.clamp(x, 0.0F, 1.0F);
      return x * x * (3.0F - 2.0F * x);
   }
}
