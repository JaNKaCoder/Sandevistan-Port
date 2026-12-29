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
   public static final int CONTACT_COOLDOWN = 16;
   private static final Map<UUID, Map<Integer, Integer>> HIT = new HashMap<>();
   public static final double CLONE_RANGE = 30.0;
   public static final double CLONE_SPEED = 0.42;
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
      net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
         if (entity instanceof ServerPlayer p) {
            Long s = (Long)p.getAttached(ModAttachments.MECH_SHOWDOWN_START);
            if (s != null && s > 0L) {
               p.setAttached(ModAttachments.MECH_SHOWDOWN_START, 0L);
            }
         }
      });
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
      long s = (Long)player.getAttachedOrElse(ModAttachments.MECH_SHOWDOWN_START, 0L);
      long a = age(player);
      if (s > 0L && a < 0L) {
         // Persisted showdown timestamp from another world/save whose game time is behind:
         // the scripted death is still owed, so finish it instead of letting the player escape.
         player.setAttached(ModAttachments.MECH_SHOWDOWN_START, 0L);
         if (player.isAlive()) {
            player.kill();
         }
         return;
      }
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
               cl[i].yaw = player.getYRot();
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
            } else {
               // Clear the persisted deadline once the scripted death has happened so the
               // respawned player does not immediately die again.
               player.setAttached(ModAttachments.MECH_SHOWDOWN_START, 0L);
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
            hit.put(e.getId(), CONTACT_COOLDOWN);
            if (e.hurt(player.damageSources().playerAttack(player), MechManager.quarter(e))) {
               Vec3 away = e.position().subtract(player.position());
               away = new Vec3(away.x, 0.0, away.z);
               away = away.lengthSqr() > 1.0E-4 ? away.normalize() : new Vec3(vel.x, 0.0, vel.z).normalize();
               e.push(away.x * 0.5 + vel.x * 0.25, 0.22, away.z * 0.5 + vel.z * 0.25);
               e.hurtMarked = true;
               MechManager.sound(level, e.position(), ModSounds.MECH_HIT1, 1.0F, 1.4F);
               MechManager.sound(level, e.position(), ModSounds.BOOM_PUNCH, 1.1F, 1.3F);
            }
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
         // Clones must keep up with the boosted pilot and reach mobs quickly.
         double chaseSpeed = Mth.clamp(playerSpeed * 1.12, 0.30, CLONE_SPEED);
         double followSpeed = Mth.clamp(playerSpeed * 1.08, 0.24, CLONE_SPEED);
         double[] data = new double[cl.length * 4];

         for (int i = 0; i < cl.length; i++) {
            MechShowdown.Clone c = cl[i];
            if (c.hitCooldown > 0) {
               c.hitCooldown--;
            }
            if (c.ignoreTicks > 0) {
               c.ignoreTicks--;
            }

            LivingEntity target = null;
            if (c.targetId >= 0) {
               Entity existing = level.getEntity(c.targetId);
               if (existing instanceof LivingEntity le
                  && le != player
                  && le.isAlive()
                  && !le.isSpectator()
                  && horizontalDistSqr(le, c.pos) <= 36.0 * 36.0
                  && Math.abs(le.getY() - c.pos.y) <= 3.5) {
                  target = le;
               } else {
                  c.targetId = -1;
                  c.chaseTicks = 0;
               }
            }

            if (target == null || --c.retarget <= 0) {
               LivingEntity next = nearestTarget(level, player, c.pos, c.ignoreId, c.ignoreTicks > 0);
               int nextId = next == null ? -1 : next.getId();
               if (nextId != c.targetId) {
                  c.chaseTicks = 0;
               }
               target = next;
               c.targetId = nextId;
               c.retarget = 6;
            }

            Vec3 desired;
            float lookYaw = Float.NaN;
            if (target != null) {
               double dx = target.getX() - c.pos.x;
               double dz = target.getZ() - c.pos.z;
               double hdistSqr = dx * dx + dz * dz;
               double reach = 1.5 + target.getBbWidth() * 0.65;
               boolean inReach = hdistSqr <= reach * reach && Math.abs(target.getY() - c.pos.y) <= 3.0;
               if (hdistSqr > 1.0E-4) {
                  lookYaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
               }

               if (inReach && c.hitCooldown <= 0) {
                  boolean damaged = target.hurt(player.damageSources().playerAttack(player), MechManager.quarter(target));
                  if (damaged) {
                     // Push away from the pilot in a stable direction (both clones share it) and
                     // only on a successful hit, so repeated hits do not flip the mob back and forth
                     // or push it during invulnerability frames (that caused visible shaking).
                     Vec3 away = target.position().subtract(player.position());
                     away = new Vec3(away.x, 0.0, away.z);
                     if (away.lengthSqr() < 1.0E-4) {
                        away = hdistSqr > 1.0E-4 ? new Vec3(dx / Math.sqrt(hdistSqr), 0.0, dz / Math.sqrt(hdistSqr)) : Vec3.ZERO;
                     } else {
                        away = away.normalize();
                     }
                     target.push(away.x * 0.4, 0.18, away.z * 0.4);
                     target.hurtMarked = true;
                     MechManager.sound(level, target.position(), ModSounds.MECH_HIT1, 1.0F, 1.5F);
                     MechManager.sound(level, target.position(), ModSounds.BOOM_PUNCH, 0.9F, 1.35F);
                     c.hitCooldown = 16;
                     c.targetId = -1;
                     c.retarget = 0;
                     c.chaseTicks = 0;
                     c.vel = c.vel.scale(0.25);
                     desired = Vec3.ZERO;
                  } else {
                     // Target is still in hit invulnerability: wait without pushing it.
                     c.hitCooldown = 4;
                     desired = Vec3.ZERO;
                     c.chaseTicks = 0;
                  }
               } else if (inReach) {
                  // Park at reach facing the target while the hit cooldown ticks; do not orbit
                  // through the mob (that was the twitching when a target stayed just out of 3D reach).
                  desired = Vec3.ZERO;
                  c.chaseTicks = 0;
               } else {
                  desired = new Vec3(dx, 0.0, dz);
                  c.chaseTicks++;
                  if (c.chaseTicks > 70) {
                     // Unreachable target (flying, walled off, etc.): ignore it for a moment and
                     // go back to shadowing the pilot instead of vibrating in place.
                     c.ignoreId = target.getId();
                     c.ignoreTicks = 40;
                     c.targetId = -1;
                     c.retarget = 0;
                     c.chaseTicks = 0;
                     target = null;
                     desired = Vec3.ZERO;
                  }
               }
            } else {
               // No mobs nearby: shadow the owner with a proportional arrival so there is no
               // start/stop oscillation around the formation point.
               Vec3 follow = home.add(side.scale(i == 0 ? 2.2 : -2.2));
               desired = follow.subtract(c.pos);
               double followDist = desired.length();
               if (followDist > 1.0E-4) {
                  lookYaw = (float)Math.toDegrees(Math.atan2(-desired.x, desired.z));
                  if (followDist < 0.65) {
                     desired = desired.scale(followDist / 0.65);
                  }
               } else {
                  desired = Vec3.ZERO;
               }
            }

            boolean chasing = target != null;
            desired = new Vec3(desired.x, 0.0, desired.z);
            if (desired.lengthSqr() > 1.0E-6) {
               desired = desired.normalize().scale(chasing ? chaseSpeed : followSpeed);
            }

            double accel = desired.lengthSqr() < 1.0E-6 ? 0.45 : (chasing ? 0.42 : 0.32);
            c.vel = c.vel.lerp(desired, accel);
            Vec3 next = c.pos.add(c.vel.x, 0.0, c.vel.z);
            if (next.distanceToSqr(home) > 36.0 * 36.0) {
               Vec3 pull = home.subtract(c.pos);
               pull = pull.lengthSqr() > 1.0E-4 ? pull.normalize().scale(Math.max(followSpeed, 0.32)) : Vec3.ZERO;
               c.vel = c.vel.lerp(pull, 0.5);
               next = c.pos.add(c.vel.x, 0.0, c.vel.z);
            }

            int gy = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(next.x), Mth.floor(next.z));
            double y = Math.abs(gy - c.pos.y) > 3.0 ? gy : c.pos.y + (gy - c.pos.y) * 0.5;
            c.pos = new Vec3(next.x, y, next.z);
            if (!Float.isNaN(lookYaw)) {
               c.yaw = Mth.rotLerp(0.4F, c.yaw, lookYaw);
            }
            data[i * 4] = c.pos.x;
            data[i * 4 + 1] = c.pos.y;
            data[i * 4 + 2] = c.pos.z;
            data[i * 4 + 3] = c.yaw;
         }

         ShowdownClonesPayload payload = new ShowdownClonesPayload(player.getId(), data);

         for (ServerPlayer p : PlayerLookup.around(level, home, 160.0)) {
            ServerPlayNetworking.send(p, payload);
         }
      }
   }

   private static double horizontalDistSqr(Entity a, Vec3 b) {
      double dx = a.getX() - b.x;
      double dz = a.getZ() - b.z;
      return dx * dx + dz * dz;
   }

   @Nullable
   private static LivingEntity nearestTarget(ServerLevel level, ServerPlayer owner, Vec3 from, int ignoreId, boolean ignoring) {
      double range = 30.0;
      Vec3 center = from.add(0.0, 0.5, 0.0);
      LivingEntity best = null;
      double bestDistance = range * range;

      for (LivingEntity candidate : level.getEntitiesOfClass(
         LivingEntity.class,
         owner.getBoundingBox().inflate(range, 8.0, range),
         ex -> ex != owner
            && !(ex instanceof Player)
            && !(ex instanceof ArmorStand)
            && ex.isAlive()
            && !ex.isSpectator()
            && Math.abs(ex.getY() - from.y) <= 3.5
            && !(ignoring && ex.getId() == ignoreId)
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
      float yaw;
      int targetId = -1;
      int retarget;
      int hitCooldown;
      int chaseTicks;
      int ignoreId = -1;
      int ignoreTicks;
   }
}
