package com.smi7i.sandevistan.mech;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModSounds;
import com.smi7i.sandevistan.SandevistanManager;
import java.util.HashMap;
import java.util.Map;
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
import org.jetbrains.annotations.Nullable;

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
         if (a == 260L) {
            // The scream at the end of the cutscene activates the Sandevistan.
            SandevistanManager.forceActive(player, 340);
         }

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
            tickClones(player);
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
         }
      }
   }

   private static void tickClones(ServerPlayer player) {
      MechShowdown.Clone[] cl = CLONES.get(player.getUUID());
      if (cl != null) {
         ServerLevel level = (ServerLevel)player.level();
         Vec3 home = player.position();
         Vec3 side = Vec3.directionFromRotation(0.0F, player.getYRot() + 90.0F);
         Vec3 pvel = player.getDeltaMovement();
         double playerSpeed = Math.sqrt(pvel.x * pvel.x + pvel.z * pvel.z);
         // Clones shadow the pilot at just under the pilot's boosted speed instead of outpacing them.
         double chaseSpeed = Mth.clamp(playerSpeed * 0.96, 0.16, CLONE_SPEED);
         double followSpeed = Mth.clamp(playerSpeed * 0.93, 0.09, CLONE_SPEED);
         double[] data = new double[cl.length * 4];

         for (int i = 0; i < cl.length; i++) {
            MechShowdown.Clone c = cl[i];
            if (c.hitCooldown > 0) {
               c.hitCooldown--;
            }

            LivingEntity target = null;
            if (c.targetId >= 0) {
               Entity existing = level.getEntity(c.targetId);
               if (existing instanceof LivingEntity le
                  && le != player
                  && le.isAlive()
                  && !le.isSpectator()
                  && le.distanceToSqr(c.pos) <= 36.0 * 36.0) {
                  target = le;
               } else {
                  c.targetId = -1;
               }
            }

            if (target == null || --c.retarget <= 0) {
               target = nearestTarget(level, player, c.pos);
               c.targetId = target == null ? -1 : target.getId();
               c.retarget = 10;
            }

            boolean chasing = target != null;
            Vec3 desired;
            if (target != null) {
               Vec3 aim = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
               if (c.hitCooldown <= 0 && c.pos.distanceTo(aim) < 1.9) {
                  target.hurt(player.damageSources().playerAttack(player), MechManager.quarter(target));
                  Vec3 push = c.vel.lengthSqr() > 1.0E-4 ? c.vel.normalize() : target.position().subtract(c.pos).normalize();
                  target.push(push.x * 0.9, 0.35, push.z * 0.9);
                  target.hurtMarked = true;
                  MechManager.sound(level, target.position(), ModSounds.MECH_HIT1, 1.0F, 1.5F);
                  MechManager.sound(level, target.position(), ModSounds.BOOM_PUNCH, 0.9F, 1.35F);
                  c.hitCooldown = 9;
                  c.targetId = -1;
                  c.retarget = 0;
               }

               desired = aim.subtract(c.pos);
            } else {
               // No mobs nearby: shadow the owner instead of wandering randomly.
               Vec3 follow = home.add(side.scale(i == 0 ? 2.2 : -2.2));
               desired = follow.subtract(c.pos);
               if (desired.lengthSqr() < 0.25) {
                  desired = Vec3.ZERO;
               }
            }

            desired = new Vec3(desired.x, 0.0, desired.z);
            if (desired.lengthSqr() > 1.0E-6) {
               // Match the player's boosted running speed rather than outpacing the pilot.
               desired = desired.normalize().scale(chasing ? chaseSpeed : followSpeed);
            }

            c.vel = c.vel.lerp(desired, chasing ? 0.24 : 0.16);
            Vec3 next = c.pos.add(c.vel.x, 0.0, c.vel.z);
            if (next.distanceToSqr(home) > 36.0 * 36.0) {
               Vec3 pull = home.subtract(c.pos);
               pull = pull.lengthSqr() > 1.0E-4 ? pull.normalize().scale(Math.max(followSpeed, 0.22)) : Vec3.ZERO;
               c.vel = c.vel.lerp(pull, 0.5);
               next = c.pos.add(c.vel.x, 0.0, c.vel.z);
            }

            int gy = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(next.x), Mth.floor(next.z));
            double y = Math.abs(gy - c.pos.y) > 3.0 ? gy : c.pos.y + (gy - c.pos.y) * 0.5;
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

   @Nullable
   private static LivingEntity nearestTarget(ServerLevel level, ServerPlayer owner, Vec3 from) {
      double range = 30.0;
      Vec3 center = from.add(0.0, 1.0, 0.0);
      LivingEntity best = null;
      double bestDistance = range * range;

      for (LivingEntity candidate : level.getEntitiesOfClass(
         LivingEntity.class,
         owner.getBoundingBox().inflate(range, 8.0, range),
         ex -> ex != owner && !(ex instanceof Player) && !(ex instanceof ArmorStand) && ex.isAlive() && !ex.isSpectator()
      )) {
         double distance = candidate.distanceToSqr(center);
         if (distance <= bestDistance) {
            bestDistance = distance;
            best = candidate;
         }
      }

      return best;
   }

   private static final class Clone {
      Vec3 pos;
      Vec3 vel = Vec3.ZERO;
      int targetId = -1;
      int retarget;
      int hitCooldown;
   }
}
