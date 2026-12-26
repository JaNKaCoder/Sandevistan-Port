package com.smi7i.sandevistan.mech;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.SandevistanManager;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public final class MechShowdown {
   public static final int CUTSCENE = 300;
   public static final int RUN = 300;
   public static final int DEATH = 125;
   public static final int DEATH_START = 600;
   public static final int END = 725;
   public static final int DEATH_HIT = 44;
   public static final int DEATH_KNEE2 = 68;
   public static final int DEATH_ARMS = 88;
   public static final float CONTACT_DAMAGE = 3.0F;
   public static final int CONTACT_COOLDOWN = 10;
   private static final Map<UUID, Map<Integer, Integer>> HIT = new HashMap<>();
   public static final double CLONE_RANGE = 30.0;
   public static final double CLONE_SPEED = 0.3;
   public static final double CLONE_TURN = 0.2;
   public static final double CLONE_HOVER = 0.0;
   private static final int CLONE_DELAY = 6;
   private static final int CLONE_PASS = 9;
   private static final Map<UUID, MechShowdown.Clone[]> CLONES = new HashMap<>();
   private static final Random RNG = new Random();

   private MechShowdown() {
   }

   static void init() {
      PayloadTypeRegistry.playC2S().register(ShowdownPayload.TYPE, ShowdownPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(ShowdownClonesPayload.TYPE, ShowdownClonesPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(ShowdownPayload.TYPE, (payload, context) -> start(context.player()));
   }

   public static long age(Player player) {
      long s = (Long)player.getAttachedOrElse(ModAttachments.MECH_SHOWDOWN_START, 0L);
      return s > 0L ? player.level().getGameTime() - s : -1L;
   }

   public static boolean inCutscene(Player player) {
      long a = age(player);
      return a >= 0L && a < 300L;
   }

   public static boolean inRun(Player player) {
      long a = age(player);
      return a >= 300L && a < 600L;
   }

   public static boolean inDeath(Player player) {
      long a = age(player);
      return a >= 600L && a < 725L;
   }

   public static boolean isActive(Player player) {
      long a = age(player);
      return a >= 0L && a < 725L;
   }

   public static boolean available(Player player) {
      return ModAttachments.hasMech(player)
         && (Integer)player.getAttachedOrElse(ModAttachments.MECH_DOSES, 0) <= 0
         && !Boolean.TRUE.equals(player.getAttached(ModAttachments.MECH_SHOWDOWN_DONE));
   }

   static void start(ServerPlayer player) {
      if (available(player)
         && player.isAlive()
         && !isActive(player)
         && !MechManager.isAttacking(player)
         && !MechManager.isEquipping(player)
         && !MechVortex.isActive(player)
         && !MechMeteor.isActive(player)
         && !MechSingularity.isActive(player)
         && !MechPush.isActive(player)) {
         player.setAttached(ModAttachments.MECH_SHOWDOWN_START, player.level().getGameTime());
         player.setAttached(ModAttachments.MECH_SHOWDOWN_DONE, true);
         HIT.remove(player.getUUID());
      } else {
         MechManager.sync(player);
      }
   }

   static void tick(ServerPlayer player) {
      long a = age(player);
      if (a >= 0L) {
         player.fallDistance = 0.0F;
         if (a == 300L) {
            SandevistanManager.forceActive(player, 300);
            Vec3 side = Vec3.directionFromRotation(0.0F, player.getYRot() + 90.0F);
            MechShowdown.Clone[] cl = new MechShowdown.Clone[2];

            for (int i = 0; i < 2; i++) {
               cl[i] = new MechShowdown.Clone();
               cl[i].pos = player.position().add(side.scale(i == 0 ? 2.5 : -2.5));
            }

            CLONES.put(player.getUUID(), cl);
         }

         if (a >= 300L && a < 600L) {
            contactHits(player);
         } else {
            CLONES.remove(player.getUUID());
         }

         if (a == 644L || a == 668L) {
            MechManager.sound(player.serverLevel(), player.position(), ModSounds.MECH_SLAM, 2.2F, a == 644L ? 0.62F : 0.55F);
            MechManager.sound(player.serverLevel(), player.position(), ModSounds.MECH_LAND, 1.8F, 0.75F);
         }

         if (a == 688L) {
            MechManager.sound(player.serverLevel(), player.position(), ModSounds.MECH_LAND, 1.4F, 1.1F);
         }

         if (a >= 725L) {
            HIT.remove(player.getUUID());
            CLONES.remove(player.getUUID());
            if (player.isAlive()) {
               player.kill();
            }
         } else {
            if (!ModAttachments.hasMech(player) || !player.isAlive()) {
               player.setAttached(ModAttachments.MECH_SHOWDOWN_START, 0L);
               HIT.remove(player.getUUID());
            }
         }
      }
   }

   private static void contactHits(ServerPlayer player) {
      ServerLevel level = (ServerLevel)player.level();
      Map<Integer, Integer> hit = HIT.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
      hit.replaceAll((id, t) -> t - 1);
      hit.values().removeIf(t -> t <= 0);
      Vec3 vel = player.getDeltaMovement();

      for (LivingEntity e : level.getEntitiesOfClass(
         LivingEntity.class, player.getBoundingBox().inflate(0.45), ex -> ex != player && ex.isAlive() && !(ex instanceof ArmorStand) && !ex.isSpectator()
      )) {
         if (!hit.containsKey(e.getId())) {
            hit.put(e.getId(), 10);
            e.hurt(player.damageSources().playerAttack(player), MechManager.quarter(e));
            Vec3 away = e.position().subtract(player.position());
            away = new Vec3(away.x, 0.0, away.z);
            away = away.lengthSqr() > 1.0E-4 ? away.normalize() : new Vec3(vel.x, 0.0, vel.z).normalize();
            e.push(away.x * 0.9 + vel.x * 0.6, 0.35, away.z * 0.9 + vel.z * 0.6);
            e.hurtMarked = true;
            MechManager.sound(level, e.position(), ModSounds.MECH_HIT1, 1.0F, 1.4F);
            MechManager.sound(level, e.position(), ModSounds.BOOM_PUNCH, 1.1F, 1.3F);
            MechShowdown.Clone[] cl = CLONES.get(player.getUUID());
            if (cl != null) {
               for (int i = 0; i < cl.length; i++) {
                  if (cl[i].strikeId < 0 || cl[i].struck) {
                     cl[i].strikeId = e.getId();
                     cl[i].delay = 2 + 6 * i;
                     cl[i].struck = false;
                  }
               }
            }
         }
      }
   }

   private static void tickClones(ServerPlayer player) {
      MechShowdown.Clone[] cl = CLONES.get(player.getUUID());
      if (cl != null) {
         ServerLevel level = (ServerLevel)player.level();
         Vec3 home = player.position();
         double[] data = new double[cl.length * 4];

         for (int i = 0; i < cl.length; i++) {
            MechShowdown.Clone c = cl[i];
            Entity target = c.strikeId >= 0 ? level.getEntity(c.strikeId) : null;
            if (c.strikeId >= 0 && (target == null || !target.isAlive())) {
               c.strikeId = -1;
               target = null;
            }

            if (target != null && c.delay > 0) {
               c.delay--;
               target = null;
            }

            boolean passing = false;
            Vec3 desired;
            if (target != null && !c.struck) {
               Vec3 aim = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
               if (c.pos.distanceTo(aim) < 1.9) {
                  c.struck = true;
                  c.pass = 9;
                  if (target instanceof LivingEntity le) {
                     le.hurt(player.damageSources().playerAttack(player), MechManager.quarter(le));
                     Vec3 push = c.vel.lengthSqr() > 1.0E-4 ? c.vel.normalize() : Vec3.ZERO;
                     le.push(push.x * 0.9, 0.35, push.z * 0.9);
                     le.hurtMarked = true;
                  }

                  MechManager.sound(level, target.position(), ModSounds.MECH_HIT1, 1.0F, 1.5F);
               }

               desired = aim.subtract(c.pos);
            } else if (c.struck && c.pass > 0) {
               c.pass--;
               passing = true;
               desired = c.vel;
               if (c.pass == 0) {
                  c.strikeId = -1;
               }
            } else {
               if (c.goal == null || c.pos.distanceTo(c.goal) < 3.0 || c.goal.distanceTo(home) > 30.0) {
                  double ang = RNG.nextDouble() * Math.PI * 2.0;
                  double r = 6.0 + RNG.nextDouble() * 22.0;
                  c.goal = home.add(Math.cos(ang) * r, 0.0, Math.sin(ang) * r);
               }

               if (c.pos.distanceTo(home) > 30.0) {
                  c.goal = home;
               }

               desired = c.goal.subtract(c.pos);
            }

            desired = new Vec3(desired.x, 0.0, desired.z);
            if (desired.lengthSqr() > 1.0E-6) {
               desired = desired.normalize().scale(0.3);
            }

            c.vel = passing ? c.vel : c.vel.lerp(desired, 0.2);
            Vec3 next = c.pos.add(c.vel.x, 0.0, c.vel.z);
            int gy = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(next.x), Mth.floor(next.z));
            double y = c.pos.y + (gy + 0.0 - c.pos.y) * 0.5;
            c.pos = new Vec3(next.x, y, next.z);
            data[i * 4] = c.pos.x;
            data[i * 4 + 1] = c.pos.y;
            data[i * 4 + 2] = c.pos.z;
            data[i * 4 + 3] = c.vel.lengthSqr() > 1.0E-4 ? Math.toDegrees(Math.atan2(-c.vel.x, c.vel.z)) : player.getYRot();
         }

         ShowdownClonesPayload payload = new ShowdownClonesPayload(player.getId(), data);

         for (ServerPlayer p : PlayerLookup.around(level, home, 160.0)) {
            ServerPlayNetworking.send(p, payload);
         }
      }
   }

   private static final class Clone {
      Vec3 pos;
      Vec3 vel = Vec3.ZERO;
      Vec3 goal;
      int strikeId = -1;
      int delay;
      int pass;
      boolean struck;
   }
}
