package com.smi7i.sandevistan.mech;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MechVortex {
   public static final double RADIUS = 9.0;
   public static final int ORBIT_START = 12;
   public static final int SLAM = 72;
   public static final int END = 100;
   public static final int COOLDOWN = 400;
   public static final float DAMAGE = 16.0F;
   private static final double ORBIT_HEIGHT = 2.2;
   private static final double SPIN_FROM = 0.06;
   private static final double SPIN_TO = 0.32;
   private static final Map<UUID, List<MechVortex.Victim>> VICTIMS = new HashMap<>();
   private static final Map<UUID, Double> GROUND = new HashMap<>();
   static final Map<UUID, Integer> CD = new HashMap<>();

   private MechVortex() {
   }

   static void init() {
      PayloadTypeRegistry.playC2S().register(VortexPayload.TYPE, VortexPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(VortexPayload.TYPE, (payload, context) -> start(context.player()));
   }

   public static boolean isActive(Player player) {
      long s = (Long)player.getAttachedOrElse(ModAttachments.MECH_SKILL_START, 0L);
      return s > 0L && player.level().getGameTime() - s < 100L;
   }

   static void start(ServerPlayer player) {
      if (ModAttachments.hasMech(player)
         && player.isAlive()
         && !isActive(player)
         && !MechManager.isAttacking(player)
         && !MechManager.isEquipping(player)
         && !MechMeteor.isActive(player)
         && !MechSingularity.isActive(player)
         && !MechPush.isActive(player)
         && !CD.containsKey(player.getUUID())) {
         ServerLevel level = (ServerLevel)player.level();
         player.setAttached(ModAttachments.MECH_SKILL_START, level.getGameTime());
         GROUND.put(player.getUUID(), player.getY());
         MechManager.sound(level, player.position(), ModSounds.MECH_VORTEX, 3.0F, 1.0F);
         MechManager.sound(level, player.position(), ModSounds.BOOM_MOTION, 2.0F, 0.9F);
         MechManager.sound(level, player.position(), ModSounds.BOOM_THRUSTER, 1.6F, 0.8F);
         List<MechVortex.Victim> list = new ArrayList<>();
         Vec3 c = player.position();

         for (LivingEntity e : level.getEntitiesOfClass(
            LivingEntity.class, new AABB(c, c).inflate(9.0, 4.0, 9.0), ex -> ex != player && ex.isAlive() && !(ex instanceof ArmorStand) && !ex.isSpectator()
         )) {
            double dx = e.getX() - c.x;
            double dz = e.getZ() - c.z;
            double r = Math.sqrt(dx * dx + dz * dz);
            if (!(r > 9.0) && !(e instanceof ServerPlayer sp && sp.isCreative())) {
               list.add(new MechVortex.Victim(e.getUUID(), Math.max(2.8, Math.min(r, 7.5)), 2.2 + Math.random() * 1.6, Math.atan2(dz, dx)));
            }
         }

         VICTIMS.put(player.getUUID(), list);
      } else {
         MechManager.sync(player);
      }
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

      long s = (Long)player.getAttachedOrElse(ModAttachments.MECH_SKILL_START, 0L);
      if (s > 0L) {
         ServerLevel level = (ServerLevel)player.level();
         long age = level.getGameTime() - s;
         player.fallDistance = 0.0F;
         List<MechVortex.Victim> list = VICTIMS.getOrDefault(player.getUUID(), List.of());
         double groundY = GROUND.getOrDefault(player.getUUID(), player.getY());
         if (age >= 12L && age < 72L) {
            double k = (age - 12L) / 60.0;
            double angle = 0.06 * (age - 12L) + 0.13 * (age - 12L) * k;

            for (MechVortex.Victim v : list) {
               if (level.getEntity(v.id()) instanceof LivingEntity e && e.isAlive()) {
                  double a = v.angle0() + angle;
                  double r = v.radius() * (1.0 - 0.15 * k);
                  Vec3 target = new Vec3(
                     player.getX() + Math.cos(a) * r,
                     groundY + v.height() * Math.min(1.0, k * 3.0) + 0.4 * Math.sin(age * 0.3 + v.angle0()),
                     player.getZ() + Math.sin(a) * r
                  );
                  Vec3 vel = target.subtract(e.position()).scale(0.45);
                  if (vel.length() > 1.6) {
                     vel = vel.normalize().scale(1.6);
                  }

                  e.setDeltaMovement(vel);
                  e.hurtMarked = true;
                  e.fallDistance = 0.0F;
               }
            }
         }

         if (age == 72L) {
            MechManager.sound(level, new Vec3(player.getX(), groundY, player.getZ()), ModSounds.MECH_SLAM, 3.0F, 0.75F);
            MechManager.sound(level, new Vec3(player.getX(), groundY, player.getZ()), ModSounds.BOOM_PUNCH, 3.0F, 0.7F);
            MechManager.sound(level, new Vec3(player.getX(), groundY, player.getZ()), ModSounds.BOOM_COLLISION, 2.6F, 0.8F);
            GroundScar.circle(level, new Vec3(player.getX(), groundY, player.getZ()), 6.75, 1.2);

            for (MechVortex.Victim v : list) {
               if (level.getEntity(v.id()) instanceof LivingEntity e && e.isAlive()) {
                  e.setDeltaMovement(0.0, -3.0, 0.0);
                  e.hurtMarked = true;
                  e.fallDistance = 0.0F;
                  e.hurt(player.damageSources().playerAttack(player), MechManager.quarter(e));
               }
            }

            VICTIMS.remove(player.getUUID());
         }

         if (age >= 100L || !ModAttachments.hasMech(player) || !player.isAlive()) {
            player.setAttached(ModAttachments.MECH_SKILL_START, 0L);
            VICTIMS.remove(player.getUUID());
            GROUND.remove(player.getUUID());
            if (ModAttachments.hasMech(player)) {
               CD.put(player.getUUID(), 400);
            }

            MechManager.sync(player);
         }
      }
   }

   public static int cooldown(ServerPlayer player) {
      return CD.getOrDefault(player.getUUID(), 0);
   }

   private record Victim(UUID id, double radius, double height, double angle0) {
   }
}
