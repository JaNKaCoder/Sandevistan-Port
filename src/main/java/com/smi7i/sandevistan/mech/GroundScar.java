package com.smi7i.sandevistan.mech;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class GroundScar {
   private static final Random RNG = new Random();

   private GroundScar() {
   }

   public static void circle(ServerLevel level, Vec3 at, double r, double power) {
      for (int x = (int)Math.floor(-r); x <= Math.ceil(r); x++) {
         for (int z = (int)Math.floor(-r); z <= Math.ceil(r); z++) {
            double d = Math.sqrt(x * x + z * z) / r;
            if (!(d > 1.0)) {
               double chance = power * (0.95 - 0.75 * d * d) + (RNG.nextDouble() - 0.5) * 0.25;
               scarColumn(level, at.x + x, at.y, at.z + z, chance, d < 0.35 ? power * 0.18 * (1.0 - d / 0.35) : 0.0);
            }
         }
      }
   }

   public static void strip(ServerLevel level, Vec3 origin, Vec3 dir, double from, double to, double w0, double w1, double power) {
      Vec3 side = new Vec3(-dir.z, 0.0, dir.x);
      Set<Long> done = new HashSet<>();

      for (double d = from; d <= to; d += 0.5) {
         double k = (d - from) / Math.max(0.1, to - from);
         double w = w0 + (w1 - w0) * k;

         for (double s = -w / 2.0; s <= w / 2.0; s += 0.5) {
            Vec3 p = origin.add(dir.scale(d)).add(side.scale(s));
            if (done.add(BlockPos.asLong((int)Math.floor(p.x), 0, (int)Math.floor(p.z)))) {
               double edge = Math.abs(s) / Math.max(0.25, w / 2.0);
               double chance = power * (0.9 - 0.55 * edge - 0.25 * k) + (RNG.nextDouble() - 0.5) * 0.25;
               scarColumn(level, p.x, origin.y, p.z, chance, edge < 0.4 && k < 0.5 ? power * 0.06 : 0.0);
            }
         }
      }
   }

   private static void scarColumn(ServerLevel level, double x, double y, double z, double chance, double dentChance) {
      if (!(chance <= 0.0) && !(RNG.nextDouble() > chance)) {
         BlockPos pos = BlockPos.containing(x, y + 2.0, z);
         BlockPos top = null;

         for (int i = 0; i < 7; pos = pos.below()) {
            BlockState st = level.getBlockState(pos);
            if (!st.isAir()) {
               if (!st.canBeReplaced() || !st.getFluidState().isEmpty()) {
                  if (!st.getCollisionShape(level, pos).isEmpty()) {
                     top = pos.immutable();
                  }
                  break;
               }

               level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }

            i++;
         }

         if (top != null) {
            BlockState st = level.getBlockState(top);
            if (safe(level, top, st)) {
               if (dentChance > 0.0 && RNG.nextDouble() < dentChance && level.getBlockState(top.above()).isAir()) {
                  BlockState below = level.getBlockState(top.below());
                  if (!below.isAir() && safe(level, top.below(), below)) {
                     level.setBlock(top, Blocks.AIR.defaultBlockState(), 3);
                     BlockState dam = damaged(below);
                     if (dam != null) {
                        level.setBlock(top.below(), dam, 3);
                     }

                     return;
                  }
               }

               BlockState dam = damaged(st);
               if (dam != null) {
                  level.setBlock(top, dam, 3);
               }
            }
         }
      }
   }

   private static boolean safe(ServerLevel level, BlockPos pos, BlockState st) {
      float hardness = st.getDestroySpeed(level, pos);
      return hardness >= 0.0F && hardness <= 30.0F && !st.hasBlockEntity() && st.getFluidState().isEmpty();
   }

   private static BlockState damaged(BlockState st) {
      Block b = st.getBlock();
      double r = RNG.nextDouble();
      if (b != Blocks.GRASS_BLOCK && b != Blocks.PODZOL && b != Blocks.MYCELIUM && b != Blocks.MOSS_BLOCK && b != Blocks.DIRT_PATH && b != Blocks.FARMLAND) {
         if (b == Blocks.DIRT) {
            return (r < 0.6 ? Blocks.COARSE_DIRT : Blocks.ROOTED_DIRT).defaultBlockState();
         } else if (b == Blocks.STONE || b == Blocks.SMOOTH_STONE) {
            return (r < 0.8 ? Blocks.COBBLESTONE : Blocks.GRAVEL).defaultBlockState();
         } else if (b == Blocks.ANDESITE || b == Blocks.DIORITE || b == Blocks.GRANITE) {
            return (r < 0.6 ? Blocks.COBBLESTONE : Blocks.GRAVEL).defaultBlockState();
         } else if (b == Blocks.DEEPSLATE) {
            return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
         } else if (b == Blocks.STONE_BRICKS) {
            return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
         } else if (b == Blocks.DEEPSLATE_BRICKS) {
            return Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
         } else if (b == Blocks.DEEPSLATE_TILES) {
            return Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState();
         } else if (b == Blocks.POLISHED_BLACKSTONE_BRICKS) {
            return Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
         } else if (b == Blocks.NETHER_BRICKS) {
            return Blocks.CRACKED_NETHER_BRICKS.defaultBlockState();
         } else if (b == Blocks.SANDSTONE || b == Blocks.SMOOTH_SANDSTONE) {
            return Blocks.SAND.defaultBlockState();
         } else if (b == Blocks.RED_SANDSTONE || b == Blocks.SMOOTH_RED_SANDSTONE) {
            return Blocks.RED_SAND.defaultBlockState();
         } else if (b == Blocks.SNOW_BLOCK || b == Blocks.POWDER_SNOW) {
            return Blocks.DIRT.defaultBlockState();
         } else {
            return b == Blocks.NETHERRACK && r < 0.3 ? Blocks.MAGMA_BLOCK.defaultBlockState() : null;
         }
      } else {
         return (r < 0.45 ? Blocks.COARSE_DIRT : (r < 0.85 ? Blocks.DIRT : Blocks.ROOTED_DIRT)).defaultBlockState();
      }
   }
}
