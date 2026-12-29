package com.smi7i.sandevistan.mech;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModSounds;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AllowDeath;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;

public final class MechDeath {
   public static final int DEATH = 125;

   private MechDeath() {
   }

   public static long startTime(Player p) {
      return (Long)p.getAttachedOrElse(ModAttachments.MECH_DEATH_START, 0L);
   }

   public static boolean isDying(Player p) {
      return startTime(p) > 0L;
   }

   static void init() {
      ServerLivingEntityEvents.ALLOW_DEATH.register((AllowDeath)(entity, source, amount) -> {
         if (entity instanceof ServerPlayer p) {
            if (com.smi7i.sandevistan.PsychosisDeath.isActive(p)) {
               return true;
            }
            long s = startTime(p);
            if (s > 0L) {
               return p.level().getGameTime() - s >= 125L;
            } else if (ModAttachments.hasMech(p) && !MechShowdown.isActive(p) && !source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
               p.setHealth(1.0F);
               p.setAttached(ModAttachments.MECH_DEATH_START, p.level().getGameTime());
               return false;
            } else {
               return true;
            }
         } else {
            return true;
         }
      });
   }

   static void tick(ServerPlayer player) {
      long s = startTime(player);
      if (s > 0L) {
         long a = player.level().getGameTime() - s;
         player.fallDistance = 0.0F;
         if (player.isAlive() && player.getHealth() < 1.0F) {
            player.setHealth(1.0F);
         }

         if (a == 44L || a == 68L) {
            MechManager.sound(player.serverLevel(), player.position(), ModSounds.MECH_SLAM, 2.2F, a == 44L ? 0.62F : 0.55F);
            MechManager.sound(player.serverLevel(), player.position(), ModSounds.MECH_LAND, 1.8F, 0.75F);
         }

         if (a == 88L) {
            MechManager.sound(player.serverLevel(), player.position(), ModSounds.MECH_LAND, 1.4F, 1.1F);
         }

         if (a >= 125L && player.isAlive()) {
            player.kill();
         }
      }
   }
}
