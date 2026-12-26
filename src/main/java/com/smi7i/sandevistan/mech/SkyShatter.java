package com.smi7i.sandevistan.mech;

import com.smi7i.sandevistan.ModBlocks;
import com.smi7i.sandevistan.ModSounds;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SkyShatter {
   public static final double RADIUS = 50.0;
   public static final double SKY_HEIGHT = 60.0;
   public static final double CELL = 18.0;
   public static final int FIRST_FALL = 70;
   public static final int FLOATS = 18;
   public static final int LIFETIME = 600;
   public static final int DISSOLVE = 30;
   private static final List<SkyShatter.Pending> PENDING = new ArrayList<>();
   private static final List<SkyShatter.Decay> DECAY = new ArrayList<>();
   private static final Random RNG = new Random();

   private SkyShatter() {
   }

   static void init() {
      PayloadTypeRegistry.playS2C().register(SkyShatterPayload.TYPE, SkyShatterPayload.CODEC);
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         Iterator<SkyShatter.Pending> it = PENDING.iterator();

         while (it.hasNext()) {
            SkyShatter.Pending p = it.next();
            if (p.level().getGameTime() >= p.landTime()) {
               land(p);
               it.remove();
            }
         }

         Iterator<SkyShatter.Decay> decayIt = DECAY.iterator();

         while (decayIt.hasNext()) {
            SkyShatter.Decay d = decayIt.next();
            long age = d.level().getGameTime() - d.start();
            if (age >= 0L) {
               int target = (int)Math.min(d.blocks().size(), Math.ceil(d.blocks().size() * (age + 1L) / 30.0));
               int removed = d.blocks().size() - target;

               while (d.blocks().size() > removed && !d.blocks().isEmpty()) {
                  BlockPos pos = d.blocks().remove(d.blocks().size() - 1);
                  BlockState st = d.level().getBlockState(pos);
                  if (st.is(ModBlocks.SKY_SHARD) || st.is(ModBlocks.SKY_SHARD_FLIP)) {
                     if (RNG.nextInt(4) == 0) {
                        d.level().levelEvent(2001, pos, Block.getId(st));
                     }

                     d.level().setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                  }
               }

               if (d.blocks().isEmpty()) {
                  decayIt.remove();
               }
            }
         }
      });
   }

   static void start(ServerPlayer owner, ServerLevel level) {
      Random rnd = new Random(level.getGameTime() * 31L + owner.getId());
      double cx = owner.getX();
      double cz = owner.getZ();
      double groundY = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(cx), (int)Math.floor(cz));
      double skyY = groundY + 60.0;
      int n = (int)Math.ceil(2.7777777777777777) + 1;
      double[][][] node = new double[2 * n + 1][2 * n + 1][];

      for (int i = 0; i <= 2 * n; i++) {
         for (int j = 0; j <= 2 * n; j++) {
            node[i][j] = new double[]{cx + (i - n) * 18.0 + (rnd.nextDouble() - 0.5) * 18.0 * 0.5, cz + (j - n) * 18.0 + (rnd.nextDouble() - 0.5) * 18.0 * 0.5};
         }
      }

      List<double[]> chosen = new ArrayList<>();

      for (int i = 0; i < 2 * n; i++) {
         for (int j = 0; j < 2 * n; j++) {
            double mx = (node[i][j][0] + node[i + 1][j + 1][0]) / 2.0;
            double mz = (node[i][j][1] + node[i + 1][j + 1][1]) / 2.0;
            double d = Math.hypot(mx - cx, mz - cz);
            if (!(d > 50.0) && !(rnd.nextDouble() > 0.62)) {
               chosen.add(new double[]{i, j, d});
            }
         }
      }

      chosen.sort((x, y) -> Double.compare(x[2], y[2]));
      List<Float> data = new ArrayList<>();
      long now = level.getGameTime();
      int order = 0;

      for (double[] c : chosen) {
         int i = (int)c[0];
         int j = (int)c[1];
         double[][] corners = new double[][]{node[i][j], node[i + 1][j], node[i + 1][j + 1], node[i][j + 1]};
         double mx = 0.0;
         double mz = 0.0;

         for (double[] k : corners) {
            mx += k[0] / 4.0;
            mz += k[1] / 4.0;
         }

         double gx = mx + (rnd.nextDouble() - 0.5) * 8.0;
         double gz = mz + (rnd.nextDouble() - 0.5) * 8.0;
         double gy = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(gx), (int)Math.floor(gz));
         double w = 6.0 + rnd.nextDouble() * 4.0;
         double l = 7.0 + rnd.nextDouble() * 5.0;
         double yaw = rnd.nextDouble() * Math.PI * 2.0;
         double roll = rnd.nextDouble();
         double tilt = Math.toRadians(
            roll < 0.2
               ? 6.0 + rnd.nextDouble() * 12.0
               : (roll < 0.65 ? 20.0 + rnd.nextDouble() * 30.0 : (roll < 0.9 ? 50.0 + rnd.nextDouble() * 22.0 : 74.0 + rnd.nextDouble() * 10.0))
         );
         boolean flip = rnd.nextDouble() < 0.45;
         double cy = gy + Math.sin(tilt) * l / 2.0 * 0.85;
         int fallStart = 70 + order * 7 + rnd.nextInt(10);
         int fallDur = 34 + rnd.nextInt(12);
         order++;

         for (double[] k : corners) {
            data.add((float)k[0]);
            data.add((float)k[1]);
         }

         data.add((float)gx);
         data.add((float)cy);
         data.add((float)gz);
         data.add((float)w);
         data.add((float)l);
         data.add((float)yaw);
         data.add((float)tilt);
         data.add((float)fallStart);
         data.add((float)fallDur);
         data.add(flip ? 1.0F : 0.0F);
         PENDING.add(new SkyShatter.Pending(level, now + fallStart + fallDur, new Vec3(gx, cy, gz), w, l, yaw, tilt, flip));
      }

      SkyShatterPayload payload = new SkyShatterPayload(now, cx, cz, skyY, groundY, data);

      for (ServerPlayer p : PlayerLookup.around(level, new Vec3(cx, groundY, cz), 320.0)) {
         ServerPlayNetworking.send(p, payload);
      }
   }

   public static Vec3[] axes(double yaw, double tilt) {
      Vec3 u = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
      Vec3 v0 = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
      Vec3 v = v0.scale(Math.cos(tilt)).add(0.0, Math.sin(tilt), 0.0);
      Vec3 n = u.cross(v).normalize();
      if (n.y < 0.0) {
         n = n.scale(-1.0);
      }

      return new Vec3[]{u, v, n};
   }

   private static void land(SkyShatter.Pending p) {
      ServerLevel level = p.level();
      Vec3[] ax = axes(p.yaw(), p.tilt());
      double half = Math.max(p.w(), p.l()) / 2.0 + 2.0;
      BlockPos min = BlockPos.containing(p.center().subtract(half, half, half));
      BlockPos max = BlockPos.containing(p.center().add(half, half, half));
      BlockState shard = (p.flip() ? ModBlocks.SKY_SHARD_FLIP : ModBlocks.SKY_SHARD).defaultBlockState();
      List<BlockPos> placed = new ArrayList<>();

      for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
         Vec3 d = Vec3.atCenterOf(pos).subtract(p.center());
         if (!(Math.abs(d.dot(ax[0])) > p.w() / 2.0) && !(Math.abs(d.dot(ax[1])) > p.l() / 2.0) && !(Math.abs(d.dot(ax[2])) > 0.62)) {
            BlockState st = level.getBlockState(pos);
            if (st.isAir() || st.canBeReplaced()) {
               level.setBlock(pos, shard, 3);
               placed.add(pos.immutable());
            }
         }
      }

      Collections.shuffle(placed, RNG);
      if (!placed.isEmpty()) {
         DECAY.add(new SkyShatter.Decay(level, level.getGameTime() + 600L, placed));
      }

      MechManager.sound(level, p.center(), ModSounds.BOOM_COLLISION, 3.0F, 0.6F);

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(p.center(), p.center()).inflate(half, 4.0, half), LivingEntity::isAlive)) {
         Vec3 out = e.position().subtract(p.center());
         out = new Vec3(out.x, 0.0, out.z);
         out = out.lengthSqr() > 1.0E-4 ? out.normalize() : new Vec3(1.0, 0.0, 0.0);
         e.push(out.x * 0.9, 0.5, out.z * 0.9);
         e.hurtMarked = true;
      }
   }

   private record Decay(ServerLevel level, long start, List<BlockPos> blocks) {
   }

   private record Pending(ServerLevel level, long landTime, Vec3 center, double w, double l, double yaw, double tilt, boolean flip) {
   }
}
