package com.smi7i.sandevistan.mech;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MechPush {
   public static final int RAISE = 9;
   public static final int BLAST = 55;
   public static final int END = 90;
   public static final int COOLDOWN = 400;
   public static final double RANGE = 18.0;
   public static final double CONE_COS = Math.cos(Math.toRadians(62.0));
   public static final double BALL_FORWARD = 4.2;
   public static final double BALL_UP = 2.5;
   private static final Map<UUID, Integer> CD = new HashMap<>();
   private static final Random RNG = new Random();

   private MechPush() {
   }

   static void init() {
      PayloadTypeRegistry.playC2S().register(PushPayload.TYPE, PushPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(PushPayload.TYPE, (payload, context) -> start(context.player()));
   }

   public static long startTime(Player p) {
      return (Long)p.getAttachedOrElse(ModAttachments.MECH_PUSH_START, 0L);
   }

   public static boolean isActive(Player p) {
      return startTime(p) > 0L;
   }

   public static Vec3 forward(Player p) {
      return Vec3.directionFromRotation(0.0F, p.getYRot());
   }

   public static Vec3 ball(Player p) {
      return p.position().add(forward(p).scale(4.2)).add(0.0, 2.5, 0.0);
   }

   static void start(ServerPlayer player) {
      if (ModAttachments.hasMech(player)
         && player.isAlive()
         && !isActive(player)
         && !MechManager.isAttacking(player)
         && !MechManager.isEquipping(player)
         && !MechVortex.isActive(player)
         && !MechMeteor.isActive(player)
         && !MechSingularity.isActive(player)
         && !MechShowdown.isActive(player)
         && !CD.containsKey(player.getUUID())) {
         player.setAttached(ModAttachments.MECH_PUSH_START, player.level().getGameTime());
         ServerLevel level = (ServerLevel)player.level();
         MechManager.sound(level, player.position(), ModSounds.MECH_PUSH, 3.0F, 1.0F);
         MechManager.sound(level, player.position(), ModSounds.BOOM_THRUSTER, 1.6F, 0.7F);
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

      long s = startTime(player);
      if (s > 0L) {
         ServerLevel level = (ServerLevel)player.level();
         long age = level.getGameTime() - s;
         if (ModAttachments.hasMech(player) && player.isAlive() && age < 90L) {
            Vec3 b = ball(player);
            if (age >= 9L && age < 55L) {
               for (Entity e : inCone(player, level)) {
                  Vec3 to = b.subtract(e.getBoundingBox().getCenter());
                  double d = to.length();
                  Vec3 vel = d > 1.6 ? to.normalize().scale(Math.min(0.9, 0.12 + d * 0.06)) : to.scale(0.3).add(0.0, 0.02, 0.0);
                  e.setDeltaMovement(e.getDeltaMovement().scale(0.4).add(vel.scale(0.6)));
                  e.hurtMarked = true;
                  e.fallDistance = 0.0F;
               }

               if ((age - 9L) % 5L == 0L && age < 47L) {
                  List<MechManager.Broken> lifted = new ArrayList<>();
                  Vec3 f = forward(player);

                  for (int i = 0; i < 20 && lifted.size() < 5; i++) {
                     double along = 3.0 + RNG.nextDouble() * 14.0;
                     double across = (RNG.nextDouble() * 2.0 - 1.0) * along * 0.75;
                     Vec3 at = player.position().add(f.scale(along)).add(-f.z * across, 0.0, f.x * across);
                     int top = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(at.x), (int)Math.floor(at.z)) - 1;
                     BlockPos pos = BlockPos.containing(at.x, top, at.z);
                     BlockState st = level.getBlockState(pos);
                     if (!st.isAir() && st.getFluidState().isEmpty()) {
                        lifted.add(new MechManager.Broken(pos, st));
                     }
                  }

                  if (!lifted.isEmpty()) {
                     MechManager.fx(level, 10, b, player.getYRot(), player.getId(), lifted);
                  }
               }
            }

            if (age == 55L) {
               blast(player, level, b);
            }
         } else {
            player.setAttached(ModAttachments.MECH_PUSH_START, 0L);
            if (ModAttachments.hasMech(player)) {
               CD.put(player.getUUID(), 400);
            }

            MechManager.sync(player);
         }
      }
   }

   private static void blast(ServerPlayer player, ServerLevel level, Vec3 b) {
      MechManager.sound(level, b, ModSounds.BOOM_ORBITAL, 3.5F, 1.0F);
      MechManager.sound(level, b, ModSounds.BOOM_PUNCH, 3.0F, 0.8F);
      MechManager.sound(level, b, ModSounds.BOOM_SONIC, 2.6F, 1.0F);
      Vec3 f = forward(player);
      GroundScar.strip(level, player.position(), new Vec3(f.x, 0.0, f.z).normalize(), 2.5, 14.4, 2.5, 16.2, 0.85);

      for (Entity e : inCone(player, level)) {
         if (e instanceof LivingEntity le) {
            le.hurt(player.damageSources().playerAttack(player), MechManager.quarter(le) * 1.6F);
         }

         Vec3 side = e.position().subtract(player.position());
         side = new Vec3(side.x, 0.0, side.z).normalize();
         e.setDeltaMovement(f.scale(2.6).add(side.scale(0.6)).add(0.0, 0.7 + RNG.nextDouble() * 0.3, 0.0));
         e.hurtMarked = true;
      }
   }

   private static List<Entity> inCone(ServerPlayer player, ServerLevel level) {
      List<Entity> out = new ArrayList<>();
      Vec3 f = forward(player);
      Vec3 c = player.position();

      for (Entity e : level.getEntities(
         (Entity)null, new AABB(c, c).inflate(20.0, 6.0, 20.0), ex -> ex != player && ex.isAlive() && !ex.isSpectator() && !(ex instanceof ArmorStand)
      )) {
         if (!(e instanceof ServerPlayer sp && sp.isCreative())) {
            Vec3 to = e.position().subtract(c);
            Vec3 flat = new Vec3(to.x, 0.0, to.z);
            double d = flat.length();
            if (!(d > 18.0) && !(d < 0.5) && !(flat.normalize().dot(f) < CONE_COS)) {
               out.add(e);
            }
         }
      }

      return out;
   }

   public static int cooldown(ServerPlayer player) {
      return CD.getOrDefault(player.getUUID(), 0);
   }
}
