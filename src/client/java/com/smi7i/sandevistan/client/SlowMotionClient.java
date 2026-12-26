package com.smi7i.sandevistan.client;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class SlowMotionClient {
   public static final float WORLD_SOUND_PITCH = 0.5F;
   private static final double INTERVAL_SMOOTHING = 0.25;
   private static long lastStepNanos = System.nanoTime();
   private static double intervalNanos = 1.0E9;

   private SlowMotionClient() {
   }

   static void onStep() {
      long now = System.nanoTime();
      long measured = now - lastStepNanos;
      if (measured > 200000000L && measured < 3000000000L) {
         intervalNanos = intervalNanos + (measured - intervalNanos) * 0.25;
      }

      lastStepNanos = now;
   }

   public static Float worldPartial() {
      if (!ClientZones.anyZone()) {
         return null;
      }

      double elapsed = System.nanoTime() - lastStepNanos;
      return (float)Mth.clamp(elapsed / intervalNanos, 0.0, 1.0);
   }

   public static boolean isSlowMotion() {
      return ClientZones.localInZone();
   }

   public static float partialFor(Entity entity, float vanillaPartial) {
      if (!(entity instanceof Player) && ClientZones.inZone(entity)) {
         Float slow = worldPartial();
         return slow != null ? slow : vanillaPartial;
      } else {
         return vanillaPartial;
      }
   }

   public static void init() {
   }
}
