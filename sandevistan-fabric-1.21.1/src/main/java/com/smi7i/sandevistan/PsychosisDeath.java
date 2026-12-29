package com.smi7i.sandevistan;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Scripted death that follows a full (non-hack-induced) cyberpsychosis episode: the pilot loses
 * control for a few seconds, convulses, collapses, and finally dies.
 */
public final class PsychosisDeath {
   public static final int DURATION = 100;

   private PsychosisDeath() {
   }

   public static void init() {
      ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
         if (entity instanceof ServerPlayer p) {
            Long s = (Long)p.getAttached(ModAttachments.CYBERPSYCHOSIS_DEATH_START);
            if (s != null && s > 0L) {
               p.setAttached(ModAttachments.CYBERPSYCHOSIS_DEATH_START, 0L);
            }
         }
      });
   }

   public static long startTime(Player player) {
      return (Long)player.getAttachedOrElse(ModAttachments.CYBERPSYCHOSIS_DEATH_START, 0L);
   }

   public static boolean isActive(Player player) {
      return player != null && startTime(player) > 0L;
   }

   public static long age(Player player) {
      long s = startTime(player);
      return s > 0L ? player.level().getGameTime() - s : -1L;
   }

   public static boolean start(ServerPlayer player) {
      if (isActive(player)) {
         return false;
      }
      player.setAttached(ModAttachments.CYBERPSYCHOSIS_DEATH_START, player.level().getGameTime());
      player.setHealth(1.0F);
      player.fallDistance = 0.0F;
      ServerLevel level = player.serverLevel();
      level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PSYCHOSIS_START, SoundSource.PLAYERS, 1.0F, 0.82F);
      level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PSYCHOSIS_DISTORTION, SoundSource.PLAYERS, 0.9F, 0.75F);
      return true;
   }

   public static void tick(ServerPlayer player) {
      long s = startTime(player);
      if (s <= 0L) {
         return;
      }
      long a = age(player);
      if (a < 0L) {
         // Persisted from another world/save whose game time is behind: still finish the death.
         player.setAttached(ModAttachments.CYBERPSYCHOSIS_DEATH_START, 0L);
         if (player.isAlive()) {
            player.hurt(player.damageSources().fellOutOfWorld(), Float.MAX_VALUE);
         }
         return;
      }

      player.fallDistance = 0.0F;
      if (player.isAlive()) {
         if (player.getHealth() != 1.0F) {
            player.setHealth(1.0F);
         }
         Vec3 velocity = player.getDeltaMovement();
         if (velocity.x * velocity.x + velocity.z * velocity.z > 1.0E-6) {
            player.setDeltaMovement(0.0, Math.min(0.0, velocity.y), 0.0);
            player.hurtMarked = true;
         }
      }

      ServerLevel level = player.serverLevel();
      if (a == 10L || a == 40L || a == 70L) {
         level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PSYCHOSIS_DISTORTION, SoundSource.PLAYERS, 0.8F, 1.25F - a * 0.004F);
      }
      if (a == 55L) {
         level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.MECH_HOLLOW, SoundSource.PLAYERS, 0.7F, 1.0F);
      }
      if (a >= 15L && a < 85L && a % 5L == 0L) {
         level.sendParticles(
            ParticleTypes.ELECTRIC_SPARK,
            player.getX(),
            player.getY() + 1.0 + 0.15 * Math.sin(a * 0.6),
            player.getZ(),
            4,
            0.28,
            0.45,
            0.28,
            0.12
         );
         level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 0.8, player.getZ(), 2, 0.25, 0.35, 0.25, 0.02);
      }

      if (a >= DURATION && player.isAlive()) {
         player.kill();
      }
   }
}
