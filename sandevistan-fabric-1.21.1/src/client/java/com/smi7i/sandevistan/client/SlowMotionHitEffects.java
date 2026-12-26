package com.smi7i.sandevistan.client;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SlowMotionHitEffects {
   private static final int SPARKS = 6;
   private static final double SPARK_SPEED = 0.45;
   private static final Random R = new Random();

   private SlowMotionHitEffects() {
   }

   public static void onAttack(Player player, Entity target) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && player == mc.player) {
         if (ClientSandevistanState.active || ClientSandevistanState.psychosis()) {
            AABB box = target.getBoundingBox();
            Vec3 center = box.getCenter();
            Vec3 toPlayer = player.getEyePosition().subtract(center).normalize();
            Vec3 hit = center.add(toPlayer.scale(Math.min(box.getXsize(), box.getZsize()) * 0.5)).add(0.0, box.getYsize() * 0.15, 0.0);
            Vec3 away = toPlayer.scale(-1.0);
            HitBurst.spawn(hit, away);

            for (int i = 0; i < 6; i++) {
               Vec3 dir = away.add(R.nextGaussian() * 0.7, R.nextGaussian() * 0.5 + 0.2, R.nextGaussian() * 0.7).normalize();
               double speed = 0.45 * (0.4 + R.nextDouble() * 0.6);
               mc.level.addParticle(ParticleTypes.CRIT, hit.x, hit.y, hit.z, dir.x * speed, dir.y * speed, dir.z * speed);
            }
         }
      }
   }
}
