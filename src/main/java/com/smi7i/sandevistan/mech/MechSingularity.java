package com.smi7i.sandevistan.mech;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class MechSingularity {
   public static final int RISE = 50;
   public static final int AIM = 100;
   public static final int BEAM = 10;
   public static final int BIRTH = 44;
   public static final int GROW = 240;
   public static final int COLLAPSE = 14;
   public static final int NOVA = 298;
   public static final int TAIL = 160;
   public static final double MAX_RADIUS = 10.0;
   public static final double NOVA_RADIUS = 50.0;
   public static final double PUSH_RADIUS = 100.0;
   public static final double AIM_RANGE = 70.0;
   public static final double HOLE_LIFT = 3.0;
   public static final double HOVER = 7.0;
   public static final int COOLDOWN = 1800;
   private static final Map<UUID, MechSingularity.State> STATES = new HashMap<>();
   private static final Map<UUID, Integer> CD = new HashMap<>();
   private static final Random RNG = new Random();
   public static final double CRATER_R = 22.0;
   public static final double CRATER_DEPTH = 12.0;
   public static final double CRATER_UP = 14.0;
   public static final double SCORCH_R = 32.0;
   public static final int CRATER_TICKS = 15;
   private static final List<MechSingularity.Crater> CRATERS = new ArrayList<>();
   private static final BlockState[] RIM = new BlockState[]{
      Blocks.BLACKSTONE.defaultBlockState(),
      Blocks.BASALT.defaultBlockState(),
      Blocks.COARSE_DIRT.defaultBlockState(),
      Blocks.TUFF.defaultBlockState(),
      Blocks.BLACKSTONE.defaultBlockState()
   };

   private MechSingularity() {
   }

   private static void craterStep(MechSingularity.Crater cr, int step) {
      ServerLevel level = cr.level();
      double r0 = 22.0 * step / 15.0;
      double r1 = 22.0 * (step + 1) / 15.0;
      int cx = (int)Math.floor(cr.c().x);
      int cz = (int)Math.floor(cr.c().z);
      int gy = (int)Math.floor(cr.c().y);
      int R = (int)Math.ceil(r1) + 1;
      MutableBlockPos pos = new MutableBlockPos();

      for (int dx = -R; dx <= R; dx++) {
         for (int dz = -R; dz <= R; dz++) {
            double d = Math.sqrt(dx * dx + dz * dz);
            if (!(d < r0) && !(d >= r1)) {
               double k = d / 22.0;
               int depth = (int)Math.floor(12.0 * Math.sqrt(Math.max(0.0, 1.0 - k * k)));
               int up = (int)Math.ceil(14.0 * Math.sqrt(Math.max(0.0, 1.0 - k * k)));

               for (int dy = -depth; dy <= up; dy++) {
                  pos.set(cx + dx, gy + dy, cz + dz);
                  BlockState st = level.getBlockState(pos);
                  if (!st.isAir()) {
                     float hardness = st.getDestroySpeed(level, pos);
                     if (!(hardness < 0.0F) && !(hardness > 50.0F) && !st.hasBlockEntity()) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                     }
                  }
               }

               pos.set(cx + dx, gy - depth - 1, cz + dz);
               BlockState floor = level.getBlockState(pos);
               if (!floor.isAir() && floor.getDestroySpeed(level, pos) >= 0.0F && !floor.hasBlockEntity()) {
                  double roll = RNG.nextDouble();
                  Block lava = roll < 0.35 ? Blocks.MAGMA_BLOCK : (roll < 0.55 ? Blocks.OBSIDIAN : (roll < 0.62 ? Blocks.CRYING_OBSIDIAN : Blocks.BLACKSTONE));
                  level.setBlock(pos, lava.defaultBlockState(), 2);
               }
            }
         }
      }

      if (step == 14) {
         int S = 32;

         for (int dx = -S; dx <= S; dx++) {
            for (int dz = -S; dz <= S; dz++) {
               double d = Math.sqrt(dx * dx + dz * dz);
               if (!(d < 21.0) && !(d > 32.0)) {
                  double chance = 1.0 - (d - 22.0) / 10.0;
                  if (!(RNG.nextDouble() > 0.25 + 0.7 * chance)) {
                     int top = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, cx + dx, cz + dz) - 1;
                     pos.set(cx + dx, top, cz + dz);
                     BlockState st = level.getBlockState(pos);
                     if (!st.isAir() && !st.hasBlockEntity() && st.getFluidState().isEmpty() && !(st.getDestroySpeed(level, pos) < 0.0F)) {
                        level.setBlock(pos, RIM[RNG.nextInt(RIM.length)], 2);
                        BlockPos above = pos.above();
                        if (level.getBlockState(above).canBeReplaced()) {
                           level.setBlock(above, Blocks.AIR.defaultBlockState(), 2);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   static void init() {
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         Iterator<MechSingularity.Crater> it = CRATERS.iterator();

         while (it.hasNext()) {
            MechSingularity.Crater cr = it.next();
            long step = cr.level().getGameTime() - cr.start();
            if (step >= 0L && step < 15L) {
               craterStep(cr, (int)step);
            }

            if (step >= 14L) {
               it.remove();
            }
         }
      });
      PayloadTypeRegistry.playC2S().register(SingularityPayload.TYPE, SingularityPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(SingularityFxPayload.TYPE, SingularityFxPayload.CODEC);
      SkyShatter.init();
      ServerPlayNetworking.registerGlobalReceiver(SingularityPayload.TYPE, (payload, context) -> {
         if (payload.action() == 0) {
            start(context.player());
         } else if (isActive(context.player()) && fireTime(context.player()) <= 0L) {
            fire(context.player());
         }
      });
   }

   public static long startTime(Player p) {
      return (Long)p.getAttachedOrElse(ModAttachments.MECH_SING_START, 0L);
   }

   public static long fireTime(Player p) {
      return (Long)p.getAttachedOrElse(ModAttachments.MECH_SING_FIRE, 0L);
   }

   public static boolean isActive(Player p) {
      return startTime(p) > 0L;
   }

   public static double radius(double t) {
      if (t < 44.0 || t >= 298.0) {
         return 0.0;
      } else if (t < 284.0) {
         double g = (t - 44.0) / 240.0;
         return 1.0 + 9.0 * Math.pow(g, 1.35);
      } else {
         double k = (t - 44.0 - 240.0) / 14.0;
         return 10.0 * (1.0 - 0.85 * k * k);
      }
   }

   static void start(ServerPlayer player) {
      if (ModAttachments.hasMech(player)
         && player.isAlive()
         && !isActive(player)
         && !MechManager.isAttacking(player)
         && !MechManager.isEquipping(player)
         && !MechVortex.isActive(player)
         && !MechMeteor.isActive(player)
         && !MechShowdown.isActive(player)
         && !MechPush.isActive(player)
         && !CD.containsKey(player.getUUID())) {
         player.setAttached(ModAttachments.MECH_SING_START, player.level().getGameTime());
         player.setAttached(ModAttachments.MECH_SING_FIRE, 0L);
         STATES.put(player.getUUID(), new MechSingularity.State());
         MechManager.sound(player.serverLevel(), player.position(), ModSounds.MECH_SING_CHARGE, 4.0F, 1.0F);
         MechManager.sound(player.serverLevel(), player.position(), ModSounds.BOOM_TAKEOFF, 3.0F, 0.85F);
      } else {
         MechManager.sync(player);
      }
   }

   private static void fire(ServerPlayer player) {
      MechSingularity.State st = STATES.computeIfAbsent(player.getUUID(), k -> new MechSingularity.State());
      ServerLevel level = (ServerLevel)player.level();
      HitResult hit = player.pick(70.0, 1.0F, false);
      Vec3 target = hit.getType() == Type.MISS ? player.getEyePosition().add(player.getLookAngle().scale(42.0)) : hit.getLocation();
      if (hit.getType() == Type.MISS) {
         int gy = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(target.x), (int)Math.floor(target.z));
         target = new Vec3(target.x, Math.min(target.y, gy), target.z);
      }

      st.center = target.add(0.0, 3.0, 0.0);
      st.fire = level.getGameTime();
      player.setAttached(ModAttachments.MECH_SING_FIRE, st.fire);
      SingularityFxPayload fx = new SingularityFxPayload(player.getId(), st.center.x, st.center.y, st.center.z, st.fire);

      for (ServerPlayer p : PlayerLookup.around(level, st.center, 300.0)) {
         ServerPlayNetworking.send(p, fx);
      }

      if (!PlayerLookup.around(level, st.center, 300.0).contains(player)) {
         ServerPlayNetworking.send(player, fx);
      }

      MechManager.sound(level, player.position(), ModSounds.MECH_SING_FIRE, 4.0F, 1.0F);
      MechManager.sound(level, player.position(), ModSounds.BOOM_WHOOSH, 3.0F, 0.85F);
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
         player.fallDistance = 0.0F;
         if (!player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
         }

         MechSingularity.State st = STATES.get(player.getUUID());
         if (st != null && ModAttachments.hasMech(player) && player.isAlive()) {
            long f = fireTime(player);
            if (f <= 0L) {
               if (now - s >= 150L) {
                  fire(player);
               }
            } else {
               long t = now - f;
               if (t == 44L) {
                  MechManager.sound(level, st.center, ModSounds.MECH_HOLE, 6.0F, 1.0F);
               }

               double r = radius(t);
               if (r > 0.0) {
                  pull(player, level, st.center, r, t);
                  if (t < 284L) {
                     absorb(player, level, st.center, r);
                  }
               }

               if (t == 298L) {
                  supernova(player, level, st.center);
                  CRATERS.add(new MechSingularity.Crater(level, st.center.subtract(0.0, 3.0, 0.0), level.getGameTime()));
               }

               if (t == 314L) {
                  SkyShatter.start(player, level);
               }

               if (t >= 458L) {
                  finish(player, true);
               }
            }
         } else {
            finish(player, st != null);
         }
      }
   }

   private static void pull(ServerPlayer owner, ServerLevel level, Vec3 c, double r, long t) {
      double range = 8.0 + r * 2.6;

      for (Entity e : level.getEntities((Entity)null, new AABB(c, c).inflate(range), ex -> ex != owner && ex.isAlive() && !ex.isSpectator())) {
         if (!(e instanceof ServerPlayer sp && (sp.isCreative() || sp.isSpectator())) && !(e instanceof ArmorStand)) {
            Vec3 at = e.getBoundingBox().getCenter();
            Vec3 v = c.subtract(at);
            double d = v.length();
            if (!(d > range) && !(d < 0.001)) {
               Vec3 dir = v.scale(1.0 / d);
               Vec3 tangent = new Vec3(-dir.z, 0.0, dir.x);
               if (tangent.lengthSqr() < 1.0E-4) {
                  tangent = new Vec3(1.0, 0.0, 0.0);
               }

               tangent = tangent.normalize();
               double strength = Math.min(1.3, 0.05 + 0.55 * Math.pow(r / d, 1.2));
               Vec3 vel = e.getDeltaMovement().scale(0.55).add(dir.scale(strength * 0.45)).add(tangent.scale(strength * 0.85));
               e.setDeltaMovement(vel);
               e.hurtMarked = true;
               e.fallDistance = 0.0F;
               if (d < r * 0.95) {
                  if (e instanceof LivingEntity le) {
                     if (t % 10L == 0L) {
                        le.hurt(owner.damageSources().playerAttack(owner), MechManager.quarter(le) * 0.35F);
                     }
                  } else {
                     e.discard();
                  }
               }
            }
         }
      }
   }

   private static void absorb(ServerPlayer owner, ServerLevel level, Vec3 c, double r) {
      int budget = 20 + (int)(r * 8.0);
      double reach = r * 1.7 + 2.0;
      List<MechManager.Broken> eaten = new ArrayList<>();

      for (int i = 0; i < budget * 5 && eaten.size() < budget; i++) {
         double u = RNG.nextDouble() * 2.0 - 1.0;
         double phi = RNG.nextDouble() * Math.PI * 2.0;
         double sq = Math.sqrt(1.0 - u * u);
         double rr = reach * Math.cbrt(RNG.nextDouble());
         BlockPos pos = BlockPos.containing(c.x + sq * Math.cos(phi) * rr, c.y + u * rr, c.z + sq * Math.sin(phi) * rr);
         BlockState state = level.getBlockState(pos);
         if (!state.isAir()) {
            float hardness = state.getDestroySpeed(level, pos);
            if (!(hardness < 0.0F) && !(hardness > 50.0F) && !state.hasBlockEntity()) {
               level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
               if (state.getFluidState().isEmpty() || !state.getFluidState().isSource() || !(state.getBlock() instanceof LiquidBlock)) {
                  eaten.add(new MechManager.Broken(pos.immutable(), state));
               }
            }
         }
      }

      if (eaten.size() > 40) {
         eaten = new ArrayList<>(eaten.subList(0, 40));
      }

      if (!eaten.isEmpty()) {
         MechManager.fx(level, 9, c, 0.0F, owner.getId(), eaten);
      }
   }

   private static void supernova(ServerPlayer owner, ServerLevel level, Vec3 c) {
      MechManager.sound(level, c, ModSounds.MECH_SUPERNOVA, 10.0F, 1.0F);
      MechManager.sound(level, c, ModSounds.MECH_LAND, 8.0F, 0.5F);
      MechManager.sound(level, c, ModSounds.MECH_SLAM, 8.0F, 0.45F);
      MechManager.sound(level, c, ModSounds.BOOM_PUNCH, 10.0F, 0.5F);
      MechManager.sound(level, c, ModSounds.BOOM_COLLISION, 10.0F, 0.55F);
      MechManager.sound(level, c, ModSounds.BOOM_ORBITAL, 10.0F, 0.7F);

      for (Entity e : level.getEntities((Entity)null, new AABB(c, c).inflate(100.0), ex -> ex != owner && ex.isAlive() && !ex.isSpectator())) {
         if (!(e instanceof ServerPlayer sp && sp.isCreative())) {
            double d = e.position().distanceTo(c);
            if (!(d <= 50.0) && !(d > 100.0)) {
               double f = 1.0 - (d - 50.0) / 50.0;
               Vec3 out = e.position().subtract(c).normalize();
               e.push(out.x * 1.4 * f, 0.3 + 0.4 * f, out.z * 1.4 * f);
               e.hurtMarked = true;
            }
         }
      }

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(50.0), ex -> ex != owner && ex.isAlive() && !ex.isSpectator())) {
         if (!(e instanceof ServerPlayer sp && sp.isCreative())) {
            double d = e.getBoundingBox().getCenter().distanceTo(c);
            if (!(d > 50.0)) {
               double f = 1.0 - d / 50.0;
               float dmg = (float)((MechManager.quarter(e) * 3.2 + 24.0) * Math.pow(f, 1.6));
               e.hurt(owner.damageSources().playerAttack(owner), dmg);
               Vec3 out = e.position().subtract(c);
               out = out.lengthSqr() > 1.0E-4 ? out.normalize() : new Vec3(0.0, 1.0, 0.0);
               e.push(out.x * 2.6 * f, 0.4 + 0.9 * f, out.z * 2.6 * f);
               e.hurtMarked = true;
            }
         }
      }
   }

   private static void finish(ServerPlayer player, boolean cooldown) {
      player.setAttached(ModAttachments.MECH_SING_START, 0L);
      player.setAttached(ModAttachments.MECH_SING_FIRE, 0L);
      STATES.remove(player.getUUID());
      if (!player.isCreative() && !player.isSpectator() && player.getAbilities().mayfly) {
         player.getAbilities().mayfly = false;
         player.getAbilities().flying = false;
         player.onUpdateAbilities();
      }

      if (cooldown && ModAttachments.hasMech(player)) {
         CD.put(player.getUUID(), 1800);
      }

      MechManager.sync(player);
   }

   public static int cooldown(ServerPlayer player) {
      return CD.getOrDefault(player.getUUID(), 0);
   }

   private record Crater(ServerLevel level, Vec3 c, long start) {
   }

   private static final class State {
      Vec3 center;
      long fire;
   }
}
