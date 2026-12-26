package com.smi7i.sandevistan;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class KiroshiServer {
   private static final int SCANNER_STATE_TTL_TICKS = 45;
   private static final int ORACLE_MARK_TTL_TICKS = 300;
   private static final float SENTRY_RAM_REGEN_MULT = 1.25F;
   private static final float ORACLE_PRIORITY_DMG_MULT = 1.1F;
   private static final float BASILISK_CRIT_CHANCE = 0.2F;
   private static final float BASILISK_CRIT_MULT = 1.5F;
   private static final float BASILISK_LUNGE_CD_MULT = 0.8F;
   private static final Map<UUID, KiroshiServer.OpticsState> STATES = new HashMap<>();

   private KiroshiServer() {
   }

   public static void init() {
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> STATES.remove(handler.player.getUUID()));
   }

   @Nullable
   public static KiroshiType getType(@Nullable Player player) {
      return player == null ? null : KiroshiType.fromStack((ItemStack)player.getAttachedOrCreate(ModAttachments.HEAD_IMPLANT));
   }

   public static boolean hasAnyKiroshi(@Nullable Player player) {
      return getType(player) != null;
   }

   public static double getQuickhackRange(@Nullable Player player) {
      KiroshiType type = getType(player);
      return type != null ? type.quickhackRange : 18.5;
   }

   public static int getLungeCooldownTicks(@Nullable Player player, int baseTicks) {
      return getType(player) == KiroshiType.BASILISK ? Math.max(8, Math.round(baseTicks * 0.8F)) : baseTicks;
   }

   public static void onClientState(ServerPlayer player, boolean scannerActive, int priorityTargetId) {
      long now = player.level().getGameTime();
      KiroshiServer.OpticsState st = STATES.computeIfAbsent(player.getUUID(), k -> new KiroshiServer.OpticsState());
      st.scannerActive = scannerActive;
      st.scannerUntilTick = scannerActive ? now + 45L : 0L;
      if (priorityTargetId >= 0) {
         st.priorityTargetId = priorityTargetId;
         st.priorityUntilTick = now + 300L;
      } else if (getType(player) != KiroshiType.ORACLE) {
         st.priorityTargetId = -1;
         st.priorityUntilTick = 0L;
      }
   }

   public static float getRamRegenMultiplier(ServerPlayer player) {
      if (getType(player) != KiroshiType.SENTRY) {
         return 1.0F;
      } else {
         KiroshiServer.OpticsState st = STATES.get(player.getUUID());
         if (st != null && st.scannerActive) {
            long now = player.level().getGameTime();
            return now <= st.scannerUntilTick ? 1.25F : 1.0F;
         } else {
            return 1.0F;
         }
      }
   }

   public static float modifyMeleeDamage(ServerPlayer attacker, LivingEntity victim, DamageSource source, float amount) {
      if (!(amount <= 0.0F) && attacker != victim) {
         if (source.getDirectEntity() != attacker) {
            return amount;
         }

         if (!source.is(DamageTypeTags.IS_PROJECTILE)
            && !source.is(DamageTypeTags.IS_EXPLOSION)
            && !source.is(DamageTypeTags.IS_FIRE)
            && !source.is(DamageTypeTags.WITCH_RESISTANT_TO)) {
            KiroshiType type = getType(attacker);
            if (type == null) {
               return amount;
            }

            float out = amount;
            long now = attacker.level().getGameTime();
            if (type == KiroshiType.ORACLE) {
               KiroshiServer.OpticsState st = STATES.get(attacker.getUUID());
               if (st != null && st.priorityTargetId == victim.getId() && now <= st.priorityUntilTick) {
                  out *= 1.1F;
                  ServerLevel level = (ServerLevel)attacker.level();
                  level.sendParticles(
                     ParticleTypes.ENCHANTED_HIT, victim.getX(), victim.getY() + victim.getBbHeight() * 0.55, victim.getZ(), 6, 0.25, 0.25, 0.25, 0.05
                  );
               }
            }

            if (type == KiroshiType.BASILISK && attacker.getRandom().nextFloat() < 0.2F) {
               out *= 1.5F;
               ServerLevel level = (ServerLevel)attacker.level();
               level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY() + victim.getBbHeight() * 0.55, victim.getZ(), 14, 0.35, 0.35, 0.35, 0.14);
               level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.72F, 1.22F);
            }

            return out;
         } else {
            return amount;
         }
      } else {
         return amount;
      }
   }

   private static final class OpticsState {
      boolean scannerActive = false;
      long scannerUntilTick = 0L;
      int priorityTargetId = -1;
      long priorityUntilTick = 0L;
   }
}
