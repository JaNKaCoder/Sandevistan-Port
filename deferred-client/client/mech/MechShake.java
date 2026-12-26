package com.smi7i.sandevistan.client.mech;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.smi7i.sandevistan.client.ClientSandevistanState;
import com.smi7i.sandevistan.client.ClientZones;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class MechShake {
   public static final float OWN_STEP = 0.9F;
   public static final float NEAR_STEP = 1.1F;
   public static final float FAR_DISTANCE = 18.0F;
   private static final float DECAY = 9.0F;
   private static float strength;
   private static long lastMs;
   private static float seed;
   private static float rumbleAmp;
   private static long rumbleStart;
   private static long rumbleMs;

   private MechShake() {
   }

   public static void onStep(Player p, float weight) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         if (p == mc.player ? !ClientSandevistanState.active && !ClientSandevistanState.psychosis() : !ClientZones.isActive(p.getId())) {
            float add;
            if (p == mc.player) {
               add = 0.9F * weight;
            } else {
               double dist = p.distanceTo(mc.player);
               if (dist >= 18.0) {
                  return;
               }

               float k = 1.0F - (float)(dist / 18.0);
               add = 1.1F * weight * k * k;
            }

            strength = Math.min(2.5F, Math.max(strength, add) + add * 0.3F);
            seed = (float)(Math.random() * 100.0);
         }
      }
   }

   public static void rumble(float amount, float seconds) {
      rumbleAmp = Math.max(rumbleAmp, amount);
      rumbleStart = Util.getMillis();
      rumbleMs = (long)(seconds * 1000.0F);
   }

   public static void kick(float amount) {
      strength = Math.min(4.0F, strength + amount);
      seed = (float)(Math.random() * 100.0);
   }

   public static void explosion(Vec3 at) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         double dist = mc.player.position().distanceTo(at);
         if (!(dist > 40.0)) {
            float k = 1.0F - (float)(dist / 40.0);
            strength = Math.min(4.0F, strength + 3.5F * k * k);
            seed = (float)(Math.random() * 100.0);
         }
      }
   }

   public static void apply(PoseStack poseStack) {
      long now = Util.getMillis();
      float dt = lastMs == 0L ? 0.0F : Math.min(0.1F, (float)(now - lastMs) / 1000.0F);
      lastMs = now;
      strength = strength * (float)Math.exp(-9.0F * dt);
      float t = (float)now / 1000.0F;
      if (rumbleMs > 0L && now - rumbleStart < rumbleMs) {
         float k = 1.0F - (float)(now - rumbleStart) / (float)rumbleMs;
         float a = rumbleAmp * k * k;
         poseStack.mulPose(Axis.XP.rotationDegrees(Mth.sin(t * 17.0F) * a + Mth.sin(t * 29.0F) * a * 0.4F));
         poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 13.0F + 1.0F) * a * 0.8F));
         poseStack.mulPose(Axis.YP.rotationDegrees(Mth.sin(t * 11.0F + 2.0F) * a * 0.4F));
      }

      if (!(strength < 0.01F)) {
         poseStack.mulPose(Axis.XP.rotationDegrees(Mth.sin(t * 47.0F + seed) * strength));
         poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 39.0F + seed * 2.0F) * strength * 0.6F));
         poseStack.mulPose(Axis.YP.rotationDegrees(Mth.sin(t * 31.0F + seed * 3.0F) * strength * 0.3F));
      }
   }
}
