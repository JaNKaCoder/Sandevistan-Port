package com.smi7i.sandevistan.mech;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModSounds;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MechMeteor {
   public static final double HOVER = 5.0;
   public static final double RADIUS = 10.0;
   public static final int LAUNCH = 14;
   public static final int MAX_FLY = 240;
   public static final int AIM = 22;
   public static final int END = 50;
   public static final int COOLDOWN = 360;
   private static final Map<UUID, Integer> CD = new HashMap<>();
   private static final Map<UUID, Boolean> RELEASED = new HashMap<>();

   private MechMeteor() {
   }

   static void init() {
      PayloadTypeRegistry.playC2S().register(MeteorPayload.TYPE, MeteorPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(MeteorPayload.TYPE, (payload, context) -> {
         if (payload.action() == 0) {
            start(context.player());
         } else {
            drop(context.player());
         }
      });
   }

   public static long startTime(Player p) {
      return (Long)p.getAttachedOrElse(ModAttachments.MECH_METEOR_START, 0L);
   }

   public static long dropTime(Player p) {
      return (Long)p.getAttachedOrElse(ModAttachments.MECH_METEOR_DROP, 0L);
   }

   public static boolean isActive(Player p) {
      return startTime(p) > 0L;
   }

   public static boolean isHidden(Player p) {
      long s = startTime(p);
      return s > 0L && dropTime(p) <= 0L && p.level().getGameTime() - s >= 14L;
   }

   static void start(ServerPlayer player) {
      if (ModAttachments.hasMech(player)
         && player.isAlive()
         && !isActive(player)
         && !MechManager.isAttacking(player)
         && !MechManager.isEquipping(player)
         && !MechVortex.isActive(player)
         && !MechShowdown.isActive(player)
         && !MechSingularity.isActive(player)
         && !MechPush.isActive(player)
         && !CD.containsKey(player.getUUID())) {
         player.setAttached(ModAttachments.MECH_METEOR_START, player.level().getGameTime());
         player.setAttached(ModAttachments.MECH_METEOR_DROP, 0L);
         MechManager.sound(player.serverLevel(), player.position(), ModSounds.MECH_METEOR_LAUNCH, 2.5F, 1.0F);
         MechManager.sound(player.serverLevel(), player.position(), ModSounds.BOOM_TAKEOFF, 2.4F, 1.0F);
      } else {
         MechManager.sync(player);
      }
   }

   static void drop(ServerPlayer player) {
      long s = startTime(player);
      if (s > 0L && dropTime(player) <= 0L) {
         long age = player.level().getGameTime() - s;
         if (age < 14L) {
            RELEASED.put(player.getUUID(), true);
         } else {
            appear(player);
         }
      }
   }

   private static void appear(ServerPlayer player) {
      RELEASED.remove(player.getUUID());
      player.setAttached(ModAttachments.MECH_METEOR_DROP, player.level().getGameTime());
      player.setInvisible(false);
      MechManager.sound(player.serverLevel(), player.position(), ModSounds.MECH_METEOR_SLAM, 3.5F, 1.0F);
      MechManager.sound(player.serverLevel(), player.position(), ModSounds.BOOM_MOTION, 2.4F, 1.0F);
   }

   static void tick(ServerPlayer player) {
      Integer cd = CD.get(player.getUUID());
      if (cd != null) {
         if (cd <= 1) {
            CD.remove(player.getUUID());
         } else {
            CD.put(player.getUUID(), cd - 1);
         }

         if (cd <= 1 || cd % 20 == 0) {
            MechManager.sync(player);
         }
      }

      long s = startTime(player);
      if (s > 0L) {
         ServerLevel level = (ServerLevel)player.level();
         long now = level.getGameTime();
         long age = now - s;
         long d = dropTime(player);
         player.fallDistance = 0.0F;
         if (ModAttachments.hasMech(player) && player.isAlive()) {
            if (!player.getAbilities().mayfly) {
               player.getAbilities().mayfly = true;
               player.onUpdateAbilities();
            }

            if (d <= 0L) {
               if (age == 14L) {
                  MechManager.sound(level, player.position(), ModSounds.BOOM_WHOOSH, 2.4F, 1.1F);
                  MechManager.sound(level, player.position(), ModSounds.BOOM_WIND, 1.6F, 1.0F);
                  MechManager.sound(level, player.position(), ModSounds.BOOM_SONIC, 2.2F, 1.0F);
                  player.setInvisible(true);
                  if (RELEASED.containsKey(player.getUUID())) {
                     appear(player);
                  }
               } else if (age > 14L) {
                  player.setInvisible(true);
                  if (age >= 254L) {
                     appear(player);
                  }
               }
            } else {
               long since = now - d;
               if (since == 22L) {
                  slam(player);
               }

               if (since >= 50L) {
                  finish(player, true);
               }
            }
         } else {
            finish(player, false);
         }
      }
   }

   private static void slam(ServerPlayer player) {
      ServerLevel level = (ServerLevel)player.level();
      MechManager.sound(level, player.position(), ModSounds.BOOM_PUNCH, 3.4F, 0.75F);
      MechManager.sound(level, player.position(), ModSounds.BOOM_COLLISION, 3.0F, 0.7F);
      MechManager.sound(level, player.position(), ModSounds.BOOM_LAND, 3.4F, 0.8F);
      double gy = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(player.getX()), (int)Math.floor(player.getZ()));
      Vec3 c = new Vec3(player.getX(), gy, player.getZ());
      GroundScar.circle(level, c, 6.5, 1.4);

      for (LivingEntity e : level.getEntitiesOfClass(
         LivingEntity.class, new AABB(c, c).inflate(10.0, 6.0, 10.0), ex -> ex != player && ex.isAlive() && !(ex instanceof ArmorStand) && !ex.isSpectator()
      )) {
         double dx = e.getX() - c.x;
         double dz = e.getZ() - c.z;
         double r = Math.sqrt(dx * dx + dz * dz);
         if (!(r > 10.0 + e.getBbWidth() / 2.0F) && !(e instanceof ServerPlayer sp && sp.isCreative())) {
            float k = (float)(1.0 - 0.5 * r / 10.0);
            e.hurt(player.damageSources().playerAttack(player), MechManager.quarter(e) * 1.4F);
            Vec3 out = r > 0.01 ? new Vec3(dx / r, 0.0, dz / r) : Vec3.ZERO;
            e.push(out.x * 1.3 * k, 0.8 * k, out.z * 1.3 * k);
            e.hurtMarked = true;
         }
      }
   }

   private static void finish(ServerPlayer player, boolean cooldown) {
      player.setAttached(ModAttachments.MECH_METEOR_START, 0L);
      player.setAttached(ModAttachments.MECH_METEOR_DROP, 0L);
      player.setInvisible(false);
      RELEASED.remove(player.getUUID());
      if (!player.isCreative() && !player.isSpectator() && player.getAbilities().mayfly) {
         player.getAbilities().mayfly = false;
         player.getAbilities().flying = false;
         player.onUpdateAbilities();
      }

      if (cooldown && ModAttachments.hasMech(player)) {
         CD.put(player.getUUID(), 360);
      }

      MechManager.sync(player);
   }

   public static int cooldown(ServerPlayer player) {
      return CD.getOrDefault(player.getUUID(), 0);
   }
}
