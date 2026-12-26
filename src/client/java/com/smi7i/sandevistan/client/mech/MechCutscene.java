package com.smi7i.sandevistan.client.mech;

import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.client.HoloUi;
import com.smi7i.sandevistan.client.SandevistanSounds;
import com.smi7i.sandevistan.mech.BoardPayload;
import com.smi7i.sandevistan.mech.MechSuitEntity;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import com.smi7i.sandevistan.shim.GuiGraphicsExtractor;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.player.Input;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class MechCutscene {
   private static final double CAM_FRONT = 5.6;
   private static final double CAM_SIDE = 5.0;
   private static final double CAM_HEIGHT = 0.3;
   private static final float CAM_ORBIT = 18.0F;
   private static final float CAM_DOLLY = 1.4F;
   public static final float CINE_FOV = 36.0F;
   private static final float SWAY_POS = 0.045F;
   private static final float SWAY_ROT = 0.7F;
   private static final double LOOK_HEIGHT = 1.45;
   private static final double STAND_DIST = 1.2;
   private static final float LETTERBOX = 0.11F;
   private static final float RED_TICKS = 30.0F;
   private static boolean active;
   private static int suitId;
   private static long start;
   private static Vec3 suitPos = Vec3.ZERO;
   private static float suitYaw;
   private static CameraType previousCamera;
   private static boolean pulled;
   private static boolean revealed;
   private static boolean struck;
   private static final float RAISE_BEFORE = 12.0F;

   private MechCutscene() {
   }

   public static void init() {
      ClientPlayNetworking.registerGlobalReceiver(BoardPayload.TYPE, (payload, context) -> begin(payload.suitId(), payload.start()));
      ClientTickEvents.START_CLIENT_TICK.register(MechCutscene::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> active = false);
   }

   public static boolean active() {
      return active;
   }

   public static boolean pulled() {
      return pulled;
   }

   private static float age(float partial) {
      Minecraft mc = Minecraft.getInstance();
      return mc.level == null ? 0.0F : (float)(mc.level.getGameTime() - start) + partial;
   }

   private static void begin(int id, long startTime) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.level.getEntity(id) instanceof MechSuitEntity suit) {
         active = true;
         suitId = id;
         start = startTime;
         suitPos = suit.position();
         suitYaw = suit.getYRot();
         struck = false;
         revealed = false;
         pulled = false;
         previousCamera = mc.options.getCameraType();
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      }
   }

   private static void end() {
      Minecraft mc = Minecraft.getInstance();
      if (!pulled && previousCamera != null) {
         mc.options.setCameraType(previousCamera);
      }

      active = false;
   }

   private static Vec3 front() {
      return Vec3.directionFromRotation(0.0F, suitYaw);
   }

   private static void tick(Minecraft mc) {
      if (active) {
         LocalPlayer player = mc.player;
         if (player != null && mc.level != null && player.isAlive()) {
            float age = age(0.0F);
            Entity suit = mc.level.getEntity(suitId);
            if (!pulled && age < 67.0F && !(suit instanceof MechSuitEntity)) {
               end();
            } else {
               if (!pulled) {
                  Vec3 stand = suitPos.add(front().scale(1.2));
                  double dx = stand.x - player.getX();
                  double dz = stand.z - player.getZ();
                  boolean walking = age < 40.0F && dx * dx + dz * dz > 0.09;
                  Vec3 look = walking ? stand : suitPos;
                  float wantYaw = (float)Math.toDegrees(Math.atan2(-(look.x - player.getX()), look.z - player.getZ()));
                  float yaw = player.getYRot() + Mth.clamp(Mth.wrapDegrees(wantYaw - player.getYRot()), -20.0F, 20.0F);
                  player.setYRot(yaw);
                  player.setYHeadRot(yaw);
                  player.setXRot(Mth.lerp(0.2F, player.getXRot(), walking ? 5.0F : 18.0F));
               }

               if (!struck && age >= 67.0F) {
                  struck = true;
                  MechShake.kick(3.0F);
               }

               if (!pulled && age >= 68.0F) {
                  pulled = true;
                  mc.getSoundManager().stop();
                  SandevistanSounds.play(mc, ModSounds.MECH_HOLLOW, 1.0F);
                  if (previousCamera != null) {
                     mc.options.setCameraType(previousCamera);
                  }
               }

               if (!revealed && age >= 96.0F) {
                  revealed = true;
                  SandevistanSounds.play(mc, ModSounds.MECH_EQUIP, 0.9F);
               }

               if (age >= 110.0F) {
                  end();
               }
            }
         } else {
            end();
         }
      }
   }

   public static float forwardAmount() {
      Minecraft mc = Minecraft.getInstance();
      if (active && !pulled && mc.player != null) {
         Vec3 stand = suitPos.add(front().scale(1.2));
         double dist = Math.sqrt(Math.pow(stand.x - mc.player.getX(), 2.0) + Math.pow(stand.z - mc.player.getZ(), 2.0));
         float age = age(0.0F);
         if (!(age >= 40.0F) && !(dist < 0.3)) {
            float startUp = smooth(age / 8.0F);
            float slowDown = (float)Mth.clamp(dist / 1.4, 0.3, 1.0);
            return 0.72F * startUp * slowDown;
         } else {
            return 0.0F;
         }
      } else {
         return 0.0F;
      }
   }

   public static Input forcedInput() {
      if (!active) {
         return null;
      } else {
         Minecraft mc = Minecraft.getInstance();
         if (!pulled && mc.player != null) {
            Vec3 stand = suitPos.add(front().scale(1.2));
            double dx = stand.x - mc.player.getX();
            double dz = stand.z - mc.player.getZ();
            boolean walking = age(0.0F) < 40.0F && dx * dx + dz * dz > 0.09;
            Input input = new Input();
            input.up = walking;
            input.forwardImpulse = walking ? 1.0F : 0.0F;
            return input;
         } else {
            return new Input();
         }
      }
   }

   public static double[] camera(float partial) {
      if (active && !pulled) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && mc.level != null) {
            float t = Mth.clamp(age(partial) / 68.0F, 0.0F, 1.0F);
            float ease = t * t * (3.0F - 2.0F * t);
            Vec3 f = front();
            Vec3 r = new Vec3(-f.z, 0.0, f.x);
            double ang = Math.toRadians(-9.0F + 18.0F * ease);
            double scale = 1.0 - 1.4F * ease / Math.hypot(5.6, 5.0);
            Vec3 off = f.scale(5.6).add(r.scale(5.0));
            off = new Vec3(off.x * Math.cos(ang) - off.z * Math.sin(ang), 0.0, off.x * Math.sin(ang) + off.z * Math.cos(ang)).scale(scale);
            Vec3 playerPos = mc.player.getPosition(partial);
            Vec3 target = playerPos.lerp(suitPos, 0.5).add(0.0, 1.45, 0.0);
            Vec3 cam = suitPos.add(off).add(0.0, 0.3 + 0.25 * ease, 0.0);
            HitResult hit = mc.level.clip(new ClipContext(target, cam, Block.VISUAL, Fluid.NONE, mc.player));
            if (hit.getType() != Type.MISS) {
               cam = hit.getLocation().add(target.subtract(hit.getLocation()).normalize().scale(0.25));
            }

            Vec3 d = target.subtract(cam);
            double yaw = Math.toDegrees(Math.atan2(-d.x, d.z));
            double pitch = -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
            double s = Util.getMillis() / 1000.0;
            cam = cam.add(
               0.045F * (Math.sin(s * 0.9) + 0.4 * Math.sin(s * 2.3)),
               0.03600000143051148 * Math.sin(s * 1.3 + 1.0),
               0.045F * (Math.cos(s * 0.7) + 0.4 * Math.sin(s * 1.9 + 2.0))
            );
            yaw += 0.7F * (Math.sin(s * 0.6) + 0.3 * Math.sin(s * 1.7));
            pitch += 0.4199999928474426 * Math.sin(s * 0.8 + 1.0);
            return new double[]{cam.x, cam.y, cam.z, yaw, pitch};
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static Float fov() {
      return active && !pulled ? 36.0F : null;
   }

   public static boolean knockPhase(float t) {
      return t >= 34.0F && t < 70.0F;
   }

   public static void knockPose(PlayerModel<?> m, float t) {
      float raise = smooth((t - 34.0F) / 8.0F);
      float lower = smooth((t - 60.0F) / 8.0F) * 0.3F;
      float k = raise * (1.0F - lower);
      if (!(k <= 0.0F)) {
         float knock = knockOffset(t - 46.0F) + knockOffset(t - 55.0F);
         m.rightArm.xRot = Mth.lerp(k, m.rightArm.xRot, -1.42F + knock);
         m.rightArm.yRot = Mth.lerp(k, m.rightArm.yRot, -0.2F);
         m.rightArm.zRot = Mth.lerp(k, m.rightArm.zRot, 0.06F);
         m.leftArm.xRot = Mth.lerp(k, m.leftArm.xRot, 0.12F);
         m.leftArm.yRot = Mth.lerp(k, m.leftArm.yRot, 0.0F);
         m.leftArm.zRot = Mth.lerp(k, m.leftArm.zRot, -0.1F);
         m.head.xRot = Mth.lerp(k * 0.6F, m.head.xRot, -0.1F);
         m.head.yRot = Mth.lerp(k * 0.4F, m.head.yRot, -0.12F);
      }
   }

   private static float knockOffset(float d) {
      if (d < -5.0F || d > 4.0F) {
         return 0.0F;
      } else if (d < 0.0F) {
         float u = (d + 5.0F) / 5.0F;
         return -0.4F * (float)Math.sin(u * Math.PI * 0.5) * (u < 0.8F ? 1.0F : (1.0F - u) / 0.2F);
      } else {
         return 0.07F * (float)Math.sin(d / 4.0F * Math.PI) * (1.0F - d / 4.0F);
      }
   }

   public static float silence() {
      if (active && pulled) {
         float age = age(0.0F);
         return age < 96.0F ? 1.0F : 1.0F - Mth.clamp((age - 96.0F) / 14.0F, 0.0F, 1.0F);
      } else {
         return 0.0F;
      }
   }

   public static void render(GuiGraphicsExtractor g, float partial) {
      if (active) {
         Minecraft mc = Minecraft.getInstance();
         int w = mc.getWindow().getGuiScaledWidth();
         int h = mc.getWindow().getGuiScaledHeight();
         float age = age(partial);
         int black = -16777216;
         if (age < 68.0F) {
            float red = smooth((age - 38.0F) / 30.0F);
            if (red > 0.0F) {
               float pulse = 0.85F + 0.15F * Mth.sin(age * 0.7F);
               g.fill(0, 0, w, h, HoloUi.argb(0.38F * red * pulse, 11534346));

               for (int i = 0; i < 8; i++) {
                  float a = 0.09F * red * (8 - i) / 8.0F;
                  int e = Math.round(h * 0.28F * (i + 1) / 8.0F);
                  int c = HoloUi.argb(a, 16715808);
                  g.fill(0, 0, w, e, c);
                  g.fill(0, h - e, w, h, c);
                  g.fill(0, 0, e, h, c);
                  g.fill(w - e, 0, w, h, c);
               }
            }

            float bars = smooth(age / 12.0F) * 0.11F * h;
            g.fill(0, 0, w, Math.round(bars), black);
            g.fill(0, h - Math.round(bars), w, h, black);
         } else if (age < 96.0F) {
            g.fill(0, 0, w, h, black);
         } else {
            float k = smooth((age - 96.0F) / 14.0F);
            int half = h / 2;
            int shift = Math.round(k * (half + 2));
            g.fill(0, 0, w, half - shift, black);
            g.fill(0, half + shift, w, h, black);
            int line = HoloUi.argb(0.9F * (1.0F - k), 3800938);
            if (half - shift > 0) {
               g.fill(0, half - shift - 1, w, half - shift, line);
            }

            if (half + shift < h) {
               g.fill(0, half + shift, w, half + shift + 1, line);
            }
         }
      }
   }

   private static float smooth(float x) {
      x = Mth.clamp(x, 0.0F, 1.0F);
      return x * x * (3.0F - 2.0F * x);
   }
}
